package org.medtroniclabs.uhis.network.interceptors

import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.lang.reflect.Proxy
import java.net.UnknownHostException

class NetworkFailureInterceptorTest {
    private val request = Request.Builder().url("https://offline.invalid/test").build()

    @Test
    fun connectivityLoss_returnsMarkedServiceUnavailableResponse() {
        val response = NetworkFailureInterceptor().intercept(chain { throw UnknownHostException("offline") })

        assertEquals(503, response.code)
        assertEquals("true", response.header(NetworkFailureInterceptor.NETWORK_FAILURE_HEADER))
        assertEquals(request, response.request)
    }

    @Test
    fun successfulRequest_passesThroughUnchanged() {
        val expected = response(200)

        val actual = NetworkFailureInterceptor().intercept(chain { expected })

        assertEquals(expected, actual)
        assertNull(actual.header(NetworkFailureInterceptor.NETWORK_FAILURE_HEADER))
    }

    private fun chain(proceed: () -> Response): Interceptor.Chain =
        Proxy.newProxyInstance(
            Interceptor.Chain::class.java.classLoader,
            arrayOf(Interceptor.Chain::class.java),
        ) { _, method, _ ->
            when (method.name) {
                "request" -> request
                "proceed" -> proceed()
                else -> error("Unexpected Chain method: ${method.name}")
            }
        } as Interceptor.Chain

    private fun response(code: Int): Response =
        Response
            .Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("test")
            .body("".toResponseBody())
            .build()
}
