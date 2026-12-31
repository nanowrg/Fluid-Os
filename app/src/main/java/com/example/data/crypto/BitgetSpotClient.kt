package com.example.data.crypto

import android.util.Base64
import com.example.network.SharedHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.net.URL
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class BitgetSpotBalance(
    val symbol: String,
    val totalQuantity: Double
)

/**
 * Signed Read-Only Bitget V2 REST client for fetching real Spot account balances.
 * Credentials are read only in memory from Android Keystore and never logged or sent to Firestore.
 * Endpoint: GET https://api.bitget.com/api/v2/spot/account/assets
 */
class BitgetSpotClient {

    private val httpClient by lazy {
        SharedHttpClient.client.newBuilder()
            .connectTimeout(9, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchSpotBalances(credentials: BitgetCredentials): Result<List<BitgetSpotBalance>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val timestamp = System.currentTimeMillis().toString()
                val method = "GET"
                val requestPath = "/api/v2/spot/account/assets"
                val preHash = "$timestamp$method$requestPath"
                val signature = signHmacSha256Base64(preHash, credentials.secretKey)

                val url = URL("https://api.bitget.com$requestPath")
                require(url.protocol.equals("https", ignoreCase = true)) { "Solo HTTPS permitido." }
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .header("ACCESS-KEY", credentials.apiKey)
                    .header("ACCESS-SIGN", signature)
                    .header("ACCESS-TIMESTAMP", timestamp)
                    .header("ACCESS-PASSPHRASE", credentials.passphrase)
                    .header("Content-Type", "application/json")
                    .header("locale", "en-US")
                    .header("User-Agent", "FluidOS-Android/1.0")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val code = response.code
                    val body = SharedHttpClient.readUtf8Limited(response.body, 512_000)
                    if (!response.isSuccessful) {
                        val apiMsg = runCatching { JSONObject(body).optString("msg") }.getOrNull().orEmpty()
                        throw Exception(
                            if (apiMsg.isNotBlank()) "Bitget ($code): $apiMsg"
                            else "Bitget devolvió error HTTP $code"
                        )
                    }
                    val root = JSONObject(body)
                    val apiCode = root.optString("code")
                    if (apiCode != "00000") {
                        throw Exception(root.optString("msg").ifBlank { "Respuesta inválida de Bitget ($apiCode)." })
                    }
                    val data = root.optJSONArray("data") ?: return@runCatching emptyList()
                    val balances = mutableListOf<BitgetSpotBalance>()
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val coin = obj.optString("coin").trim().uppercase()
                        val avail = obj.optString("available").toDoubleOrNull() ?: 0.0
                        val frozen = obj.optString("frozen").toDoubleOrNull() ?: 0.0
                        val locked = obj.optString("locked").toDoubleOrNull() ?: 0.0
                        val total = avail + frozen + locked
                        if (coin.isNotEmpty() && total > 1e-8) {
                            balances.add(BitgetSpotBalance(symbol = coin, totalQuantity = total))
                        }
                    }
                    balances
                }
            }
        }

    private fun signHmacSha256Base64(payload: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        val raw = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(raw, Base64.NO_WRAP)
    }
}
