package com.example.ai

import com.example.network.SharedHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class GeminiApiKeyMissingException :
    IOException("Configura tu API Key de Gemini en Ajustes para usar las funciones de IA.")

class GeminiApiException(
    val statusCode: Int,
    override val message: String,
    val isTransient: Boolean = false
) : IOException(message)

/**
 * Direct HTTPS client for the Gemini Developer REST API (v1beta).
 * Sends the user's API key strictly via the `x-goog-api-key` HTTP header,
 * never in the URL, logs, or error messages.
 */
class GeminiRestClient {

    suspend fun generateContent(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        prompt: String,
        responseSchema: JSONObject? = null,
        maxOutputTokens: Int = 4096
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) throw GeminiApiKeyMissingException()
        val safeModel = validateModelName(modelName)

        val endpoint = "$BASE_URL/$safeModel:generateContent"
        val body = buildRequestBody(
            systemInstruction = systemInstruction,
            prompt = prompt,
            responseSchema = responseSchema,
            maxOutputTokens = maxOutputTokens
        )

        val (client, request) = buildPostCall(endpoint, cleanKey, body.toString(), READ_TIMEOUT_MS)
        try {
            client.newCall(request).execute().use { response ->
                val code = response.code
                if (!response.isSuccessful) {
                    val errBody = readStreamSafely(response.body?.byteStream(), MAX_ERROR_BYTES)
                    throw mapHttpError(code, errBody, cleanKey)
                }
                val responseText = readStreamSafely(response.body?.byteStream(), MAX_RESPONSE_BYTES)
                extractTextFromCandidateJson(responseText)
            }
        } catch (e: GeminiApiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw GeminiApiException(0, "Tiempo de espera agotado al conectar con Gemini.", isTransient = true)
        } catch (e: UnknownHostException) {
            throw GeminiApiException(0, "Sin conexión a internet para contactar a Gemini.", isTransient = true)
        } catch (e: IOException) {
            throw GeminiApiException(0, "Error de conexión con Gemini. Verifica tu red.", isTransient = true)
        }
    }

    suspend fun generateContentWithParts(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        userParts: JSONArray,
        responseSchema: JSONObject? = null,
        maxOutputTokens: Int = 2048
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) throw GeminiApiKeyMissingException()
        val safeModel = validateModelName(modelName)

        val endpoint = "$BASE_URL/$safeModel:generateContent"
        val body = buildRequestBodyWithParts(
            systemInstruction = systemInstruction,
            userParts = userParts,
            responseSchema = responseSchema,
            maxOutputTokens = maxOutputTokens
        )

        val (client, request) = buildPostCall(endpoint, cleanKey, body.toString(), MULTIMODAL_READ_TIMEOUT_MS)
        try {
            client.newCall(request).execute().use { response ->
                val code = response.code
                if (!response.isSuccessful) {
                    val errBody = readStreamSafely(response.body?.byteStream(), MAX_ERROR_BYTES)
                    throw mapHttpError(code, errBody, cleanKey)
                }
                val responseText = readStreamSafely(response.body?.byteStream(), MAX_RESPONSE_BYTES)
                extractTextFromCandidateJson(responseText)
            }
        } catch (e: GeminiApiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw GeminiApiException(0, "Tiempo de espera agotado al analizar con Gemini.", isTransient = true)
        } catch (e: UnknownHostException) {
            throw GeminiApiException(0, "Sin conexión a internet para contactar a Gemini.", isTransient = true)
        } catch (e: IOException) {
            throw GeminiApiException(0, "Error de conexión con Gemini. Verifica tu red.", isTransient = true)
        }
    }

    fun streamGenerateContent(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        prompt: String,
        maxOutputTokens: Int = 2048
    ): Flow<String> = flow {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) throw GeminiApiKeyMissingException()
        val safeModel = validateModelName(modelName)

        val endpoint = "$BASE_URL/$safeModel:streamGenerateContent?alt=sse"
        val body = buildRequestBody(
            systemInstruction = systemInstruction,
            prompt = prompt,
            responseSchema = null,
            maxOutputTokens = maxOutputTokens
        )

        val (client, request) = buildPostCall(endpoint, cleanKey, body.toString(), STREAM_READ_TIMEOUT_MS)
        try {
            client.newCall(request).execute().use { response ->
                val code = response.code
                if (!response.isSuccessful) {
                    val errBody = readStreamSafely(response.body?.byteStream(), MAX_ERROR_BYTES)
                    throw mapHttpError(code, errBody, cleanKey)
                }

                val accumulated = StringBuilder()
                val stream = response.body?.byteStream()
                    ?: throw GeminiApiException(0, "Gemini devolvió una respuesta vacía.")
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        currentCoroutineContext().ensureActive()
                        val rawLine = line?.trim().orEmpty()
                        if (!rawLine.startsWith("data:")) continue
                        val jsonPayload = rawLine.removePrefix("data:").trim()
                        if (jsonPayload.isEmpty() || jsonPayload == "[DONE]") continue
                        val delta = runCatching { extractTextFromCandidateJson(jsonPayload) }.getOrDefault("")
                        if (delta.isNotEmpty()) {
                            accumulated.append(delta)
                            emit(accumulated.toString())
                        }
                    }
                }
                if (accumulated.isEmpty()) {
                    throw GeminiApiException(0, "Gemini devolvió una respuesta vacía.")
                }
            }
        } catch (e: GeminiApiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw GeminiApiException(0, "Tiempo de espera agotado al conectar con Gemini.", isTransient = true)
        } catch (e: UnknownHostException) {
            throw GeminiApiException(0, "Sin conexión a internet para contactar a Gemini.", isTransient = true)
        } catch (e: IOException) {
            throw GeminiApiException(0, "Error de conexión con Gemini. Verifica tu red.", isTransient = true)
        }
    }.flowOn(Dispatchers.IO)

    suspend fun testConnection(apiKey: String, modelName: String): Result<String> = runCatching {
        val text = generateContent(
            apiKey = apiKey,
            modelName = modelName,
            systemInstruction = "Responde de forma mínima en español.",
            prompt = "Responde únicamente con: OK",
            responseSchema = null,
            maxOutputTokens = 64
        )
        text.trim().ifBlank { "OK" }
    }

    private fun validateModelName(modelName: String): String {
        val clean = modelName.trim().removePrefix("models/")
        if (!GeminiApiKeyStore.MODEL_NAME_REGEX.matches(clean)) {
            throw GeminiApiException(
                404,
                "Nombre de modelo inválido. Usa un identificador como ${GeminiApiKeyStore.DEFAULT_MODEL}."
            )
        }
        return clean
    }

    private fun buildPostCall(
        endpoint: String,
        apiKey: String,
        jsonBody: String,
        readTimeoutMs: Int
    ): Pair<OkHttpClient, Request> {
        val url = URL(endpoint)
        check(url.protocol == "https" && url.host == ALLOWED_HOST) {
            "Destino inválido para Gemini API."
        }
        val client = SharedHttpClient.client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(CONNECT_TIMEOUT_MS.toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .build()
        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .header("x-goog-api-key", apiKey)
            .build()
        return client to request
    }

    private fun buildRequestBody(
        systemInstruction: String,
        prompt: String,
        responseSchema: JSONObject?,
        maxOutputTokens: Int
    ): JSONObject = buildRequestBodyWithParts(
        systemInstruction = systemInstruction,
        userParts = JSONArray().put(JSONObject().put("text", prompt)),
        responseSchema = responseSchema,
        maxOutputTokens = maxOutputTokens
    )

    private fun buildRequestBodyWithParts(
        systemInstruction: String,
        userParts: JSONArray,
        responseSchema: JSONObject?,
        maxOutputTokens: Int
    ): JSONObject {
        val generationConfig = JSONObject().put("maxOutputTokens", maxOutputTokens)
        if (responseSchema != null) {
            generationConfig
                .put("responseMimeType", "application/json")
                .put("responseSchema", responseSchema)
        }

        return JSONObject().apply {
            if (systemInstruction.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemInstruction))
                    )
                )
            }
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", userParts)
                )
            )
            put("generationConfig", generationConfig)
        }
    }

    private fun extractTextFromCandidateJson(rawJson: String): String {
        if (rawJson.isBlank()) return ""
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        return buildString {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                val txt = part.optString("text", "")
                if (txt.isNotEmpty()) append(txt)
            }
        }
    }

    private fun mapHttpError(statusCode: Int, errorBody: String, apiKey: String): GeminiApiException {
        val apiDetail = runCatching {
            JSONObject(errorBody).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("").replace(apiKey, "***").trim()

        val message = when (statusCode) {
            400, 401, 403 -> {
                if (apiDetail.contains("model", ignoreCase = true) && statusCode == 400) {
                    "Solicitud rechazada por Gemini. Verifica el nombre del modelo o tu API Key."
                } else {
                    "API Key de Gemini inválida o sin permisos (HTTP $statusCode). Revísala en Ajustes."
                }
            }
            404 -> "Modelo de Gemini no encontrado o no disponible (HTTP 404). Revisa el nombre en Ajustes."
            429 -> "Límite de cuota de Gemini alcanzado (HTTP 429). Intenta de nuevo más tarde."
            500, 503, 504 -> "El servicio de Gemini no está disponible temporalmente (HTTP $statusCode)."
            else -> "Error al llamar a Gemini (HTTP $statusCode)."
        }

        val isTransient = statusCode in setOf(429, 500, 503, 504)
        return GeminiApiException(statusCode = statusCode, message = message, isTransient = isTransient)
    }

    private fun readStreamSafely(stream: java.io.InputStream?, maxBytes: Int): String {
        if (stream == null) return ""
        return runCatching {
            stream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (total < maxBytes) {
                    val toRead = minOf(buf.size, maxBytes - total)
                    val read = input.read(buf, 0, toRead)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toString(Charsets.UTF_8.name())
            }
        }.getOrDefault("")
    }

    companion object {
        private const val ALLOWED_HOST = "generativelanguage.googleapis.com"
        private const val BASE_URL = "https://$ALLOWED_HOST/v1beta/models"
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MULTIMODAL_READ_TIMEOUT_MS = 45_000
        private const val STREAM_READ_TIMEOUT_MS = 40_000
        private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
        private const val MAX_ERROR_BYTES = 64 * 1024
    }
}
