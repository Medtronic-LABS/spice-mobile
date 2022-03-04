package com.mdtlabs.ncd.di

import android.content.Context
import android.content.Intent
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.mdtlabs.ncd.BuildConfig
import com.mdtlabs.ncd.common.IntentConstants.ACTION_SESSION_EXPIRED
import com.mdtlabs.ncd.common.IntentConstants.NCD_SESSION
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.db.NCDMergerDatabase
import com.mdtlabs.ncd.db.dao.LanguageDAO
import com.mdtlabs.ncd.db.dao.MetaDataDAO
import com.mdtlabs.ncd.db.dao.RiskFactorDAO
import com.mdtlabs.ncd.db.dao.ScreeningDAO
import com.mdtlabs.ncd.db.local.RoomHelper
import com.mdtlabs.ncd.db.local.RoomHelperImpl
import com.mdtlabs.ncd.location.ForegroundOnlyLocationService
import com.mdtlabs.ncd.network.ApiHelper
import com.mdtlabs.ncd.network.ApiHelperImpl
import com.mdtlabs.ncd.network.ApiService
import com.mdtlabs.ncd.network.NetworkConstants.BASE_URL
import com.mdtlabs.ncd.ui.boarding.LoginActivity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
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
            .addInterceptor(Interceptor { chain ->
                var request: Request = chain.request()
                request = request.newBuilder()
                    .header(
                        "Authorization",
                        SecuredPreference.getString(SecuredPreference.EnvironmentKey.TOKEN.toString())
                            ?: ""
                    ).build()
                val response = chain.proceed(request)
                if (SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.ISLOGGEDIN.name)&&!response.isSuccessful && response.code == 401) {
                    redirectLogin(context)
                }
                response
            })
            .build()
    } else {
        OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
            var request: Request = chain.request()
            request = request.newBuilder()
                .header(
                    "Authorization",
                    SecuredPreference.getString(SecuredPreference.EnvironmentKey.TOKEN.toString())
                        ?: ""
                ).build()
            val response = chain.proceed(request)
            if (SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.ISLOGGEDIN.name)&&!response.isSuccessful && response.code == 401) {
                redirectLogin(context)
            }
            response
        }).build()
    }

    private fun redirectLogin(context: Context) {
        val intent = Intent(ACTION_SESSION_EXPIRED)
        intent.putExtra(NCD_SESSION, true)
        LocalBroadcastManager.getInstance(context).sendBroadcast(intent)
    }


    @Singleton
    @Provides
    fun providesRetrofit(okHttpClient: OkHttpClient, BASE_URL: String): Retrofit =
        Retrofit.Builder()
            .addConverterFactory(GsonConverterFactory.create())
            .baseUrl(BASE_URL)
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

}