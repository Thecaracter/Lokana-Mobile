package id.lokana.mobile.agent

import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Minimal HTTP transport over `HttpURLConnection` — no OkHttp on the
 * classpath, and the agent only needs two verbs. The transport is a
 * function type so the LLM client and Telegram API are unit-testable
 * with a fake instead of the network.
 *
 * Throws [HttpException] (with the HTTP status) on non-2xx, and
 * propagates IO exceptions (timeout, no network) as-is so callers
 * can report "periksa koneksi internet".
 */
typealias HttpPost = (url: String, headers: Map<String, String>, body: String) -> String
typealias HttpGet = (url: String, headers: Map<String, String>) -> String

class HttpException(val status: Int, message: String) : Exception("HTTP $status: $message")

object HttpTransport {

    fun post(url: String, headers: Map<String, String>, body: String, timeoutMs: Int = 60_000): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            for ((k, v) in headers) setRequestProperty(k, v)
        }
        connection.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
        // No disconnect(): the body is read in full, so the socket
        // returns to the keep-alive pool for the next request.
        return readResponse(connection)
    }

    fun get(url: String, headers: Map<String, String>, timeoutMs: Int = 30_000): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            for ((k, v) in headers) setRequestProperty(k, v)
        }
        return readResponse(connection)
    }

    /** Hard cap so a hostile/broken endpoint cannot OOM the app. */
    private const val MAX_BODY_BYTES = 10 * 1024 * 1024

    private fun readResponse(connection: HttpURLConnection): String {
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.use { input ->
            val buffer = ByteArray(16 * 1024)
            val out = java.io.ByteArrayOutputStream()
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                if (out.size() + read > MAX_BODY_BYTES) {
                    // Abort the transfer; do not keep this socket.
                    connection.disconnect()
                    throw java.io.IOException("Respons terlalu besar (>10 MB)")
                }
                out.write(buffer, 0, read)
            }
            out.toString(StandardCharsets.UTF_8.name())
        } ?: ""
        if (status !in 200..299) throw HttpException(status, body.take(300))
        return body
    }

    /** Multipart file upload (Telegram sendDocument / sendPhoto). */
    fun postMultipart(
        url: String,
        fields: Map<String, String>,
        fileField: String,
        fileName: String,
        fileBytes: ByteArray,
        mimeType: String = "application/octet-stream",
        timeoutMs: Int = 60_000,
    ): String {
        val boundary = "sodium-${System.currentTimeMillis()}"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        connection.outputStream.use { out ->
                fun partHeaders(name: String, filename: String? = null, type: String? = null) {
                    out.write("--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
                    val disposition = if (filename != null) {
                        "Content-Disposition: form-data; name=\"$name\"; filename=\"$filename\"\r\n"
                    } else {
                        "Content-Disposition: form-data; name=\"$name\"\r\n"
                    }
                    out.write(disposition.toByteArray(StandardCharsets.UTF_8))
                    if (type != null) out.write("Content-Type: $type\r\n".toByteArray(StandardCharsets.UTF_8))
                    out.write("\r\n".toByteArray(StandardCharsets.UTF_8))
                }
                for ((k, v) in fields) {
                    partHeaders(k)
                    out.write(v.toByteArray(StandardCharsets.UTF_8))
                    out.write("\r\n".toByteArray(StandardCharsets.UTF_8))
                }
                partHeaders(fileField, fileName, mimeType)
                out.write(fileBytes)
                out.write("\r\n".toByteArray(StandardCharsets.UTF_8))
                out.write("--$boundary--\r\n".toByteArray(StandardCharsets.UTF_8))
        }
        return readResponse(connection)
    }
}
