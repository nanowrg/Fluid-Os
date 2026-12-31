package com.example.data.crypto

import com.example.network.SharedHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.util.concurrent.TimeUnit

data class SimpleFxAccountBalance(
    val login: String,
    val reality: String,
    val currency: String,
    val balance: Double,
    val equity: Double
) {
    val isReal: Boolean get() = reality.equals("REAL", ignoreCase = true)
    val effectiveAmount: Double get() = if (equity > 0.0) equity else balance
}

/**
 * Signed Read-Only SimpleFX REST API v3 client.
 * Flow:
 *  1) POST https://rest.simplefx.com/api/v3/auth/key -> Bearer JWT token
 *  2) GET  https://rest.simplefx.com/api/v3/accounts -> account balances & equity
 * Credentials remain strictly in memory and are never logged or sent to Firestore.
 */
class SimpleFxClient {

    private val httpClient by lazy {
        SharedHttpClient.client.newBuilder()
            .connectTimeout(9, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchAccounts(credentials: SimpleFxCredentials): Result<List<SimpleFxAccountBalance>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = authenticate(credentials)
                val body = httpGetWithBearer("https://rest.simplefx.com/api/v3/accounts", token)
                parseAccounts(body)
            }
        }

    private fun authenticate(credentials: SimpleFxCredentials): String {
        val url = URL("https://rest.simplefx.com/api/v3/auth/key")
        require(url.protocol.equals("https", ignoreCase = true)) { "Solo HTTPS permitido." }
        val payload = JSONObject()
            .put("clientId", credentials.clientId)
            .put("clientSecret", credentials.clientSecret)
            .toString()
        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .header("Accept", "application/json")
            .header("User-Agent", "FluidOS-Android/1.0")
            .build()
        httpClient.newCall(request).execute().use { response ->
            val code = response.code
            val body = SharedHttpClient.readUtf8Limited(response.body, 256_000)
            if (!response.isSuccessful) {
                val msg = runCatching { JSONObject(body).optString("message") }.getOrNull().orEmpty()
                throw Exception(if (msg.isNotBlank()) "SimpleFX Auth ($code): $msg" else "SimpleFX Auth error HTTP $code")
            }
            val root = JSONObject(body)
            val data = root.optJSONObject("data")
            val token = data?.optString("token").orEmpty().ifBlank { root.optString("token") }
            if (token.isBlank()) {
                throw Exception(root.optString("message").ifBlank { "SimpleFX no devolvió token de acceso." })
            }
            return token
        }
    }

    private fun httpGetWithBearer(endpoint: String, token: String): String {
        val url = URL(endpoint)
        require(url.protocol.equals("https", ignoreCase = true)) { "Solo HTTPS permitido." }
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .header("User-Agent", "FluidOS-Android/1.0")
            .build()
        httpClient.newCall(request).execute().use { response ->
            val code = response.code
            val body = SharedHttpClient.readUtf8Limited(response.body, 512_000)
            if (!response.isSuccessful) {
                val msg = runCatching { JSONObject(body).optString("message") }.getOrNull().orEmpty()
                throw Exception(if (msg.isNotBlank()) "SimpleFX ($code): $msg" else "SimpleFX devolvió error HTTP $code")
            }
            return body
        }
    }

    internal fun parseAccounts(body: String): List<SimpleFxAccountBalance> {
        val trimmed = body.trim()
        val array: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            else -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("data") ?: JSONArray()
            }
        }
        val out = mutableListOf<SimpleFxAccountBalance>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val login = obj.optString("login").ifBlank { obj.optString("account") }.ifBlank { obj.optLong("accountId", 0L).takeIf { it > 0L }?.toString().orEmpty() }
            val reality = obj.optString("reality", "REAL").uppercase()
            val currency = obj.optString("currency", "USD").trim().uppercase()
            val balance = obj.optDouble("balance", 0.0).takeIf { !it.isNaN() } ?: 0.0
            val equity = obj.optDouble("equity", balance).takeIf { !it.isNaN() } ?: balance
            if (currency.isNotEmpty() && (balance > 1e-8 || equity > 1e-8)) {
                out.add(
                    SimpleFxAccountBalance(
                        login = login,
                        reality = reality,
                        currency = currency,
                        balance = balance,
                        equity = equity
                    )
                )
            }
        }
        return out
    }
}
