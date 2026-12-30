package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.data.model.DcaTransaction
import com.example.data.model.EcosystemCloudSettings
import com.example.data.model.FitFast
import com.example.data.model.FitRoutineLog
import com.example.data.model.FitSmokeConfig
import com.example.data.model.FitSmokeDay
import com.example.data.model.FitWaterEntry
import com.example.data.model.FitWaterLog
import com.example.data.model.FitWorkout
import com.example.data.model.HabitItem
import com.example.data.model.HabitLog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore implementation for Fit, Hábitos, and DCA mini-apps.
 * Strictly isolated under users/{userId}/... with Google Auth owner enforcement.
 */
class EcosystemRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : EcosystemDataSource {

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Inicia sesión con Google para sincronizar.")
        check(uid == expectedUserId) { "La sesión cambió; operación cancelada." }
        return uid
    }

    private fun <T : Any> observeCollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // ==================== FIT: FIXED ROUTINES ====================

    override fun observeRoutineLogs(userId: String): Flow<List<FitRoutineLog>> =
        observeCollection(userId, "fit_routine_logs", FitRoutineLog::class.java)

    override suspend fun setRoutineSessionDone(
        userId: String,
        dateKey: String,
        routineId: String,
        morningDone: Boolean,
        afternoonDone: Boolean
    ): Result<Unit> {
        val safeKey = dateKey.trim().take(10)
        val docPath = "users/$userId/fit_routine_logs/$safeKey"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("fit_routine_logs").document(safeKey)
            val snap = docRef.get().await()
            val cleanRoutine = routineId.trim().take(24).ifEmpty { "routine_a" }
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "routineId" to cleanRoutine,
                        "morningDone" to morningDone,
                        "afternoonDone" to afternoonDone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to safeKey,
                        "routineId" to cleanRoutine,
                        "morningDone" to morningDone,
                        "afternoonDone" to afternoonDone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ==================== FIT: LEGACY WORKOUTS ====================

    override fun observeWorkouts(userId: String): Flow<List<FitWorkout>> =
        observeCollection(userId, "fit_workouts", FitWorkout::class.java)

    override suspend fun addWorkout(
        userId: String,
        name: String,
        muscleGroup: String,
        durationMinutes: Long,
        calories: Long,
        dateKey: String
    ): Result<String> {
        var docPath = "users/$userId/fit_workouts"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("fit_workouts").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(80).ifEmpty { "Entrenamiento" },
                    "muscleGroup" to muscleGroup.trim().take(40).ifEmpty { "Full Body" },
                    "durationMinutes" to durationMinutes.coerceIn(1L, 600L),
                    "calories" to calories.coerceIn(0L, 5000L),
                    "dateKey" to dateKey.trim().take(10),
                    "completed" to false,
                    "notes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleWorkoutCompleted(
        userId: String,
        workoutId: String,
        completed: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/fit_workouts/$workoutId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("fit_workouts").document(workoutId)
                .update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteWorkout(userId: String, workoutId: String): Result<Unit> {
        val docPath = "users/$userId/fit_workouts/$workoutId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("fit_workouts").document(workoutId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ==================== FIT: FASTING ====================

    override fun observeFasts(userId: String): Flow<List<FitFast>> =
        observeCollection(userId, "fit_fasts", FitFast::class.java)

    override suspend fun startFast(
        userId: String,
        targetHours: Long,
        startMillis: Long,
        dateKey: String
    ): Result<String> {
        var docPath = "users/$userId/fit_fasts"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("fit_fasts").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "startMillis" to startMillis.coerceAtLeast(0L),
                    "endMillis" to 0L,
                    "targetHours" to targetHours.coerceIn(1L, 72L),
                    "active" to true,
                    "dateKey" to dateKey.trim().take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateFast(
        userId: String,
        fastId: String,
        startMillis: Long,
        endMillis: Long,
        targetHours: Long,
        active: Boolean,
        dateKey: String
    ): Result<Unit> {
        val docPath = "users/$userId/fit_fasts/$fastId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("fit_fasts").document(fastId)
                .update(
                    mapOf(
                        "startMillis" to startMillis.coerceAtLeast(0L),
                        "endMillis" to endMillis.coerceAtLeast(0L),
                        "targetHours" to targetHours.coerceIn(1L, 72L),
                        "active" to active,
                        "dateKey" to dateKey.trim().take(10),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun finishFast(userId: String, fastId: String, endMillis: Long): Result<Unit> {
        val docPath = "users/$userId/fit_fasts/$fastId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("fit_fasts").document(fastId)
                .update(
                    mapOf(
                        "endMillis" to endMillis.coerceAtLeast(0L),
                        "active" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteFast(userId: String, fastId: String): Result<Unit> {
        val docPath = "users/$userId/fit_fasts/$fastId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("fit_fasts").document(fastId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ==================== FIT: HYDRATION ====================

    override fun observeWaterLogs(userId: String): Flow<List<FitWaterLog>> =
        observeCollection(userId, "fit_water", FitWaterLog::class.java)

    override fun observeWaterEntries(userId: String): Flow<List<FitWaterEntry>> =
        observeCollection(userId, "fit_water_entries", FitWaterEntry::class.java)

    override suspend fun setWaterLog(
        userId: String,
        dateKey: String,
        mlConsumed: Long,
        goalMl: Long
    ): Result<Unit> {
        val safeKey = dateKey.trim().take(10)
        val docPath = "users/$userId/fit_water/$safeKey"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("fit_water").document(safeKey)
            val snap = docRef.get().await()
            val clampedMl = mlConsumed.coerceIn(0L, 15000L)
            val clampedGoal = goalMl.coerceIn(500L, 10000L)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "mlConsumed" to clampedMl,
                        "goalMl" to clampedGoal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to safeKey,
                        "mlConsumed" to clampedMl,
                        "goalMl" to clampedGoal,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addWaterEntry(
        userId: String,
        dateKey: String,
        ml: Long,
        timeMillis: Long
    ): Result<String> {
        var docPath = "users/$userId/fit_water_entries"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("fit_water_entries").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey.trim().take(10),
                    "ml" to ml.coerceIn(10L, 5000L),
                    "timeMillis" to timeMillis.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateWaterEntry(
        userId: String,
        entryId: String,
        ml: Long,
        timeMillis: Long
    ): Result<Unit> {
        val docPath = "users/$userId/fit_water_entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("fit_water_entries").document(entryId)
                .update(
                    mapOf(
                        "ml" to ml.coerceIn(10L, 5000L),
                        "timeMillis" to timeMillis.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteWaterEntry(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/fit_water_entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("fit_water_entries").document(entryId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ==================== FIT: SMOKE-FREE ====================

    override fun observeSmokeConfig(userId: String): Flow<FitSmokeConfig?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/fit_smoke_config/profile"
        emitAll(
            db.collection("users").document(uid).collection("fit_smoke_config").document("profile")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(FitSmokeConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeSmokeDays(userId: String): Flow<List<FitSmokeDay>> =
        observeCollection(userId, "fit_smoke_days", FitSmokeDay::class.java)

    override suspend fun saveSmokeConfig(
        userId: String,
        quitMillis: Long,
        cigsPerDay: Long,
        packPrice: Double,
        cigsPerPack: Long
    ): Result<Unit> {
        val docPath = "users/$userId/fit_smoke_config/profile"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("fit_smoke_config").document("profile")
            val snap = docRef.get().await()
            val clampedCigs = cigsPerDay.coerceIn(1L, 120L)
            val clampedPrice = packPrice.coerceIn(0.0, 500.0)
            val clampedPack = cigsPerPack.coerceIn(1L, 100L)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "quitMillis" to quitMillis.coerceAtLeast(0L),
                        "cigsPerDay" to clampedCigs,
                        "packPrice" to clampedPrice,
                        "cigsPerPack" to clampedPack,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "quitMillis" to quitMillis.coerceAtLeast(0L),
                        "cigsPerDay" to clampedCigs,
                        "packPrice" to clampedPrice,
                        "cigsPerPack" to clampedPack,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun setSmokeDayStatus(userId: String, dateKey: String, status: String): Result<Unit> {
        val safeKey = dateKey.trim().take(10)
        val cleanStatus = if (status.equals("SMOKED", ignoreCase = true)) "SMOKED" else "CLEAN"
        val docPath = "users/$userId/fit_smoke_days/$safeKey"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("fit_smoke_days").document(safeKey)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "status" to cleanStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to safeKey,
                        "status" to cleanStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ==================== HÁBITOS ====================

    override fun observeHabits(userId: String): Flow<List<HabitItem>> =
        observeCollection(userId, "habits", HabitItem::class.java)

    override fun observeHabitLogs(userId: String): Flow<List<HabitLog>> =
        observeCollection(userId, "habit_logs", HabitLog::class.java)

    override suspend fun addHabit(
        userId: String,
        name: String,
        colorIndex: Int,
        iconKey: String,
        targetPerWeek: Int,
        timeOfDay: String
    ): Result<String> {
        var docPath = "users/$userId/habits"
        val cleanTime = timeOfDay.uppercase().takeIf { it in setOf("ANY", "MORNING", "AFTERNOON", "NIGHT") } ?: "ANY"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("habits").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(60).ifEmpty { "Hábito" },
                    "colorIndex" to colorIndex.coerceIn(0, 7).toLong(),
                    "iconKey" to iconKey.trim().take(24).ifEmpty { "check" },
                    "targetPerWeek" to targetPerWeek.coerceIn(1, 7).toLong(),
                    "timeOfDay" to cleanTime,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateHabit(
        userId: String,
        habitId: String,
        name: String,
        colorIndex: Int,
        targetPerWeek: Int,
        timeOfDay: String,
        archived: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/habits/$habitId"
        val cleanTime = timeOfDay.uppercase().takeIf { it in setOf("ANY", "MORNING", "AFTERNOON", "NIGHT") } ?: "ANY"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("habits").document(habitId)
                .update(
                    mapOf(
                        "name" to name.trim().take(60).ifEmpty { "Hábito" },
                        "colorIndex" to colorIndex.coerceIn(0, 7).toLong(),
                        "targetPerWeek" to targetPerWeek.coerceIn(1, 7).toLong(),
                        "timeOfDay" to cleanTime,
                        "archived" to archived,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        val docPath = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            val userRef = db.collection("users").document(uid)
            val logsSnap = userRef.collection("habit_logs")
                .whereEqualTo("habitId", habitId)
                .get()
                .await()
            val batch = db.batch()
            logsSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(userRef.collection("habits").document(habitId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleHabitLog(
        userId: String,
        habitId: String,
        dateKey: String,
        completed: Boolean
    ): Result<Unit> {
        val safeId = "${habitId}_${dateKey}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val docPath = "users/$userId/habit_logs/$safeId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("habit_logs").document(safeId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "habitId" to habitId,
                        "dateKey" to dateKey.trim().take(10),
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ==================== DCA ====================

    override fun observeDcaHoldings(userId: String): Flow<List<DcaHolding>> =
        observeCollection(userId, "dca_holdings", DcaHolding::class.java)

    override fun observeDcaTransactions(userId: String): Flow<List<DcaTransaction>> =
        observeCollection(userId, "dca_transactions", DcaTransaction::class.java)

    override fun observeDcaGoals(userId: String): Flow<List<DcaGoal>> =
        observeCollection(userId, "dca_goals", DcaGoal::class.java)

    override suspend fun saveDcaHolding(
        userId: String,
        existingId: String?,
        symbol: String,
        name: String,
        coingeckoId: String,
        quantity: Double,
        avgBuyPriceUsd: Double,
        colorHex: String,
        isSampleData: Boolean
    ): Result<String> {
        val colPath = "users/$userId/dca_holdings"
        return try {
            val uid = requireUserId(userId)
            val col = db.collection("users").document(uid).collection("dca_holdings")
            val docRef = if (!existingId.isNullOrBlank()) col.document(existingId) else col.document()
            val cleanSym = symbol.trim().uppercase().take(12).ifEmpty { "BTC" }
            val cleanName = name.trim().take(40).ifEmpty { cleanSym }
            val cleanCg = coingeckoId.trim().lowercase().take(48).ifEmpty { "bitcoin" }
            val cleanHex = colorHex.trim().take(9).ifEmpty { "#F7931A" }
            val safeQty = quantity.coerceIn(0.0, 1_000_000_000.0)
            val safeAvg = avgBuyPriceUsd.coerceIn(0.0, 10_000_000.0)

            val snap = if (!existingId.isNullOrBlank()) docRef.get().await() else null
            if (snap != null && snap.exists()) {
                docRef.update(
                    mapOf(
                        "symbol" to cleanSym,
                        "name" to cleanName,
                        "coingeckoId" to cleanCg,
                        "quantity" to safeQty,
                        "avgBuyPriceUsd" to safeAvg,
                        "colorHex" to cleanHex,
                        "isSampleData" to isSampleData,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "symbol" to cleanSym,
                        "name" to cleanName,
                        "coingeckoId" to cleanCg,
                        "quantity" to safeQty,
                        "avgBuyPriceUsd" to safeAvg,
                        "colorHex" to cleanHex,
                        "isSampleData" to isSampleData,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteDcaHolding(userId: String, holdingId: String): Result<Unit> {
        val docPath = "users/$userId/dca_holdings/$holdingId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("dca_holdings").document(holdingId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveDcaTransaction(
        userId: String,
        existingId: String?,
        symbol: String,
        name: String,
        coingeckoId: String,
        exchange: String,
        quantity: Double,
        priceUsd: Double,
        feeUsd: Double,
        timestampMillis: Long,
        isSampleData: Boolean
    ): Result<String> {
        val colPath = "users/$userId/dca_transactions"
        return try {
            val uid = requireUserId(userId)
            val col = db.collection("users").document(uid).collection("dca_transactions")
            val docRef = if (!existingId.isNullOrBlank()) col.document(existingId) else col.document()
            val cleanSym = symbol.trim().uppercase().take(12).ifEmpty { "BTC" }
            val cleanName = name.trim().take(40).ifEmpty { cleanSym }
            val cleanCg = coingeckoId.trim().lowercase().take(48).ifEmpty { "bitcoin" }
            val cleanEx = exchange.trim().take(32).ifEmpty { "Otro" }
            val safeQty = quantity.coerceIn(0.0, 1_000_000_000.0)
            val safePrice = priceUsd.coerceIn(0.0, 10_000_000.0)
            val safeFee = feeUsd.coerceIn(0.0, 1_000_000.0)

            val snap = if (!existingId.isNullOrBlank()) docRef.get().await() else null
            if (snap != null && snap.exists()) {
                docRef.update(
                    mapOf(
                        "symbol" to cleanSym,
                        "name" to cleanName,
                        "coingeckoId" to cleanCg,
                        "exchange" to cleanEx,
                        "quantity" to safeQty,
                        "priceUsd" to safePrice,
                        "feeUsd" to safeFee,
                        "timestampMillis" to timestampMillis.coerceAtLeast(0L),
                        "isSampleData" to isSampleData,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "symbol" to cleanSym,
                        "name" to cleanName,
                        "coingeckoId" to cleanCg,
                        "exchange" to cleanEx,
                        "quantity" to safeQty,
                        "priceUsd" to safePrice,
                        "feeUsd" to safeFee,
                        "timestampMillis" to timestampMillis.coerceAtLeast(0L),
                        "isSampleData" to isSampleData,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteDcaTransaction(userId: String, txId: String): Result<Unit> {
        val docPath = "users/$userId/dca_transactions/$txId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("dca_transactions").document(txId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveDcaGoal(
        userId: String,
        existingId: String?,
        title: String,
        period: String,
        targetUsd: Double,
        currentUsd: Double,
        achieved: Boolean,
        isSampleData: Boolean
    ): Result<String> {
        val colPath = "users/$userId/dca_goals"
        return try {
            val uid = requireUserId(userId)
            val col = db.collection("users").document(uid).collection("dca_goals")
            val docRef = if (!existingId.isNullOrBlank()) col.document(existingId) else col.document()
            val cleanPeriod = if (period.equals("MONTHLY", ignoreCase = true)) "MONTHLY" else "WEEKLY"
            val snap = if (!existingId.isNullOrBlank()) docRef.get().await() else null
            if (snap != null && snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to title.trim().take(60).ifEmpty { "Meta DCA" },
                        "period" to cleanPeriod,
                        "targetUsd" to targetUsd.coerceIn(1.0, 10_000_000.0),
                        "currentUsd" to currentUsd.coerceIn(0.0, 10_000_000.0),
                        "achieved" to achieved,
                        "isSampleData" to isSampleData,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().take(60).ifEmpty { "Meta DCA" },
                        "period" to cleanPeriod,
                        "targetUsd" to targetUsd.coerceIn(1.0, 10_000_000.0),
                        "currentUsd" to currentUsd.coerceIn(0.0, 10_000_000.0),
                        "achieved" to achieved,
                        "isSampleData" to isSampleData,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteDcaGoal(userId: String, goalId: String): Result<Unit> {
        val docPath = "users/$userId/dca_goals/$goalId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("dca_goals").document(goalId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun clearAllSampleDcaData(
        userId: String,
        holdings: List<DcaHolding>,
        transactions: List<DcaTransaction>,
        goals: List<DcaGoal>
    ): Result<Unit> {
        val base = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            holdings.filter { it.isSampleData && it.id.isNotBlank() }.forEach { h ->
                batch.delete(db.collection("users").document(uid).collection("dca_holdings").document(h.id))
            }
            transactions.filter { it.isSampleData && it.id.isNotBlank() }.forEach { tx ->
                batch.delete(db.collection("users").document(uid).collection("dca_transactions").document(tx.id))
            }
            goals.filter { it.isSampleData && it.id.isNotBlank() }.forEach { g ->
                batch.delete(db.collection("users").document(uid).collection("dca_goals").document(g.id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, base)
            Result.failure(e)
        }
    }

    // ==================== CROSS-DEVICE SETTINGS SYNC ====================

    override fun observeEcosystemSettings(userId: String): Flow<EcosystemCloudSettings?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/user_settings/ecosystem"
        emitAll(
            db.collection("users").document(uid).collection("user_settings").document("ecosystem")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(EcosystemCloudSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun saveEcosystemSettings(
        userId: String,
        settings: EcosystemCloudSettings
    ): Result<Unit> {
        val docPath = "users/$userId/user_settings/ecosystem"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("user_settings").document("ecosystem")
            val snap = docRef.get().await()
            val safePresets = settings.waterQuickPresetsMl
                .map { it.coerceIn(50L, 3000L) }
                .take(4)
                .ifEmpty { listOf(250L, 500L, 750L) }
            val safeCurrency = settings.dcaCurrency.uppercase()
                .takeIf { it in setOf("USD", "EUR", "MXN") } ?: "USD"
            val safeAppearance = settings.appearanceMode.lowercase()
                .takeIf { it in setOf("auto", "light", "dark") } ?: "auto"

            val sharedFields = mapOf(
                "defaultWaterGoalMl" to settings.defaultWaterGoalMl.coerceIn(500L, 10000L),
                "waterQuickPresetsMl" to safePresets,
                "waterReminderEnabled" to settings.waterReminderEnabled,
                "waterReminderIntervalHours" to settings.waterReminderIntervalHours.coerceIn(1L, 6L),
                "waterReminderStartHour" to settings.waterReminderStartHour.coerceIn(0L, 23L),
                "waterReminderEndHour" to settings.waterReminderEndHour.coerceIn(0L, 23L),
                "routineReminderEnabled" to settings.routineReminderEnabled,
                "routineMorningHour" to settings.routineMorningHour.coerceIn(0L, 23L),
                "routineMorningMinute" to settings.routineMorningMinute.coerceIn(0L, 59L),
                "routineAfternoonHour" to settings.routineAfternoonHour.coerceIn(0L, 23L),
                "routineAfternoonMinute" to settings.routineAfternoonMinute.coerceIn(0L, 59L),
                "habitSchedulesJson" to settings.habitSchedulesJson.take(30_000).ifBlank { "{}" },
                "habitNotesJson" to settings.habitNotesJson.take(120_000).ifBlank { "{}" },
                "dcaCurrency" to safeCurrency,
                "dcaPriceAlertsJson" to settings.dcaPriceAlertsJson.take(30_000).ifBlank { "[]" },
                "dcaDemoDataDismissed" to settings.dcaDemoDataDismissed,
                "appearanceMode" to safeAppearance,
                "smartRemindersAutoSchedule" to settings.smartRemindersAutoSchedule,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(sharedFields).await()
            } else {
                docRef.set(
                    sharedFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
