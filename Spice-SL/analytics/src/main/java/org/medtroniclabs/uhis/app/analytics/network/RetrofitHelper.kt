package org.medtroniclabs.uhis.app.analytics.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitHelper {
    fun initializeRetrofit(
        baseUrl: String,
        authorizationToken: String,
        buildType: String?,
    ): ApiService {
        val retrofit = Retrofit
            .Builder()
            .baseUrl(baseUrl)
            .client(createClient(authorizationToken, buildType))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        return retrofit.create(ApiService::class.java)
    }

    private fun createClient(
        authorizationToken: String,
        buildType: String?,
    ): OkHttpClient =
        OkHttpClient
            .Builder()
            .apply {
                addHeaders(authorizationToken)
                // Add logging interceptor only in case of debug build
                if ("debug".equals(buildType, true)) {
                    addLoggingInterceptor()
                }
            }.build()

    private fun OkHttpClient.Builder.addHeaders(authorizationToken: String): OkHttpClient.Builder {
        addInterceptor { chain ->
            val request = chain
                .request()
                .newBuilder()
                .apply {
                    addHeader(AnalyticsDefinedParams.AUTHORIZATION, authorizationToken)
                    addHeader(AnalyticsDefinedParams.CLIENT, AnalyticsDefinedParams.CLIENT_CONSTANT)
                }.build()
            chain.proceed(request)
        }
        return this
    }

    private fun OkHttpClient.Builder.addLoggingInterceptor(): OkHttpClient.Builder {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        addInterceptor(loggingInterceptor)
        return this
    }
}
