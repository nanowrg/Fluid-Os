package com.example.data.crypto

import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sin

/**
 * Fetches live public spot prices and historical market charts with zero API key required.
 * Primary: CoinGecko public API. Fallback for spot tickers: Bitget public ticker API.
 * Strictly HTTPS, bounded timeouts, safe JSON parsing.
 */
class CryptoMarketService {

    private val priceCache = ConcurrentHashMap<String, CryptoMarketQuote>()
    private val chartCache = ConcurrentHashMap<String, Pair<Long, List<CryptoChartPoint>>>()

    suspend fun fetchLivePrices(
        assets: List<Pair<String, String>> // (symbol, coingeckoId)
    ): Result<Map<String, CryptoMarketQuote>> = withContext(Dispatchers.IO) {
        if (assets.isEmpty()) return@withContext Result.success(emptyMap())
        val uniqueIds = assets.map { it.second.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
        val symbolById = assets.associate { it.second.trim().lowercase() to it.first.uppercase() }

        // 1. Primary: CoinGecko simple/price
        val quotes = mutableMapOf<String, CryptoMarketQuote>()
        val now = System.currentTimeMillis()
        runCatching {
            val encodedIds = URLEncoder.encode(uniqueIds.joinToString(","), "UTF-8")
            val endpoint = "https://api.coingecko.com/api/v3/simple/price" +
                "?ids=$encodedIds&vs_currencies=usd&include_24hr_change=true"
            val body = httpGet(endpoint)
            val json = JSONObject(body)
            uniqueIds.forEach { id ->
                val obj = json.optJSONObject(id) ?: return@forEach
                val price = obj.optDouble("usd", Double.NaN)
                if (!price.isNaN() && price > 0.0) {
                    val change = obj.optDouble("usd_24h_change", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val sym = symbolById[id] ?: id.uppercase()
                    val quote = CryptoMarketQuote(
                        coingeckoId = id,
                        symbol = sym,
                        priceUsd = price,
                        change24hPct = change,
                        updatedAtMillis = now
                    )
                    quotes[sym] = quote
                    priceCache[sym] = quote
                }
            }
        }

        // 2. Per-symbol fallback: Bitget public spot tickers (no auth required)
        val missingAssets = assets.distinctBy { it.first.uppercase() }
            .filter { !quotes.containsKey(it.first.uppercase()) }
        var lastError: Throwable? = null
        if (missingAssets.isNotEmpty()) {
            missingAssets.forEach { (rawSym, cgId) ->
                val sym = rawSym.uppercase()
                if (sym == "USDC" || sym == "USDT") {
                    val q = CryptoMarketQuote(cgId, sym, 1.0, 0.0, now)
                    quotes[sym] = q
                    priceCache[sym] = q
                } else {
                    runCatching {
                        val pair = "${sym}USDT"
                        val body = httpGet("https://api.bitget.com/api/v2/spot/market/tickers?symbol=$pair")
                        val root = JSONObject(body)
                        val data = root.optJSONArray("data")
                        val first = data?.optJSONObject(0)
                        val lastPr = first?.optString("lastPr")?.toDoubleOrNull()
                        val changeUtc = first?.optString("change24h")?.toDoubleOrNull() ?: 0.0
                        if (lastPr != null && lastPr > 0.0) {
                            val q = CryptoMarketQuote(
                                coingeckoId = cgId,
                                symbol = sym,
                                priceUsd = lastPr,
                                change24hPct = changeUtc * 100.0,
                                updatedAtMillis = now
                            )
                            quotes[sym] = q
                            priceCache[sym] = q
                        }
                    }.onFailure { lastError = it }
                }
            }
        }

        if (quotes.isNotEmpty()) {
            return@withContext Result.success(quotes)
        }
        if (priceCache.isNotEmpty()) {
            return@withContext Result.success(priceCache.toMap())
        }
        Result.failure(lastError ?: Exception("No se pudieron cargar precios en vivo."))
    }

    data class ChartSeriesResult(
        val points: List<CryptoChartPoint>,
        val isApproximate: Boolean
    )

    suspend fun fetchChartSeries(
        coingeckoId: String,
        symbol: String,
        timeframe: CryptoTimeframe,
        currentPriceFallback: Double
    ): List<CryptoChartPoint> =
        fetchChartSeriesWithMeta(coingeckoId, symbol, timeframe, currentPriceFallback).points

    suspend fun fetchChartSeriesWithMeta(
        coingeckoId: String,
        symbol: String,
        timeframe: CryptoTimeframe,
        currentPriceFallback: Double
    ): ChartSeriesResult = withContext(Dispatchers.IO) {
        val safeId = coingeckoId.trim().lowercase()
        val cacheKey = "${safeId}_${timeframe.name}"
        val now = System.currentTimeMillis()
        val cached = chartCache[cacheKey]
        val cacheMaxAge = if (timeframe == CryptoTimeframe.H1) 30_000L else 90_000L
        if (cached != null && now - cached.first < cacheMaxAge && cached.second.size >= 4) {
            return@withContext ChartSeriesResult(cached.second, isApproximate = false)
        }

        // Try CoinGecko public market_chart
        val live = runCatching {
            val encodedId = URLEncoder.encode(safeId, "UTF-8")
            val endpoint = "https://api.coingecko.com/api/v3/coins/$encodedId/market_chart" +
                "?vs_currency=usd&days=${timeframe.daysParam}"
            val body = httpGet(endpoint)
            val root = JSONObject(body)
            val prices: JSONArray = root.optJSONArray("prices") ?: JSONArray()
            val out = ArrayList<CryptoChartPoint>(prices.length())
            for (i in 0 until prices.length()) {
                val entry = prices.optJSONArray(i) ?: continue
                val ts = entry.optLong(0, 0L)
                val p = entry.optDouble(1, Double.NaN)
                if (ts > 0L && !p.isNaN() && p > 0.0) {
                    out.add(CryptoChartPoint(ts, p))
                }
            }
            downsample(out, maxPoints = 48)
        }.getOrNull()

        if (!live.isNullOrEmpty() && live.size >= 4) {
            chartCache[cacheKey] = now to live
            return@withContext ChartSeriesResult(live, isApproximate = false)
        }

        // Try Bitget public candles fallback
        val bitgetCandles = if (symbol.uppercase() !in setOf("USDC", "USDT")) {
            runCatching {
                val granularity = when (timeframe) {
                    CryptoTimeframe.H1 -> "1min"
                    CryptoTimeframe.D1 -> "1h"
                    CryptoTimeframe.W1 -> "4h"
                    CryptoTimeframe.M1 -> "1day"
                    CryptoTimeframe.Y1 -> "1week"
                }
                val limit = when (timeframe) {
                    CryptoTimeframe.H1 -> 60
                    CryptoTimeframe.D1 -> 24
                    CryptoTimeframe.W1 -> 42
                    CryptoTimeframe.M1 -> 30
                    CryptoTimeframe.Y1 -> 52
                }
                val endpoint = "https://api.bitget.com/api/v2/spot/market/candles" +
                    "?symbol=${symbol.uppercase()}USDT&granularity=$granularity&limit=$limit"
                val root = JSONObject(httpGet(endpoint))
                val data = root.optJSONArray("data") ?: JSONArray()
                val out = ArrayList<CryptoChartPoint>(data.length())
                for (i in 0 until data.length()) {
                    val row = data.optJSONArray(i) ?: continue
                    val ts = row.optString(0).toLongOrNull() ?: continue
                    val close = row.optString(4).toDoubleOrNull() ?: continue
                    out.add(CryptoChartPoint(ts, close))
                }
                out.sortedBy { it.timestampMillis }
            }.getOrNull()
        } else null

        if (!bitgetCandles.isNullOrEmpty() && bitgetCandles.size >= 4) {
            chartCache[cacheKey] = now to bitgetCandles
            return@withContext ChartSeriesResult(bitgetCandles, isApproximate = false)
        }

        // Graceful fallback anchored to latest live/reference price (never crashes offline)
        if (cached != null && cached.second.isNotEmpty()) {
            return@withContext ChartSeriesResult(cached.second, isApproximate = false)
        }
        ChartSeriesResult(
            points = buildStableFallbackSeries(
                anchorPrice = priceCache[symbol.uppercase()]?.priceUsd ?: currentPriceFallback.coerceAtLeast(0.01),
                isStable = symbol.uppercase() in setOf("USDC", "USDT"),
                timeframe = timeframe
            ),
            isApproximate = true
        )
    }

    private fun buildStableFallbackSeries(
        anchorPrice: Double,
        isStable: Boolean,
        timeframe: CryptoTimeframe
    ): List<CryptoChartPoint> {
        val now = System.currentTimeMillis()
        val points = 32
        val spanMs = when (timeframe) {
            CryptoTimeframe.H1 -> 3_600_000L
            CryptoTimeframe.D1 -> 86_400_000L
            CryptoTimeframe.W1 -> 7 * 86_400_000L
            CryptoTimeframe.M1 -> 30 * 86_400_000L
            CryptoTimeframe.Y1 -> 365 * 86_400_000L
        }
        val volatility = if (isStable) 0.0012 else when (timeframe) {
            CryptoTimeframe.H1 -> 0.008
            CryptoTimeframe.D1 -> 0.025
            CryptoTimeframe.W1 -> 0.055
            CryptoTimeframe.M1 -> 0.11
            CryptoTimeframe.Y1 -> 0.28
        }
        val startMs = now - spanMs
        return List(points) { idx ->
            val t = idx.toDouble() / (points - 1).toDouble()
            val wave = sin(t * 7.2) * 0.55 + sin(t * 13.7 + 1.1) * 0.25 + (t - 0.5) * 0.45
            val factor = if (idx == points - 1) 1.0 else (1.0 + wave * volatility)
            CryptoChartPoint(
                timestampMillis = startMs + (spanMs * t).toLong(),
                priceUsd = (anchorPrice * factor).coerceAtLeast(0.0001)
            )
        }
    }

    private fun downsample(list: List<CryptoChartPoint>, maxPoints: Int): List<CryptoChartPoint> {
        if (list.size <= maxPoints) return list
        val step = (list.size - 1).toDouble() / (maxPoints - 1).toDouble()
        return List(maxPoints) { i -> list[(i * step).toInt().coerceIn(0, list.lastIndex)] }
    }

    private fun httpGet(urlString: String): String {
        val url = URL(urlString)
        require(url.protocol.equals("https", ignoreCase = true)) { "Solo HTTPS permitido." }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "FluidOS-Android/1.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw Exception("HTTP $code")
            }
            val sb = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                val buf = CharArray(2048)
                var total = 0
                while (true) {
                    val read = reader.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_RESPONSE_CHARS) break
                    sb.appendRange(buf, 0, read)
                }
            }
            return sb.toString()
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val MAX_RESPONSE_CHARS = 512_000
    }
}
