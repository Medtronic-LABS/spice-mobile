package org.medtroniclabs.uhis.network.interceptors

import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import timber.log.Timber
import java.io.IOException

/**
 * Converts transport failures into a non-successful response so Retrofit callers use their
 * existing error paths. A marker header keeps this distinguishable from a real backend 503.
 */
class NetworkFailureInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        try {
            chain.proceed(chain.request())
        } catch (exception: IOException) {
            val request = chain.request()
            Timber.w(exception, "Network request failed: ${request.url.host}")
            Response
                .Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(NETWORK_UNAVAILABLE_STATUS)
                .message("Network unavailable")
                .header(NETWORK_FAILURE_HEADER, "true")
                .body("".toResponseBody(null))
                .build()
        }

    companion object {
        const val NETWORK_FAILURE_HEADER = "X-UHIS-Network-Failure"
        const val NETWORK_UNAVAILABLE_STATUS = 503
    }
}
