package com.virtualaction

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

object TapHttpServer {
    const val PORT = 8765

    private val started = AtomicBoolean(false)
    private val clientExecutor = Executors.newCachedThreadPool()
    @Volatile
    private var appContext: Context? = null

    fun isRunning(): Boolean = started.get()

    fun start(context: Context) {
        appContext = context.applicationContext
        if (!started.compareAndSet(false, true)) return

        Thread({
            try {
                ServerSocket(PORT).use { server ->
                    while (started.get()) {
                        val socket = server.accept()
                        clientExecutor.execute { handleClient(socket) }
                    }
                }
            } catch (error: Throwable) {
                started.set(false)
            }
        }, "VirtualActionTapHttpServer").apply {
            isDaemon = true
            start()
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use {
            socket.soTimeout = 3_000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
            try {
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) {
                    writeJson(writer, 400, jsonError("invalid request line"))
                    return
                }
                val method = parts[0].uppercase(Locale.US)
                val path = parts[1].substringBefore("?")
                val headers = readHeaders(reader)
                val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
                val body = readBody(reader, contentLength)

                when {
                    method == "GET" && path == "/health" -> handleHealth(writer)
                    method == "POST" && path == "/tap" -> handleTap(writer, headers, body)
                    else -> writeJson(writer, 404, jsonError("not found"))
                }
            } catch (_: SocketTimeoutException) {
                writeJson(writer, 408, jsonError("request timeout"))
            } catch (error: Throwable) {
                writeJson(writer, 500, jsonError(error.message ?: "internal server error"))
            }
        }
    }

    private fun readHeaders(reader: BufferedReader): Map<String, String> {
        val headers = linkedMapOf<String, String>()
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isEmpty()) break
            val separator = line.indexOf(":")
            if (separator > 0) {
                headers[line.substring(0, separator).trim().lowercase(Locale.US)] =
                    line.substring(separator + 1).trim()
            }
        }
        return headers
    }

    private fun readBody(reader: BufferedReader, contentLength: Int): String {
        if (contentLength <= 0) return ""
        val buffer = CharArray(contentLength)
        var offset = 0
        while (offset < contentLength) {
            val read = reader.read(buffer, offset, contentLength - offset)
            if (read < 0) break
            offset += read
        }
        return String(buffer, 0, offset)
    }

    private fun handleHealth(writer: BufferedWriter) {
        val context = requireContext()
        val bounds = DisplayInfo.bounds(context)
        val body = JSONObject()
            .put("ok", true)
            .put("serverPort", PORT)
            .put("serverRunning", isRunning())
            .put("serviceEnabled", VirtualActionAccessibilityService.isEnabled())
            .put(
                "display",
                JSONObject()
                    .put("width", bounds.width)
                    .put("height", bounds.height)
            )
            .put("ipAddresses", JSONArray(NetworkUtils.localIpv4Addresses()))
        writeJson(writer, 200, body)
    }

    private fun handleTap(
        writer: BufferedWriter,
        headers: Map<String, String>,
        body: String
    ) {
        val context = requireContext()
        val expected = "Bearer ${TokenStore.token(context)}"
        if (headers["authorization"] != expected) {
            writeJson(writer, 401, jsonError("invalid bearer token"))
            return
        }

        val payload = try {
            JSONObject(body)
        } catch (_: Throwable) {
            writeJson(writer, 400, jsonError("invalid json body"))
            return
        }

        if (!payload.has("x") || !payload.has("y")) {
            writeJson(writer, 400, jsonError("x and y are required"))
            return
        }

        val x = payload.optInt("x", Int.MIN_VALUE)
        val y = payload.optInt("y", Int.MIN_VALUE)
        val durationMs = payload.optLong("durationMs", 50L).coerceIn(1L, 5_000L)
        val bounds = DisplayInfo.bounds(context)

        if (!bounds.contains(x, y)) {
            writeJson(
                writer,
                400,
                jsonError("coordinate out of bounds")
                    .put("display", JSONObject().put("width", bounds.width).put("height", bounds.height))
            )
            return
        }

        if (!VirtualActionAccessibilityService.isEnabled()) {
            writeJson(writer, 409, jsonError("accessibility service is not enabled"))
            return
        }

        val latch = CountDownLatch(1)
        var result = TapExecutionResult(false, "tap did not complete")
        val queued = VirtualActionAccessibilityService.tap(x, y, durationMs) {
            result = it
            latch.countDown()
        }
        if (!queued) {
            writeJson(writer, 409, jsonError("accessibility service is not available"))
            return
        }

        val completed = latch.await(2, TimeUnit.SECONDS)
        if (!completed) {
            writeJson(writer, 409, jsonError("gesture timed out"))
            return
        }

        if (result.success) {
            writeJson(
                writer,
                200,
                JSONObject()
                    .put("ok", true)
                    .put("message", result.message)
                    .put("x", x)
                    .put("y", y)
                    .put("durationMs", durationMs)
            )
        } else {
            writeJson(writer, 409, jsonError(result.message))
        }
    }

    private fun writeJson(writer: BufferedWriter, status: Int, body: JSONObject) {
        val responseBody = body.toString()
        writer.write("HTTP/1.1 $status ${reasonPhrase(status)}\r\n")
        writer.write("Content-Type: application/json; charset=utf-8\r\n")
        writer.write("Content-Length: ${responseBody.toByteArray(Charsets.UTF_8).size}\r\n")
        writer.write("Connection: close\r\n")
        writer.write("\r\n")
        writer.write(responseBody)
        writer.flush()
    }

    private fun jsonError(message: String): JSONObject {
        return JSONObject()
            .put("ok", false)
            .put("error", message)
    }

    private fun reasonPhrase(status: Int): String {
        return when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            408 -> "Request Timeout"
            409 -> "Conflict"
            else -> "Internal Server Error"
        }
    }

    private fun requireContext(): Context {
        return appContext ?: error("server context is not initialized")
    }
}
