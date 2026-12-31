package com.example.network

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Process-wide shared [OkHttpClient] reusing a single connection pool, HTTP/2 multiplex,
 * and dispatcher thread pool across Bitget, SimpleFX, CoinGecko, Frankfurter, Gemini,
 * Google Calendar, Google Tasks, and in-app update checks.
 */
object SharedHttpClient {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Reads a [ResponseBody] as UTF-8 while enforcing an explicit upper byte limit
     * to guard against unexpectedly huge responses.
     */
    fun readUtf8Limited(body: ResponseBody?, maxBytes: Int): String {
        if (body == null) return ""
        return body.byteStream().use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8 * 1024)
            var total = 0
            while (total < maxBytes) {
                val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
                if (read == -1) break
                out.write(buf, 0, read)
                total += read
            }
            if (total >= maxBytes && input.read() != -1) {
                throw IOException("Respuesta demasiado grande (límite $maxBytes bytes).")
            }
            out.toString(Charsets.UTF_8.name())
        }
    }
}
