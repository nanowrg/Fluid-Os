package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.crypto.BitgetApiKeyStore
import com.example.data.crypto.BitgetConfigState
import com.example.data.crypto.CryptoMarketService
import com.example.data.fit.FitPrefsStore
import com.example.data.fit.WaterQuickPrefs
import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.data.model.DcaTransaction
import com.example.data.model.FitFast
import com.example.data.model.FitRoutineLog
import com.example.data.model.FitSmokeConfig
import com.example.data.model.FitSmokeDay
import com.example.data.model.FitWaterEntry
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
    private val currentUserId: String,
    private val fitPrefsStore: FitPrefsStore? = null
) : ViewModel() {

    val routineLogs: StateFlow<List<FitRoutineLog>> = dataSource.observeRoutineLogs(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workouts: StateFlow<List<FitWorkout>> = dataSource.observeWorkouts(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fasts: StateFlow<List<FitFast>> = dataSource.observeFasts(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterLogs: StateFlow<List<FitWaterLog>> = dataSource.observeWaterLogs(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterEntries: StateFlow<List<FitWaterEntry>> = dataSource.observeWaterEntries(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterPrefs: StateFlow<WaterQuickPrefs> =
        fitPrefsStore?.waterPrefs ?: MutableStateFlow(WaterQuickPrefs()).asStateFlow()

    val smokeConfig: StateFlow<FitSmokeConfig?> = dataSource.observeSmokeConfig(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val smokeDays: StateFlow<List<FitSmokeDay>> = dataSource.observeSmokeDays(currentUserId)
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

    val dcaTransactions: StateFlow<List<DcaTransaction>> = dataSource.observeDcaTransactions(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dcaGoals: StateFlow<List<DcaGoal>> = dataSource.observeDcaGoals(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bitgetConfig: StateFlow<BitgetConfigState> = bitgetKeyStore.configState

    private val _liveQuotes = MutableStateFlow<Map<String, CryptoMarketQuote>>(emptyMap())
    val liveQuotes: StateFlow<Map<String, CryptoMarketQuote>> = _liveQuotes.asStateFlow()

    // Direction of most recent quote change: +1 up, -1 down, 0 unchanged
    private val _priceTickDirection = MutableStateFlow<Map<String, Int>>(emptyMap())
    val priceTickDirection: StateFlow<Map<String, Int>> = _priceTickDirection.asStateFlow()

    private val _lastPriceUpdateMillis = MutableStateFlow(0L)
    val lastPriceUpdateMillis: StateFlow<Long> = _lastPriceUpdateMillis.asStateFlow()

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

    // ==================== FIT: FIXED ROUTINES ====================

    fun toggleRoutineSession(dateKey: String, routineId: String, isMorning: Boolean) {
        val current = routineLogs.value.firstOrNull { it.dateKey == dateKey }
        val nextMorning = if (isMorning) !(current?.morningDone ?: false) else (current?.morningDone ?: false)
        val nextAfternoon = if (!isMorning) !(current?.afternoonDone ?: false) else (current?.afternoonDone ?: false)
        viewModelScope.launch {
            dataSource.setRoutineSessionDone(currentUserId, dateKey, routineId, nextMorning, nextAfternoon)
                .onFailure { _message.value = "Error al guardar rutina: ${it.localizedMessage}" }
        }
    }

    // ==================== FIT: FASTING ====================

    fun startFast(targetHours: Long, startMillis: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            fasts.value.filter { it.active }.forEach { prev ->
                dataSource.finishFast(currentUserId, prev.id, System.currentTimeMillis())
            }
            dataSource.startFast(currentUserId, targetHours, startMillis, todayDateKey(startMillis))
                .onFailure { _message.value = "Error al iniciar ayuno." }
        }
    }

    fun updateFast(fast: FitFast, startMillis: Long, endMillis: Long, targetHours: Long) {
        viewModelScope.launch {
            dataSource.updateFast(
                userId = currentUserId,
                fastId = fast.id,
                startMillis = startMillis,
                endMillis = endMillis,
                targetHours = targetHours,
                active = fast.active,
                dateKey = todayDateKey(startMillis)
            ).onFailure { _message.value = "Error al editar ayuno." }
        }
    }

    fun finishActiveFast(fast: FitFast) {
        viewModelScope.launch {
            dataSource.finishFast(currentUserId, fast.id, System.currentTimeMillis())
                .onFailure { _message.value = "Error al finalizar ayuno." }
        }
    }

    fun deleteFast(fast: FitFast) {
        viewModelScope.launch {
            dataSource.deleteFast(currentUserId, fast.id)
                .onFailure { _message.value = "Error al eliminar ayuno." }
        }
    }

    // ==================== FIT: WATER ====================

    fun addWaterIntake(ml: Long, dateKey: String = todayDateKey()) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            dataSource.addWaterEntry(currentUserId, dateKey, ml.coerceIn(10L, 5000L), now)
                .onSuccess {
                    val newTotal = waterEntries.value
                        .filter { it.dateKey == dateKey }
                        .sumOf { it.ml } + ml.coerceIn(10L, 5000L)
                    val existingGoal = waterLogs.value.firstOrNull { it.dateKey == dateKey }?.goalMl
                        ?: waterPrefs.value.defaultGoalMl
                    dataSource.setWaterLog(currentUserId, dateKey, newTotal.coerceAtLeast(0L), existingGoal)
                }
                .onFailure { _message.value = "Error al registrar agua." }
        }
    }

    fun updateWaterEntry(entry: FitWaterEntry, newMl: Long, newTimeMillis: Long) {
        viewModelScope.launch {
            dataSource.updateWaterEntry(currentUserId, entry.id, newMl, newTimeMillis)
                .onSuccess {
                    val updatedSum = waterEntries.value
                        .filter { it.dateKey == entry.dateKey }
                        .sumOf { if (it.id == entry.id) newMl.coerceIn(10L, 5000L) else it.ml }
                    val existingGoal = waterLogs.value.firstOrNull { it.dateKey == entry.dateKey }?.goalMl
                        ?: waterPrefs.value.defaultGoalMl
                    dataSource.setWaterLog(currentUserId, entry.dateKey, updatedSum, existingGoal)
                }
                .onFailure { _message.value = "Error al editar toma de agua." }
        }
    }

    fun deleteWaterEntry(entry: FitWaterEntry) {
        viewModelScope.launch {
            dataSource.deleteWaterEntry(currentUserId, entry.id)
                .onSuccess {
                    val updatedSum = waterEntries.value
                        .filter { it.dateKey == entry.dateKey && it.id != entry.id }
                        .sumOf { it.ml }
                    val existingGoal = waterLogs.value.firstOrNull { it.dateKey == entry.dateKey }?.goalMl
                        ?: waterPrefs.value.defaultGoalMl
                    dataSource.setWaterLog(currentUserId, entry.dateKey, updatedSum, existingGoal)
                }
                .onFailure { _message.value = "Error al eliminar toma de agua." }
        }
    }

    fun setTodayWaterGoal(goalMl: Long, dateKey: String = todayDateKey()) {
        val clamped = goalMl.coerceIn(500L, 10000L)
        fitPrefsStore?.updateDefaultGoal(clamped)
        val currentSum = waterEntries.value
            .filter { it.dateKey == dateKey }
            .sumOf { it.ml }
            .takeIf { it > 0L }
            ?: (waterLogs.value.firstOrNull { it.dateKey == dateKey }?.mlConsumed ?: 0L)
        viewModelScope.launch {
            dataSource.setWaterLog(currentUserId, dateKey, currentSum, clamped)
                .onFailure { _message.value = "Error al guardar meta diaria." }
        }
    }

    fun updateWaterQuickPresets(presetsMl: List<Long>) {
        fitPrefsStore?.updatePresets(presetsMl)
        _message.value = "Botones rápidos actualizados."
    }

    // ==================== FIT: SMOKE-FREE ====================

    fun saveSmokeConfig(quitMillis: Long, cigsPerDay: Long, packPrice: Double, cigsPerPack: Long) {
        viewModelScope.launch {
            dataSource.saveSmokeConfig(currentUserId, quitMillis, cigsPerDay, packPrice, cigsPerPack)
                .onFailure { _message.value = "Error al guardar configuración sin humo." }
        }
    }

    fun setSmokeDayStatus(dateKey: String, status: String) {
        viewModelScope.launch {
            dataSource.setSmokeDayStatus(currentUserId, dateKey, status)
                .onFailure { _message.value = "Error al actualizar día sin humo." }
        }
    }

    fun registerSmokeRelapse() {
        val now = System.currentTimeMillis()
        val cfg = smokeConfig.value
        val today = todayDateKey(now)
        viewModelScope.launch {
            dataSource.setSmokeDayStatus(currentUserId, today, "SMOKED")
            dataSource.saveSmokeConfig(
                userId = currentUserId,
                quitMillis = now,
                cigsPerDay = cfg?.cigsPerDay ?: 10L,
                packPrice = cfg?.packPrice ?: 5.0,
                cigsPerPack = cfg?.cigsPerPack ?: 20L
            )
            _message.value = "Contador reiniciado. Hoy quedó registrado; retoma el ritmo."
        }
    }

    // ==================== HÁBITOS ====================

    fun addHabit(name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String = "ANY") {
        viewModelScope.launch {
            dataSource.addHabit(currentUserId, name, colorIndex, "check", targetPerWeek, timeOfDay)
                .onFailure { _message.value = "Error al crear hábito." }
        }
    }

    fun updateHabit(habit: HabitItem, name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String, archived: Boolean) {
        viewModelScope.launch {
            dataSource.updateHabit(currentUserId, habit.id, name, colorIndex, targetPerWeek, timeOfDay, archived)
                .onFailure { _message.value = "Error al actualizar hábito." }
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

    // ==================== DCA LEDGER (AUTO WEIGHTED AVG) ====================

    fun ensureSampleDcaDataIfEmpty() {
        if (hasSeededSamplesThisSession || bitgetKeyStore.isDemoDataDismissed()) return
        if (dcaHoldings.value.isNotEmpty() || dcaTransactions.value.isNotEmpty()) {
            hasSeededSamplesThisSession = true
            return
        }
        hasSeededSamplesThisSession = true
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val sampleTxs = listOf(
                DcaTransaction(symbol = "BTC", name = "Bitcoin", coingeckoId = "bitcoin", exchange = "Bitget", quantity = 0.025, priceUsd = 78200.0, feeUsd = 1.9, timestampMillis = now - 35 * dayMs, isSampleData = true),
                DcaTransaction(symbol = "BTC", name = "Bitcoin", coingeckoId = "bitcoin", exchange = "Binance", quantity = 0.0175, priceUsd = 85970.0, feeUsd = 1.5, timestampMillis = now - 9 * dayMs, isSampleData = true),
                DcaTransaction(symbol = "ETH", name = "Ethereum", coingeckoId = "ethereum", exchange = "Bitget", quantity = 0.30, priceUsd = 2810.0, feeUsd = 0.8, timestampMillis = now - 24 * dayMs, isSampleData = true),
                DcaTransaction(symbol = "ETH", name = "Ethereum", coingeckoId = "ethereum", exchange = "Kraken", quantity = 0.18, priceUsd = 3103.0, feeUsd = 0.6, timestampMillis = now - 5 * dayMs, isSampleData = true),
                DcaTransaction(symbol = "SOL", name = "Solana", coingeckoId = "solana", exchange = "Bybit", quantity = 4.5, priceUsd = 168.0, feeUsd = 0.5, timestampMillis = now - 14 * dayMs, isSampleData = true),
                DcaTransaction(symbol = "USDC", name = "USD Coin", coingeckoId = "usd-coin", exchange = "Bitget", quantity = 320.0, priceUsd = 1.0, feeUsd = 0.0, timestampMillis = now - 3 * dayMs, isSampleData = true)
            )
            sampleTxs.forEach { tx ->
                dataSource.saveDcaTransaction(
                    userId = currentUserId,
                    existingId = null,
                    symbol = tx.symbol,
                    name = tx.name,
                    coingeckoId = tx.coingeckoId,
                    exchange = tx.exchange,
                    quantity = tx.quantity,
                    priceUsd = tx.priceUsd,
                    feeUsd = tx.feeUsd,
                    timestampMillis = tx.timestampMillis,
                    isSampleData = true
                )
            }
            sampleTxs.groupBy { it.symbol }.forEach { (sym, group) ->
                val totalQty = group.sumOf { it.quantity }
                val totalCost = group.sumOf { it.quantity * it.priceUsd + it.feeUsd }
                val avg = if (totalQty > 0) totalCost / totalQty else 0.0
                val (cgId, hex) = resolveCoinMeta(sym)
                dataSource.saveDcaHolding(
                    userId = currentUserId,
                    existingId = null,
                    symbol = sym,
                    name = group.first().name,
                    coingeckoId = cgId,
                    quantity = totalQty,
                    avgBuyPriceUsd = avg,
                    colorHex = hex,
                    isSampleData = true
                )
            }
            refreshCryptoPrices(silent = true)
        }
    }

    fun refreshCryptoPrices(silent: Boolean = false) {
        val holdings = dcaHoldings.value.ifEmpty {
            listOf(
                DcaHolding(symbol = "BTC", coingeckoId = "bitcoin"),
                DcaHolding(symbol = "ETH", coingeckoId = "ethereum"),
                DcaHolding(symbol = "SOL", coingeckoId = "solana"),
                DcaHolding(symbol = "USDC", coingeckoId = "usd-coin")
            )
        }
        viewModelScope.launch {
            if (!silent) _isRefreshingPrices.value = true
            val result = marketService.fetchLivePrices(holdings.map { it.symbol to it.coingeckoId })
            result.onSuccess { newQuotes ->
                val old = _liveQuotes.value
                val directions = mutableMapOf<String, Int>()
                newQuotes.forEach { (sym, q) ->
                    val prev = old[sym]?.priceUsd
                    directions[sym] = when {
                        prev == null -> 0
                        q.priceUsd > prev + 0.00001 -> 1
                        q.priceUsd < prev - 0.00001 -> -1
                        else -> 0
                    }
                }
                _priceTickDirection.value = directions
                _liveQuotes.value = old + newQuotes
                _lastPriceUpdateMillis.value = System.currentTimeMillis()
            }.onFailure {
                if (!silent) _message.value = "Sin conexión para precios en vivo; usando últimos valores."
            }
            if (!silent) _isRefreshingPrices.value = false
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

    /**
     * Logs or edits a manual spot purchase (from any exchange/broker) and
     * automatically recalculates weighted average buy price and total quantity.
     */
    fun saveDcaTransaction(
        existingId: String?,
        symbol: String,
        name: String,
        exchange: String,
        quantity: Double,
        priceUsd: Double,
        feeUsd: Double = 0.0,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val cleanSym = symbol.trim().uppercase()
        val (cgId, colorHex) = resolveCoinMeta(cleanSym)
        val cleanName = name.ifBlank { resolveCoinName(cleanSym) }
        viewModelScope.launch {
            dataSource.saveDcaTransaction(
                userId = currentUserId,
                existingId = existingId,
                symbol = cleanSym,
                name = cleanName,
                coingeckoId = cgId,
                exchange = exchange.ifBlank { "Bitget" },
                quantity = quantity,
                priceUsd = priceUsd,
                feeUsd = feeUsd,
                timestampMillis = timestampMillis,
                isSampleData = false
            ).onSuccess { savedId ->
                recomputeHoldingForSymbol(
                    symbol = cleanSym,
                    name = cleanName,
                    coingeckoId = cgId,
                    colorHex = colorHex,
                    pendingTx = DcaTransaction(
                        id = savedId,
                        userId = currentUserId,
                        symbol = cleanSym,
                        name = cleanName,
                        coingeckoId = cgId,
                        exchange = exchange.ifBlank { "Bitget" },
                        quantity = quantity,
                        priceUsd = priceUsd,
                        feeUsd = feeUsd,
                        timestampMillis = timestampMillis,
                        isSampleData = false
                    ),
                    removedTxId = null
                )
                refreshCryptoPrices(silent = true)
                _message.value = "Compra registrada · Precio promedio recalculado."
            }.onFailure {
                _message.value = "Error al guardar compra spot."
            }
        }
    }

    fun deleteDcaTransaction(tx: DcaTransaction) {
        val (cgId, colorHex) = resolveCoinMeta(tx.symbol)
        viewModelScope.launch {
            dataSource.deleteDcaTransaction(currentUserId, tx.id)
                .onSuccess {
                    recomputeHoldingForSymbol(
                        symbol = tx.symbol.uppercase(),
                        name = tx.name,
                        coingeckoId = cgId,
                        colorHex = colorHex,
                        pendingTx = null,
                        removedTxId = tx.id
                    )
                    _message.value = "Compra eliminada · Promedio actualizado."
                }
                .onFailure { _message.value = "Error al eliminar compra." }
        }
    }

    fun deleteDcaHolding(holding: DcaHolding) {
        viewModelScope.launch {
            dcaTransactions.value
                .filter { it.symbol.equals(holding.symbol, ignoreCase = true) }
                .forEach { dataSource.deleteDcaTransaction(currentUserId, it.id) }
            dataSource.deleteDcaHolding(currentUserId, holding.id)
                .onFailure { _message.value = "Error al eliminar crypto." }
        }
    }

    private suspend fun recomputeHoldingForSymbol(
        symbol: String,
        name: String,
        coingeckoId: String,
        colorHex: String,
        pendingTx: DcaTransaction?,
        removedTxId: String?
    ) {
        val base = dcaTransactions.value
            .filter { it.symbol.equals(symbol, ignoreCase = true) && it.id != removedTxId && it.id != pendingTx?.id }
        val all = if (pendingTx != null) base + pendingTx else base
        val existingHolding = dcaHoldings.value.firstOrNull { it.symbol.equals(symbol, ignoreCase = true) }
        if (all.isEmpty()) {
            if (existingHolding != null) {
                dataSource.deleteDcaHolding(currentUserId, existingHolding.id)
            }
            return
        }
        val totalQty = all.sumOf { it.quantity }
        val totalCost = all.sumOf { it.quantity * it.priceUsd + it.feeUsd }
        val weightedAvg = if (totalQty > 0.0) totalCost / totalQty else 0.0
        val stillOnlySample = all.all { it.isSampleData }
        dataSource.saveDcaHolding(
            userId = currentUserId,
            existingId = existingHolding?.id,
            symbol = symbol,
            name = name,
            coingeckoId = coingeckoId,
            quantity = totalQty,
            avgBuyPriceUsd = weightedAvg,
            colorHex = colorHex,
            isSampleData = stillOnlySample
        )
    }

    fun saveBitgetCredentials(apiKey: String, secretKey: String, passphrase: String): Boolean {
        val ok = bitgetKeyStore.saveCredentials(apiKey, secretKey, passphrase)
        _message.value = if (ok) {
            "API de Bitget guardada cifrada en este dispositivo."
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
            dataSource.clearAllSampleDcaData(currentUserId, dcaHoldings.value, dcaTransactions.value, dcaGoals.value)
                .onSuccess { _message.value = "Datos de ejemplo DCA eliminados." }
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
        "XRP" -> "ripple" to "#64748B"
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
