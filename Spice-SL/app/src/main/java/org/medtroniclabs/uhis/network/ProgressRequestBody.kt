package org.medtroniclabs.uhis.network

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.Buffer
import okio.BufferedSink
import okio.ForwardingSink
import okio.buffer

/**
 * Wraps [delegate] to report upload progress as a whole percent through [onProgress], called on
 * OkHttp's thread each time the percent changes.
 *
 * The body is one-shot, so OkHttp never writes it twice and the debug logging interceptor skips
 * it instead of reading a large file into memory.
 */
class ProgressRequestBody(
    private val delegate: RequestBody,
    private val onProgress: (percent: Int) -> Unit,
) : RequestBody() {
    override fun contentType(): MediaType? = delegate.contentType()

    override fun contentLength(): Long = delegate.contentLength()

    override fun isOneShot(): Boolean = true

    override fun writeTo(sink: BufferedSink) {
        val total = contentLength()
        var written = 0L
        var lastPercent = -1
        val countingSink = object : ForwardingSink(sink) {
            override fun write(
                source: Buffer,
                byteCount: Long,
            ) {
                super.write(source, byteCount)
                written += byteCount
                if (total > 0) {
                    val percent = (written * 100 / total).toInt().coerceAtMost(100)
                    if (percent != lastPercent) {
                        lastPercent = percent
                        onProgress(percent)
                    }
                }
            }
        }.buffer()
        delegate.writeTo(countingSink)
        countingSink.flush()
    }
}
