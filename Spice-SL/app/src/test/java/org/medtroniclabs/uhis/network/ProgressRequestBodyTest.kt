package org.medtroniclabs.uhis.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressRequestBodyTest {
    @Test
    fun writesDelegateBytesAndReportsProgressUpTo100() {
        val bytes = ByteArray(200_000) { it.toByte() }
        val delegate = bytes.toRequestBody("application/octet-stream".toMediaType())
        val reported = mutableListOf<Int>()
        val body = ProgressRequestBody(delegate) { reported += it }

        val sink = Buffer()
        body.writeTo(sink)

        assertArrayEquals(bytes, sink.readByteArray())
        assertEquals(100, reported.last())
        assertEquals(reported.sorted().distinct(), reported)
    }

    @Test
    fun isOneShotAndKeepsDelegateContentTypeAndLength() {
        val delegate = "{}".toRequestBody("application/json".toMediaType())
        val body = ProgressRequestBody(delegate) {}

        assertTrue(body.isOneShot())
        assertEquals(delegate.contentType(), body.contentType())
        assertEquals(delegate.contentLength(), body.contentLength())
    }
}
