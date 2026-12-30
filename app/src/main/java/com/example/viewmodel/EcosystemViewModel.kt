package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.crypto.BitgetApiKeyStore
import com.example.data.crypto.BitgetConfigState
import com.example.data.crypto.BitgetSpotClient
import com.example.data.crypto.CryptoMarketService
import com.example.data.crypto.DcaEquityHistoryStore
import com.example.data.crypto.SimpleFxApiKeyStore
import com.example.data.crypto.SimpleFxClient
import com.example.data.crypto.SimpleFxConfigState
import com.example.data.fit.FitPrefsStore
import com.example.data.fit.WaterQuickPrefs
import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import com.example.data.model.DcaEquityPoint
import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.data.model.DcaTransaction
import com.example.data.model.EquityTimeframe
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EcosystemViewModel(
    private val dataSource: EcosystemDataSource,
    private val marketService: CryptoMarketService,
    private val bitgetKeyStore: BitgetApiKeyStore,
    private val currentUserId: String,
    private val fitPrefsStore: FitPrefsStore? = null,
    private val equityHistoryStore: DcaEquityHistoryStore? = null,
    private val bitgetSpotClient: BitgetSpotClient = BitgetSpotClient(),
    private val simpleFxKeyStore: SimpleFxApiKeyStore? = null,
    private val simpleFxClient: SimpleFxClient = SimpleFxClient(),
    private val isCloudDemoDataDismissed: () -> Boolean = { false },
    private val onDemoDataDismissedChanged: (Boolean) -> Unit = {},
    private val onWaterPrefsChanged: () -> Unit = {}
) : ViewModel() {

    val routineLogs: StateFlow<List<FitRoutineLog>> = dataSource.observeRoutineLogs(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workouts: StateFlow<List<FitWorkout>> = dataSource.observeWorkouts(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _fastsLoaded = MutableStateFlow(false)
    val fastsLoaded: StateFlow<Boolean> = _fastsLoaded.asStateFlow()

    val fasts: StateFlow<List<FitFast>> = dataSource.observeFasts(currentUserId)
        .onEach { _fastsLoaded.value = true }
        .catch {
            _fastsLoaded.value = true
            _message.value = it.localizedMessage
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterLogs: StateFlow<List<FitWaterLog>> = dataSource.observeWaterLogs(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val pendingWaterEntries = mutableMapOf<String, FitWaterEntry>()
    private val pendingRemovedWaterIds = mutableSetOf<String>()

    val waterEntries: StateFlow<List<FitWaterEntry>> = dataSource.observeWaterEntries(currentUserId)
        .onEach { list ->
            val ids = list.mapTo(HashSet()) { it.id }
            pendingWaterEntries.keys.removeAll { it in ids }
            pendingRemovedWaterIds.removeAll { it !in ids }
        }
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

    private var hasLoadedDcaHoldings = false
    private var hasLoadedDcaTransactions = false
    private var pendingSampleSeedCheck = false

    val dcaHoldings: StateFlow<List<DcaHolding>> = dataSource.observeDcaHoldings(currentUserId)
        .onEach { list ->
            hasLoadedDcaHoldings = true
            if (pendingSampleSeedCheck && hasLoadedDcaTransactions) {
                pendingSampleSeedCheck = false
                if (list.isEmpty() && dcaTransactions.value.isEmpty()) {
                    ensureSampleDcaDataIfEmpty()
                }
            }
        }
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dcaTransactions: StateFlow<List<DcaTransaction>> = dataSource.observeDcaTransactions(currentUserId)
        .onEach { list ->
            hasLoadedDcaTransactions = true
            if (pendingSampleSeedCheck && hasLoadedDcaHoldings) {
                pendingSampleSeedCheck = false
                if (dcaHoldings.value.isEmpty() && list.isEmpty()) {
                    ensureSampleDcaDataIfEmpty()
                }
            }
        }
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dcaGoals: StateFlow<List<DcaGoal>> = dataSource.observeDcaGoals(currentUserId)
        .catch { _message.value = it.localizedMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bitgetConfig: StateFlow<BitgetConfigState> = bitgetKeyStore.configState

    val simpleFxConfig: StateFlow<SimpleFxConfigState> =
        simpleFxKeyStore?.configState ?: MutableStateFlow(SimpleFxConfigState()).asStateFlow()

    private val _isSyncingSimpleFx = MutableStateFlow(false)
    val isSyncingSimpleFx: StateFlow<Boolean> = _isSyncingSimpleFx.asStateFlow()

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

    private val _selectedEquityTimeframe = MutableStateFlow(EquityTimeframe.LIVE)
    val selectedEquityTimeframe: StateFlow<EquityTimeframe> = _selectedEquityTimeframe.asStateFlow()

    private val _equityCurve = MutableStateFlow<List<DcaEquityPoint>>(emptyList())
    val equityCurve: StateFlow<List<DcaEquityPoint>> = _equityCurve.asStateFlow()

    private val _isLoadingEquityCurve = MutableStateFlow(false)
    val isLoadingEquityCurve: StateFlow<Boolean> = _isLoadingEquityCurve.asStateFlow()

    private val _isEquityApproximate = MutableStateFlow(false)
    val isEquityApproximate: StateFlow<Boolean> = _isEquityApproximate.asStateFlow()

    private val _isSyncingBitget = MutableStateFlow(false)
    val isSyncingBitget: StateFlow<Boolean> = _isSyncingBitget.asStateFlow()

    private val liveEquityTicks = mutableListOf<DcaEquityPoint>().apply {
        equityHistoryStore?.loadTicks()?.let { addAll(it.takeLast(MAX_LIVE_EQUITY_TICKS)) }
    }
    private var lastEquitySeriesCache: List<DcaEquityPoint> = emptyList()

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
        val safeMl = ml.coerceIn(10L, 5000L)
        viewModelScope.launch {
            dataSource.addWaterEntry(currentUserId, dateKey, safeMl, now)
                .onSuccess { newId ->
                    recomputeWaterSummary(
                        dateKey = dateKey,
                        pendingEntry = FitWaterEntry(
                            id = newId,
                            userId = currentUserId,
                            dateKey = dateKey,
                            ml = safeMl,
                            timeMillis = now
                        ),
                        removedId = null
                    )
                }
                .onFailure { _message.value = "Error al registrar agua." }
        }
    }

    fun updateWaterEntry(entry: FitWaterEntry, newMl: Long, newTimeMillis: Long) {
        val safeMl = newMl.coerceIn(10L, 5000L)
        viewModelScope.launch {
            dataSource.updateWaterEntry(currentUserId, entry.id, safeMl, newTimeMillis)
                .onSuccess {
                    recomputeWaterSummary(
                        dateKey = entry.dateKey,
                        pendingEntry = entry.copy(ml = safeMl, timeMillis = newTimeMillis),
                        removedId = null
                    )
                }
                .onFailure { _message.value = "Error al editar toma de agua." }
        }
    }

    fun deleteWaterEntry(entry: FitWaterEntry) {
        viewModelScope.launch {
            dataSource.deleteWaterEntry(currentUserId, entry.id)
                .onSuccess {
                    recomputeWaterSummary(
                        dateKey = entry.dateKey,
                        pendingEntry = null,
                        removedId = entry.id
                    )
                }
                .onFailure { _message.value = "Error al eliminar toma de agua." }
        }
    }

    private suspend fun recomputeWaterSummary(
        dateKey: String,
        pendingEntry: FitWaterEntry?,
        removedId: String?
    ) {
        if (pendingEntry != null) {
            pendingWaterEntries[pendingEntry.id] = pendingEntry
            pendingRemovedWaterIds.remove(pendingEntry.id)
        }
        if (removedId != null) {
            pendingRemovedWaterIds.add(removedId)
            pendingWaterEntries.remove(removedId)
        }
        val mergedById = LinkedHashMap<String, FitWaterEntry>()
        waterEntries.value
            .filter { it.dateKey == dateKey && it.id !in pendingRemovedWaterIds }
            .forEach { mergedById[it.id] = it }
        pendingWaterEntries.values
            .filter { it.dateKey == dateKey && it.id !in pendingRemovedWaterIds }
            .forEach { mergedById[it.id] = it }
        val total = mergedById.values.sumOf { it.ml }.coerceAtLeast(0L)
        val existingGoal = waterLogs.value.firstOrNull { it.dateKey == dateKey }?.goalMl
            ?: waterPrefs.value.defaultGoalMl
        dataSource.setWaterLog(currentUserId, dateKey, total, existingGoal)
    }

    fun setTodayWaterGoal(goalMl: Long, dateKey: String = todayDateKey()) {
        val clamped = goalMl.coerceIn(500L, 10000L)
        fitPrefsStore?.updateDefaultGoal(clamped)
        onWaterPrefsChanged()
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
        onWaterPrefsChanged()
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
        if (hasSeededSamplesThisSession || bitgetKeyStore.isDemoDataDismissed() || isCloudDemoDataDismissed()) return
        if (!hasLoadedDcaHoldings || !hasLoadedDcaTransactions) {
            pendingSampleSeedCheck = true
            return
        }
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
            loadEquityCurve(_selectedEquityTimeframe.value, silent = true)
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
                val now = System.currentTimeMillis()
                _lastPriceUpdateMillis.value = now
                recordLiveEquityTick(now)
                if (_selectedEquityTimeframe.value == EquityTimeframe.LIVE && _equityCurve.value.size < 2) {
                    loadEquityCurve(EquityTimeframe.LIVE, silent = true)
                }
            }.onFailure {
                if (!silent) _message.value = "Sin conexión para precios en vivo; usando últimos valores."
            }
            if (!silent) _isRefreshingPrices.value = false
        }
    }

    fun selectEquityTimeframe(timeframe: EquityTimeframe) {
        _selectedEquityTimeframe.value = timeframe
        loadEquityCurve(timeframe, silent = false)
    }

    fun recordLiveEquityTick(timestampMillis: Long = System.currentTimeMillis()) {
        val holdings = dcaHoldings.value
        if (holdings.isEmpty()) {
            liveEquityTicks.clear()
            if (_selectedEquityTimeframe.value == EquityTimeframe.LIVE) {
                _equityCurve.value = emptyList()
            }
            return
        }
        val quotes = _liveQuotes.value
        val totalEquity = holdings.sumOf { h ->
            h.quantity * (quotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd)
        }
        val totalCost = holdings.sumOf { h -> h.quantity * h.avgBuyPriceUsd }
        if (totalEquity <= 0.0) return

        val last = liveEquityTicks.lastOrNull()
        val isDuplicate = last != null &&
            (timestampMillis - last.timestampMillis < 1_500L) &&
            kotlin.math.abs(last.equityUsd - totalEquity) < 0.005
        if (!isDuplicate) {
            liveEquityTicks.add(DcaEquityPoint(timestampMillis, totalEquity, totalCost))
            if (liveEquityTicks.size > MAX_LIVE_EQUITY_TICKS) {
                liveEquityTicks.removeAt(0)
            }
            equityHistoryStore?.saveTicks(liveEquityTicks)
        }

        if (_selectedEquityTimeframe.value == EquityTimeframe.LIVE) {
            val base = lastEquitySeriesCache.filter { it.timestampMillis < (liveEquityTicks.firstOrNull()?.timestampMillis ?: timestampMillis) }
            val merged = (base + liveEquityTicks).takeLast(MAX_EQUITY_RENDER_POINTS)
            if (merged.size >= 2) {
                _equityCurve.value = merged
            }
        } else if (_equityCurve.value.isNotEmpty()) {
            // Keep final point of historical curve pinned to real-time live equity
            val updated = _equityCurve.value.dropLast(1) + DcaEquityPoint(timestampMillis, totalEquity, totalCost)
            _equityCurve.value = updated
        }
    }

    fun loadEquityCurve(timeframe: EquityTimeframe = _selectedEquityTimeframe.value, silent: Boolean = false) {
        val holdings = dcaHoldings.value
        if (holdings.isEmpty()) {
            _equityCurve.value = emptyList()
            return
        }
        val txs = dcaTransactions.value.sortedBy { it.timestampMillis }
        val quotes = _liveQuotes.value
        val now = System.currentTimeMillis()
        val liveEquity = holdings.sumOf { h -> h.quantity * (quotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd) }
        val liveCost = holdings.sumOf { h -> h.quantity * h.avgBuyPriceUsd }

        viewModelScope.launch {
            if (!silent) _isLoadingEquityCurve.value = true
            val metaBySymbol: Map<String, CryptoMarketService.ChartSeriesResult> = coroutineScope {
                holdings.distinctBy { it.symbol.uppercase() }.map { h ->
                    async {
                        val fallback = quotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd.coerceAtLeast(0.01)
                        val result = marketService.fetchChartSeriesWithMeta(
                            coingeckoId = h.coingeckoId,
                            symbol = h.symbol,
                            timeframe = timeframe.cryptoTimeframe,
                            currentPriceFallback = fallback
                        )
                        h.symbol.uppercase() to result
                    }
                }.awaitAll().toMap()
            }
            val seriesBySymbol = metaBySymbol.mapValues { it.value.points }
            _isEquityApproximate.value = metaBySymbol.values.any { it.isApproximate }

            val referenceSeries = seriesBySymbol.values.maxByOrNull { it.size }.orEmpty()
            val computed: List<DcaEquityPoint> = if (referenceSeries.size < 2) {
                listOf(
                    DcaEquityPoint(now - 60_000L, liveEquity, liveCost),
                    DcaEquityPoint(now, liveEquity, liveCost)
                )
            } else {
                val useHistoricalTxQuantities = timeframe == EquityTimeframe.M1 || timeframe == EquityTimeframe.ALL
                val basePoints = referenceSeries.mapIndexed { idx, refPt ->
                    val ts = if (idx == referenceSeries.lastIndex) now else refPt.timestampMillis
                    if (useHistoricalTxQuantities && txs.isNotEmpty()) {
                        val txUpTo = txs.filter { it.timestampMillis <= ts }
                        if (txUpTo.isEmpty()) {
                            DcaEquityPoint(ts, 0.0, 0.0)
                        } else {
                            val qtyBySym = txUpTo.groupBy { it.symbol.uppercase() }.mapValues { (_, list) -> list.sumOf { it.quantity } }
                            val cost = txUpTo.sumOf { it.quantity * it.priceUsd + it.feeUsd }
                            val eq = qtyBySym.entries.sumOf { (sym, qty) ->
                                val priceAtTs = interpolatePriceAt(seriesBySymbol[sym], ts)
                                    ?: quotes[sym]?.priceUsd
                                    ?: holdings.firstOrNull { it.symbol.equals(sym, true) }?.avgBuyPriceUsd
                                    ?: 0.0
                                qty * priceAtTs
                            }
                            DcaEquityPoint(ts, eq, cost)
                        }
                    } else {
                        val eq = holdings.sumOf { h ->
                            val sym = h.symbol.uppercase()
                            val priceAtTs = interpolatePriceAt(seriesBySymbol[sym], ts)
                                ?: quotes[sym]?.priceUsd
                                ?: h.avgBuyPriceUsd
                            h.quantity * priceAtTs
                        }
                        DcaEquityPoint(ts, eq, liveCost)
                    }
                }.filterIndexed { idx, pt ->
                    // Trim leading zero-equity points in TODO mode so the curve starts from first buy
                    idx == referenceSeries.lastIndex || timeframe != EquityTimeframe.ALL || pt.equityUsd > 0.0 || pt.costBasisUsd > 0.0
                }

                // Ensure curve ends at exact real-time portfolio balance & cost
                val trimmed = if (basePoints.isEmpty()) listOf(DcaEquityPoint(now, liveEquity, liveCost)) else basePoints
                trimmed.dropLast(1) + DcaEquityPoint(now, liveEquity, liveCost)
            }

            if (timeframe == EquityTimeframe.LIVE) {
                lastEquitySeriesCache = computed.takeLast(32)
                if (liveEquityTicks.isEmpty() && liveEquity > 0.0) {
                    liveEquityTicks.add(DcaEquityPoint(now, liveEquity, liveCost))
                }
                val base = lastEquitySeriesCache.filter { it.timestampMillis < (liveEquityTicks.firstOrNull()?.timestampMillis ?: now) }
                _equityCurve.value = (base + liveEquityTicks).takeLast(MAX_EQUITY_RENDER_POINTS)
            } else {
                _equityCurve.value = computed
            }
            if (!silent) _isLoadingEquityCurve.value = false
        }
    }

    private fun interpolatePriceAt(series: List<CryptoChartPoint>?, tsMillis: Long): Double? {
        if (series.isNullOrEmpty()) return null
        if (tsMillis <= series.first().timestampMillis) return series.first().priceUsd
        if (tsMillis >= series.last().timestampMillis) return series.last().priceUsd
        val idx = series.indexOfFirst { it.timestampMillis >= tsMillis }
        if (idx <= 0) return series.first().priceUsd
        val prev = series[idx - 1]
        val curr = series[idx]
        val span = (curr.timestampMillis - prev.timestampMillis).toDouble()
        if (span <= 0.0) return curr.priceUsd
        val frac = (tsMillis - prev.timestampMillis).toDouble() / span
        return prev.priceUsd + (curr.priceUsd - prev.priceUsd) * frac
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
        val previousTx = if (!existingId.isNullOrBlank()) {
            dcaTransactions.value.firstOrNull { it.id == existingId }
        } else null
        val previousSym = previousTx?.symbol?.trim()?.uppercase()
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
                if (!previousSym.isNullOrBlank() && previousSym != cleanSym) {
                    val (oldCgId, oldHex) = resolveCoinMeta(previousSym)
                    recomputeHoldingForSymbol(
                        symbol = previousSym,
                        name = resolveCoinName(previousSym),
                        coingeckoId = oldCgId,
                        colorHex = oldHex,
                        pendingTx = null,
                        removedTxId = existingId
                    )
                }
                refreshCryptoPrices(silent = true)
                loadEquityCurve(_selectedEquityTimeframe.value, silent = true)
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
                    loadEquityCurve(_selectedEquityTimeframe.value, silent = true)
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
                .onSuccess {
                    loadEquityCurve(_selectedEquityTimeframe.value, silent = true)
                }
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

    fun syncBitgetSpotBalances() {
        val creds = bitgetKeyStore.readCredentials()
        if (creds == null) {
            _message.value = "Configura primero tu API de solo lectura de Bitget en Ajustes."
            return
        }
        if (_isSyncingBitget.value) return
        viewModelScope.launch {
            _isSyncingBitget.value = true
            bitgetSpotClient.fetchSpotBalances(creds)
                .onSuccess { balances ->
                    if (balances.isEmpty()) {
                        _message.value = "Bitget conectado, pero no se encontraron balances Spot > 0."
                    } else {
                        val existingMap = dcaHoldings.value.associateBy { it.symbol.uppercase() }
                        val liveQuotesResult = marketService.fetchLivePrices(
                            balances.map { b -> b.symbol to resolveCoinMeta(b.symbol).first }
                        ).getOrDefault(emptyMap())
                        balances.forEach { bal ->
                            val sym = bal.symbol.uppercase()
                            val existing = existingMap[sym]
                            val (cgId, hex) = resolveCoinMeta(sym)
                            val fallbackAvg = existing?.avgBuyPriceUsd?.takeIf { it > 0.0 }
                                ?: if (sym == "USD" || sym == "USDT" || sym == "USDC") 1.0 else liveQuotesResult[sym]?.priceUsd
                                ?: _liveQuotes.value[sym]?.priceUsd
                                ?: 0.0
                            dataSource.saveDcaHolding(
                                userId = currentUserId,
                                existingId = existing?.id,
                                symbol = sym,
                                name = existing?.name ?: resolveCoinName(sym),
                                coingeckoId = cgId,
                                quantity = bal.totalQuantity,
                                avgBuyPriceUsd = fallbackAvg,
                                colorHex = existing?.colorHex ?: hex,
                                isSampleData = false
                            )
                        }
                        refreshCryptoPrices(silent = true)
                        loadEquityCurve(_selectedEquityTimeframe.value, silent = true)
                        _message.value = "Bitget sincronizado · ${balances.size} activos Spot actualizados."
                    }
                }
                .onFailure { err ->
                    _message.value = err.localizedMessage ?: "No se pudo sincronizar con Bitget."
                }
            _isSyncingBitget.value = false
        }
    }

    fun clearBitgetCredentials() {
        bitgetKeyStore.clearCredentials()
        _message.value = "Credenciales de Bitget eliminadas del dispositivo."
    }

    fun saveSimpleFxCredentials(clientId: String, clientSecret: String): Boolean {
        val store = simpleFxKeyStore ?: return false
        val ok = store.saveCredentials(clientId, clientSecret)
        _message.value = if (ok) {
            "API de SimpleFX guardada cifrada en este dispositivo."
        } else {
            "Verifica que Client ID y Secret sean válidos y sin espacios."
        }
        return ok
    }

    fun clearSimpleFxCredentials() {
        simpleFxKeyStore?.clearCredentials()
        _message.value = "Credenciales de SimpleFX eliminadas del dispositivo."
    }

    fun syncSimpleFxAccounts() {
        val creds = simpleFxKeyStore?.readCredentials()
        if (creds == null) {
            _message.value = "Configura primero tu API de solo lectura de SimpleFX en Ajustes."
            return
        }
        if (_isSyncingSimpleFx.value) return
        viewModelScope.launch {
            _isSyncingSimpleFx.value = true
            simpleFxClient.fetchAccounts(creds)
                .onSuccess { accounts ->
                    val chosen = accounts.filter { it.isReal }.ifEmpty { accounts }
                    if (chosen.isEmpty()) {
                        _message.value = "SimpleFX conectado, pero no se encontraron cuentas con balance > 0."
                    } else {
                        val grouped = chosen.groupBy { it.currency.uppercase() }
                            .mapValues { (_, list) -> list.sumOf { it.effectiveAmount } }
                            .filterValues { it > 1e-8 }
                        val existingMap = dcaHoldings.value.associateBy { it.symbol.uppercase() }
                        val pricePairs = grouped.keys.map { sym -> sym to resolveCoinMeta(sym).first }
                        val liveQuotesResult = marketService.fetchLivePrices(pricePairs).getOrDefault(emptyMap())
                        grouped.forEach { (sym, totalAmount) ->
                            val existing = existingMap[sym]
                            val (cgId, hex) = resolveCoinMeta(sym)
                            val fallbackAvg = existing?.avgBuyPriceUsd?.takeIf { it > 0.0 }
                                ?: if (sym == "USD" || sym == "USDT" || sym == "USDC") 1.0 else liveQuotesResult[sym]?.priceUsd
                                ?: _liveQuotes.value[sym]?.priceUsd
                                ?: 0.0
                            dataSource.saveDcaHolding(
                                userId = currentUserId,
                                existingId = existing?.id,
                                symbol = sym,
                                name = existing?.name ?: resolveCoinName(sym),
                                coingeckoId = cgId,
                                quantity = totalAmount,
                                avgBuyPriceUsd = fallbackAvg,
                                colorHex = existing?.colorHex ?: hex,
                                isSampleData = false
                            )
                        }
                        refreshCryptoPrices(silent = true)
                        loadEquityCurve(_selectedEquityTimeframe.value, silent = true)
                        val modeLabel = if (chosen.any { it.isReal }) "Real" else "Demo"
                        _message.value = "SimpleFX ($modeLabel) sincronizado · ${grouped.size} balance(s) actualizados."
                    }
                }
                .onFailure { err ->
                    _message.value = err.localizedMessage ?: "No se pudo sincronizar con SimpleFX."
                }
            _isSyncingSimpleFx.value = false
        }
    }

    fun clearSampleDcaData() {
        bitgetKeyStore.setDemoDataDismissed(true)
        onDemoDataDismissedChanged(true)
        viewModelScope.launch {
            dataSource.clearAllSampleDcaData(currentUserId, dcaHoldings.value, dcaTransactions.value, dcaGoals.value)
                .onSuccess {
                    liveEquityTicks.clear()
                    equityHistoryStore?.clear()
                    lastEquitySeriesCache = emptyList()
                    _equityCurve.value = emptyList()
                    _isEquityApproximate.value = false
                    _message.value = "Datos de ejemplo DCA eliminados."
                }
                .onFailure { _message.value = "No se pudieron borrar algunos ejemplos." }
        }
    }

    fun restoreSampleDcaData() {
        bitgetKeyStore.setDemoDataDismissed(false)
        onDemoDataDismissedChanged(false)
        hasSeededSamplesThisSession = false
        liveEquityTicks.clear()
        equityHistoryStore?.clear()
        lastEquitySeriesCache = emptyList()
        _isEquityApproximate.value = false
        ensureSampleDcaDataIfEmpty()
    }

    private fun resolveCoinMeta(symbol: String): Pair<String, String> = when (symbol.trim().uppercase()) {
        "BTC" -> "bitcoin" to "#F7931A"
        "ETH" -> "ethereum" to "#627EEA"
        "SOL" -> "solana" to "#14F195"
        "USDC" -> "usd-coin" to "#2775CA"
        "USDT" -> "tether" to "#26A17B"
        "USD" -> "usd-coin" to "#22C55E"
        "BNB" -> "binancecoin" to "#F3BA2F"
        "XRP" -> "ripple" to "#64748B"
        "ADA" -> "cardano" to "#0033AD"
        "LINK" -> "chainlink" to "#375BD2"
        "AVAX" -> "avalanche-2" to "#E84142"
        "DOGE" -> "dogecoin" to "#C2A633"
        "SUI" -> "sui" to "#4DA2FF"
        "TON" -> "the-open-network" to "#0098EA"
        "DOT" -> "polkadot" to "#E6007A"
        "UNI" -> "uniswap" to "#FF007A"
        "AAVE" -> "aave" to "#B6509E"
        "ARB" -> "arbitrum" to "#28A0F0"
        "OP" -> "optimism" to "#FF0420"
        "NEAR" -> "near" to "#00EC97"
        "LTC" -> "litecoin" to "#345D9D"
        "BCH" -> "bitcoin-cash" to "#0AC18E"
        "POL", "MATIC" -> "polygon-ecosystem-token" to "#8247E5"
        else -> symbol.trim().lowercase() to "#8B5CF6"
    }

    private fun resolveCoinName(symbol: String): String = when (symbol.trim().uppercase()) {
        "BTC" -> "Bitcoin"
        "ETH" -> "Ethereum"
        "SOL" -> "Solana"
        "USDC" -> "USD Coin"
        "USDT" -> "Tether"
        "USD" -> "US Dollar"
        "BNB" -> "BNB"
        "XRP" -> "XRP"
        "ADA" -> "Cardano"
        "LINK" -> "Chainlink"
        "AVAX" -> "Avalanche"
        "DOGE" -> "Dogecoin"
        "SUI" -> "Sui"
        "TON" -> "Toncoin"
        "DOT" -> "Polkadot"
        "UNI" -> "Uniswap"
        "AAVE" -> "Aave"
        "ARB" -> "Arbitrum"
        "OP" -> "Optimism"
        "NEAR" -> "NEAR"
        "LTC" -> "Litecoin"
        "BCH" -> "Bitcoin Cash"
        "POL", "MATIC" -> "Polygon"
        else -> symbol.trim().uppercase()
    }

    companion object {
        private const val MAX_LIVE_EQUITY_TICKS = 90
        private const val MAX_EQUITY_RENDER_POINTS = 64
    }
}
