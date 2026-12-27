package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.crypto.BitgetApiKeyStore
import com.example.data.crypto.BitgetConfigState
import com.example.data.crypto.CryptoMarketService
import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.data.model.FitFast
import com.example.data.model.FitWaterLog
import com.example.data.model.FitWorkout
import com.example.data.model.HabitItem
import com.example.data.model.HabitLog
import com.example.data.model.todayDateKey
import com.example.data.repository.EcosystemDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EcosystemViewModel(
    private val dataSource: EcosystemDataSource,
    private val marketService: CryptoMarketService,
    private val bitgetKeyStore: BitgetApiKeyStore,
    private val currentUserId: String
) : ViewModel() {

    val workouts: StateFlow<List<FitWorkout>> = dataSource.observeWorkouts(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fasts: StateFlow<List<FitFast>> = dataSource.observeFasts(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterLogs: StateFlow<List<FitWaterLog>> = dataSource.observeWaterLogs(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitItem>> = dataSource.observeHabits(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habitLogs: StateFlow<List<HabitLog>> = dataSource.observeHabitLogs(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dcaHoldings: StateFlow<List<DcaHolding>> = dataSource.observeDcaHoldings(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dcaGoals: StateFlow<List<DcaGoal>> = dataSource.observeDcaGoals(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bitgetConfig: StateFlow<BitgetConfigState> = bitgetKeyStore.configState

    private val _liveQuotes = MutableStateFlow<Map<String, CryptoMarketQuote>>(emptyMap())
    val liveQuotes: StateFlow<Map<String, CryptoMarketQuote>> = _liveQuotes.asStateFlow()

    private val _isRefreshingPrices = MutableStateFlow(false)
    val isRefreshingPrices: StateFlow<Boolean> = _isRefreshingPrices.asStateFlow()

    private val _selectedAssetChart = MutableStateFlow<List<CryptoChartPoint>>(emptyList())
    val selectedAssetChart: StateFlow<List<CryptoChartPoint>> = _selectedAssetChart.asStateFlow()

    private val _isLoadingChart = MutableStateFlow(false)
    val isLoadingChart: StateFlow<Boolean> = _isLoadingChart.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var hasSeededSamplesThisSession = false

    fun clearMessage() {
        _message.value = null
    }

    // ==================== FIT ACTIONS ====================

    fun addWorkout(name: String, muscleGroup: String, durationMinutes: Long, calories: Long) {
        viewModelScope.launch {
            dataSource.addWorkout(currentUserId, name, muscleGroup, durationMinutes, calories, todayDateKey())
                .onFailure { _message.value = "Error al guardar rutina: ${it.localizedMessage}" }
        }
    }

    fun toggleWorkout(workout: FitWorkout) {
        viewModelScope.launch {
            dataSource.toggleWorkoutCompleted(currentUserId, workout.id, !workout.completed)
                .onFailure { _message.value = "Error al actualizar rutina." }
        }
    }

    fun deleteWorkout(workout: FitWorkout) {
        viewModelScope.launch {
            dataSource.deleteWorkout(currentUserId, workout.id)
                .onFailure { _message.value = "Error al eliminar rutina." }
        }
    }

    fun startFast(targetHours: Long) {
        viewModelScope.launch {
            // Close any previous active fast first
            fasts.value.filter { it.active }.forEach { prev ->
                dataSource.finishFast(currentUserId, prev.id, System.currentTimeMillis())
            }
            dataSource.startFast(currentUserId, targetHours, System.currentTimeMillis(), todayDateKey())
                .onFailure { _message.value = "Error al iniciar ayuno." }
        }
    }

    fun finishActiveFast(fast: FitFast) {
        viewModelScope.launch {
            dataSource.finishFast(currentUserId, fast.id, System.currentTimeMillis())
                .onFailure { _message.value = "Error al finalizar ayuno." }
        }
    }

    fun adjustTodayWater(deltaMl: Long) {
        val today = todayDateKey()
        val current = waterLogs.value.firstOrNull { it.dateKey == today }
        val nextMl = ((current?.mlConsumed ?: 0L) + deltaMl).coerceIn(0L, 15000L)
        val goal = current?.goalMl ?: 2500L
        viewModelScope.launch {
            dataSource.setWaterLog(currentUserId, today, nextMl, goal)
                .onFailure { _message.value = "Error al registrar agua." }
        }
    }

    fun setTodayWaterGoal(goalMl: Long) {
        val today = todayDateKey()
        val current = waterLogs.value.firstOrNull { it.dateKey == today }
        viewModelScope.launch {
            dataSource.setWaterLog(currentUserId, today, current?.mlConsumed ?: 0L, goalMl)
                .onFailure { _message.value = "Error al guardar meta de agua." }
        }
    }

    // ==================== HÁBITOS ACTIONS ====================

    fun addHabit(name: String, colorIndex: Int, targetPerWeek: Int) {
        viewModelScope.launch {
            dataSource.addHabit(currentUserId, name, colorIndex, "check", targetPerWeek)
                .onFailure { _message.value = "Error al crear hábito." }
        }
    }

    fun deleteHabit(habit: HabitItem) {
        viewModelScope.launch {
            dataSource.deleteHabit(currentUserId, habit.id)
                .onFailure { _message.value = "Error al eliminar hábito." }
        }
    }

    fun toggleHabitForDate(habitId: String, dateKey: String) {
        val existing = habitLogs.value.firstOrNull { it.habitId == habitId && it.dateKey == dateKey }
        val next = !(existing?.completed ?: false)
        viewModelScope.launch {
            dataSource.toggleHabitLog(currentUserId, habitId, dateKey, next)
                .onFailure { _message.value = "Error al actualizar hábito." }
        }
    }

    // ==================== DCA ACTIONS ====================

    fun ensureSampleDcaDataIfEmpty() {
        if (hasSeededSamplesThisSession || bitgetKeyStore.isDemoDataDismissed()) return
        if (dcaHoldings.value.isNotEmpty() || dcaGoals.value.isNotEmpty()) {
            hasSeededSamplesThisSession = true
            return
        }
        hasSeededSamplesThisSession = true
        viewModelScope.launch {
            val samples = listOf(
                Triple("BTC", "Bitcoin", Triple("bitcoin", 0.0425, 81400.0)) to "#F7931A",
                Triple("ETH", "Ethereum", Triple("ethereum", 0.48, 2920.0)) to "#627EEA",
                Triple("SOL", "Solana", Triple("solana", 4.5, 168.0)) to "#14F195",
                Triple("USDC", "USD Coin", Triple("usd-coin", 320.0, 1.0)) to "#2775CA"
            )
            samples.forEach { (data, hex) ->
                val (sym, name, metrics) = data
                val (cgId, qty, avgPrice) = metrics
                dataSource.saveDcaHolding(
                    userId = currentUserId,
                    existingId = null,
                    symbol = sym,
                    name = name,
                    coingeckoId = cgId,
                    quantity = qty,
                    avgBuyPriceUsd = avgPrice,
                    colorHex = hex,
                    isSampleData = true
                )
            }
            dataSource.saveDcaGoal(currentUserId, null, "DCA BTC Semanal", "WEEKLY", 100.0, 100.0, true, true)
            dataSource.saveDcaGoal(currentUserId, null, "Ahorro Spot Mensual", "MONTHLY", 500.0, 320.0, false, true)
            refreshCryptoPrices()
        }
    }

    fun refreshCryptoPrices() {
        val holdings = dcaHoldings.value.ifEmpty {
            listOf(
                DcaHolding(symbol = "BTC", coingeckoId = "bitcoin"),
                DcaHolding(symbol = "ETH", coingeckoId = "ethereum"),
                DcaHolding(symbol = "SOL", coingeckoId = "solana"),
                DcaHolding(symbol = "USDC", coingeckoId = "usd-coin")
            )
        }
        viewModelScope.launch {
            _isRefreshingPrices.value = true
            val result = marketService.fetchLivePrices(holdings.map { it.symbol to it.coingeckoId })
            result.onSuccess { quotes ->
                _liveQuotes.value = _liveQuotes.value + quotes
            }.onFailure {
                _message.value = "Sin conexión para precios en vivo; usando últimos valores."
            }
            _isRefreshingPrices.value = false
        }
    }

    fun loadAssetChart(holding: DcaHolding, timeframe: CryptoTimeframe) {
        val livePrice = _liveQuotes.value[holding.symbol.uppercase()]?.priceUsd ?: holding.avgBuyPriceUsd.coerceAtLeast(1.0)
        viewModelScope.launch {
            _isLoadingChart.value = true
            val points = marketService.fetchChartSeries(
                coingeckoId = holding.coingeckoId,
                symbol = holding.symbol,
                timeframe = timeframe,
                currentPriceFallback = livePrice
            )
            _selectedAssetChart.value = points
            _isLoadingChart.value = false
        }
    }

    fun saveDcaHolding(
        existingId: String?,
        symbol: String,
        name: String,
        quantity: Double,
        avgBuyPriceUsd: Double
    ) {
        val (cgId, colorHex) = resolveCoinMeta(symbol)
        viewModelScope.launch {
            dataSource.saveDcaHolding(
                userId = currentUserId,
                existingId = existingId,
                symbol = symbol,
                name = name.ifBlank { resolveCoinName(symbol) },
                coingeckoId = cgId,
                quantity = quantity,
                avgBuyPriceUsd = avgBuyPriceUsd,
                colorHex = colorHex,
                isSampleData = false
            ).onSuccess {
                refreshCryptoPrices()
            }.onFailure {
                _message.value = "Error al guardar posición DCA."
            }
        }
    }

    fun deleteDcaHolding(holding: DcaHolding) {
        viewModelScope.launch {
            dataSource.deleteDcaHolding(currentUserId, holding.id)
                .onFailure { _message.value = "Error al eliminar crypto." }
        }
    }

    fun saveBitgetCredentials(apiKey: String, secretKey: String, passphrase: String): Boolean {
        val ok = bitgetKeyStore.saveCredentials(apiKey, secretKey, passphrase)
        _message.value = if (ok) {
            "API de Bitget guardada de forma cifrada en este dispositivo."
        } else {
            "Verifica que las 3 credenciales sean válidas y sin espacios."
        }
        return ok
    }

    fun clearBitgetCredentials() {
        bitgetKeyStore.clearCredentials()
        _message.value = "Credenciales de Bitget eliminadas del dispositivo."
    }

    fun clearSampleDcaData() {
        bitgetKeyStore.setDemoDataDismissed(true)
        viewModelScope.launch {
            dataSource.clearAllSampleDcaData(currentUserId, dcaHoldings.value, dcaGoals.value)
                .onSuccess { _message.value = "Datos de ejemplo eliminados." }
                .onFailure { _message.value = "No se pudieron borrar algunos ejemplos." }
        }
    }

    fun restoreSampleDcaData() {
        bitgetKeyStore.setDemoDataDismissed(false)
        hasSeededSamplesThisSession = false
        ensureSampleDcaDataIfEmpty()
    }

    private fun resolveCoinMeta(symbol: String): Pair<String, String> = when (symbol.trim().uppercase()) {
        "BTC" -> "bitcoin" to "#F7931A"
        "ETH" -> "ethereum" to "#627EEA"
        "SOL" -> "solana" to "#14F195"
        "USDC" -> "usd-coin" to "#2775CA"
        "USDT" -> "tether" to "#26A17B"
        "BNB" -> "binancecoin" to "#F3BA2F"
        "XRP" -> "ripple" to "#23292F"
        "ADA" -> "cardano" to "#0033AD"
        "LINK" -> "chainlink" to "#375BD2"
        "AVAX" -> "avalanche-2" to "#E84142"
        else -> symbol.trim().lowercase() to "#8B5CF6"
    }

    private fun resolveCoinName(symbol: String): String = when (symbol.trim().uppercase()) {
        "BTC" -> "Bitcoin"
        "ETH" -> "Ethereum"
        "SOL" -> "Solana"
        "USDC" -> "USD Coin"
        "USDT" -> "Tether"
        "BNB" -> "BNB"
        "XRP" -> "XRP"
        "ADA" -> "Cardano"
        "LINK" -> "Chainlink"
        "AVAX" -> "Avalanche"
        else -> symbol.trim().uppercase()
    }
}
