package com.medtroniclabs.spice.di

import android.content.Context
import android.content.Intent
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase
import com.medtroniclabs.spice.BuildConfig
import com.medtroniclabs.spice.common.AppConstants
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.IntentConstants.ACTION_SESSION_EXPIRED
import com.medtroniclabs.spice.common.IntentConstants.ACTION_UPDATE_APP
import com.medtroniclabs.spice.common.IntentConstants.NCD_SESSION
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.db.NCDMergerDatabase
import com.medtroniclabs.spice.db.dao.LanguageDAO
import com.medtroniclabs.spice.db.dao.MetaDataDAO
import com.medtroniclabs.spice.db.dao.RiskFactorDAO
import com.medtroniclabs.spice.db.dao.ScreeningDAO
import com.medtroniclabs.spice.db.local.RoomHelper
import com.medtroniclabs.spice.db.local.RoomHelperImpl
import com.medtroniclabs.spice.network.ApiHelper
import com.medtroniclabs.spice.network.ApiHelperImpl
import com.medtroniclabs.spice.network.ApiService
import com.medtroniclabs.spice.network.NetworkConstants
import com.medtroniclabs.spice.network.NetworkConstants.BASE_URL
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    fun provideBaseUrl() = BASE_URL

    @Singleton
    @Provides
    fun provideOkHttpClient(@ApplicationContext context: Context) = if (BuildConfig.DEBUG) {
        val loggingInterceptor = HttpLoggingInterceptor()
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY)
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(AppInterceptor(context))
            .connectTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    } else {
        OkHttpClient.Builder()
            .addInterceptor(AppInterceptor(context))
            .connectTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    class AppInterceptor(val context: Context) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            var request: Request = chain.request()
            val requestBuilder = request.newBuilder()
                .header(
                    "Authorization",
                    SecuredPreference.getString(SecuredPreference.EnvironmentKey.TOKEN.toString())
                        ?: ""
                )
                .header("App-Version", getAppPackageInfo())
                .header("Client", AppConstants.SPICE_MOBILE)

            if(!request.url.toString().endsWith(NetworkConstants.DEVICE_DETAILS)
                && !request.url.toString().endsWith(NetworkConstants.LOGIN)
                && !request.url.toString().contains(NetworkConstants.FORGOT_PASSWORD))
            {
                SecuredPreference.getLoginTenantId()?.toString()?.let {
                    requestBuilder.header("TenantId", it)
                }
            }
            request = requestBuilder.build()
            val response = chain.proceed(request)
            Timber.i("HEADERS ->\n${request.headers}")
            if (SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.ISLOGGEDIN.name) && !response.isSuccessful && response.code == 401) {
                redirectLogin(context)
            } else if (response.code == AppConstants.APP_UPDATE_ERROR_CODE) {
                val res = response.body
                res?.let { responseBody ->
                    val resString = responseBody.string()
                    val errorMessage = StringConverter.checkForHeader(resString)
                    if (!errorMessage.isNullOrBlank()) {
                        broadCastIntent(context, errorMessage)
                    }
                    return response.newBuilder()
                        .body(resString.toResponseBody(res.contentType()))
                        .build()
                }
            }
            return response
        }
    }

    private fun redirectLogin(context: Context) {
        val intent = Intent(ACTION_SESSION_EXPIRED)
        intent.putExtra(NCD_SESSION, true)
        LocalBroadcastManager.getInstance(context).sendBroadcast(intent)
    }

    private fun broadCastIntent(context: Context, errorMessage: String) {
        val intent = Intent(ACTION_UPDATE_APP)
        intent.putExtra(IntentConstants.UPDATE_REQUIRED, true)
        intent.putExtra(IntentConstants.INTENT_MESSAGE, errorMessage)
        LocalBroadcastManager.getInstance(context).sendBroadcast(intent)
    }


    @Singleton
    @Provides
    fun providesRetrofit(okHttpClient: OkHttpClient, baseUrl: String): Retrofit =
        Retrofit.Builder()
            .addConverterFactory(GsonConverterFactory.create())
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .build()

    @Singleton
    @Provides
    fun providesUserApiService(retrofit: Retrofit): ApiService {
        return retrofit.create(ApiService::class.java)
    }


    @Singleton
    @Provides
    fun provideApiHelper(apiHelper: ApiHelperImpl): ApiHelper {
        return apiHelper
    }

    @Singleton
    @Provides
    fun provideNcdDatabase(@ApplicationContext context: Context): NCDMergerDatabase {
        return NCDMergerDatabase.getInstance(context)
    }

    @Singleton
    @Provides
    fun provideLanguageDao(db: NCDMergerDatabase): LanguageDAO {
        return db.languageDao()
    }

    @Singleton
    @Provides
    fun provideScreeningDao(db: NCDMergerDatabase): ScreeningDAO {
        return db.screeningDao()
    }

    @Singleton
    @Provides
    fun provideRiskFactorDao(db: NCDMergerDatabase): RiskFactorDAO {
        return db.riskFactorDao()
    }

    @Singleton
    @Provides
    fun provideMetaDataDao(db: NCDMergerDatabase): MetaDataDAO {
        return db.metaDataDao()
    }

    @Singleton
    @Provides
    fun provideRoomHelper(roomHelper: RoomHelperImpl): RoomHelper {
        return roomHelper
    }

    @Provides
    fun provideFirebaseAnalytics() = Firebase.analytics

    @DefaultDispatcher
    @Provides
    fun providesDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @IoDispatcher
    @Provides
    fun providesIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @MainDispatcher
    @Provides
    fun providesMainDispatcher(): CoroutineDispatcher = Dispatchers.Main

    private fun getAppPackageInfo(): String {
        return BuildConfig.VERSION_NAME
    }

}

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class DefaultDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class IoDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class MainDispatcher