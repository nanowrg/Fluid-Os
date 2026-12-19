package com.example.ai

import android.util.Log
import com.example.data.model.AiClassificationResult
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.data.model.SuggestedProject
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiIdeaClassifier"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiIdeaClassifier {

    private val classificationSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Título claro, breve y accionable en español (máx 90 caracteres)."),
            "aiSummary" to Schema.string(description = "Siguiente paso concreto o nota de contexto útil en español (máx 180 caracteres)."),
            "matchedProjectId" to Schema.string(description = "El ID exacto del proyecto que mejor encaja con la idea según su descripción, o cadena vacía si ninguno aplica."),
            "matchedProjectName" to Schema.string(description = "Nombre del proyecto seleccionado, o 'General' si no hay proyectos creados."),
            "priorityLevel" to Schema.enumeration(
                values = listOf("URGENT", "HIGH", "MEDIUM", "LOW"),
                description = "Nivel de prioridad de la idea."
            ),
            "priorityScore" to Schema.integer(description = "Puntuación numérica de prioridad de 1 a 100 (mayor = más prioritario)."),
            "estimatedMinutes" to Schema.integer(description = "Tiempo estimado realista en minutos entre 5 y 240."),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "Entre 1 y 3 etiquetas cortas relevantes en minúsculas."
            ),
            "reminderText" to Schema.string(description = "Recordatorio contextual inteligente breve adaptado al momento del día y urgencia."),
            "suggestedDelayMinutes" to Schema.integer(description = "Minutos recomendados desde ahora para enviar el recordatorio (ej: 30, 120, 480, 1440).")
        )
    )

    private fun classificationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = classificationSchema
        maxOutputTokens = 4096
        thinkingConfig = com.google.firebase.ai.type.thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = com.google.firebase.ai.type.thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "Eres el motor inteligente de clasificación y prioridad de Fluid OS. " +
                "Analizas ideas y tareas en bruto del usuario, las asignas al proyecto correcto " +
                "comparando el contenido de la idea con el nombre y la descripción de cada proyecto, " +
                "calculas su prioridad del 1 al 100 (URGENT 88-100, HIGH 68-87, MEDIUM 40-67, LOW 1-39) " +
                "y sugieres un recordatorio contextual práctico en español."
        )
    }

    private val primaryClassifierModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = classificationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackClassifierModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = classificationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primaryInsightModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "Eres el estratega de enfoque personal de Fluid OS. Responde siempre en español claro, " +
                        "directo, minimalista y accionable en 3 viñetas breves."
                )
            }
        )
    }

    private val fallbackInsightModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "Eres el estratega de enfoque personal de Fluid OS. Responde siempre en español claro, " +
                        "directo, minimalista y accionable en 3 viñetas breves."
                )
            }
        )
    }

    private val subtasksSchema = Schema.obj(
        properties = mapOf(
            "steps" to Schema.array(
                items = Schema.string(),
                description = "Entre 3 y 6 pasos concretos, cortos y accionables en español (máx 100 caracteres cada uno)."
            )
        )
    )

    private fun subtasksConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = subtasksSchema
        maxOutputTokens = 2048
        thinkingConfig = com.google.firebase.ai.type.thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySubtasksModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = subtasksConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text("Eres el planificador táctico de Fluid OS. Descompones ideas en pasos breves y ejecutables en español.")
            }
        )
    }

    private val fallbackSubtasksModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = subtasksConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text("Eres el planificador táctico de Fluid OS. Descompones ideas en pasos breves y ejecutables en español.")
            }
        )
    }

    private val suggestProjectSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Nombre corto y claro del proyecto sugerido (máx 40 caracteres)."),
            "description" to Schema.string(description = "Descripción clara de qué trata este proyecto para futuras clasificaciones IA (máx 260 caracteres)."),
            "colorIndex" to Schema.integer(description = "Índice de color sugerido entre 0 y 7.")
        )
    )

    private fun suggestProjectConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = suggestProjectSchema
        maxOutputTokens = 2048
        thinkingConfig = com.google.firebase.ai.type.thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryProjectSuggesterModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = suggestProjectConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text("Eres el arquitecto de proyectos de Fluid OS. Detectas temas comunes entre ideas sueltas en 'General' y propones un nuevo proyecto útil en español.")
            }
        )
    }

    private val fallbackProjectSuggesterModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = suggestProjectConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text("Eres el arquitecto de proyectos de Fluid OS. Detectas temas comunes entre ideas sueltas en 'General' y propones un nuevo proyecto útil en español.")
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun classifyIdea(
        rawText: String,
        projects: List<ProjectCategory>,
        currentTimeContext: String
    ): AiClassificationResult {
        val projectsContext = if (projects.isEmpty()) {
            "No hay proyectos creados todavía. Usa matchedProjectId='' y matchedProjectName='General'."
        } else {
            projects.joinToString("\n") { p ->
                "- ID: \"${p.id}\" | Nombre: \"${p.name}\" | Trata sobre: \"${p.description.ifBlank { "Sin descripción" }}\""
            }
        }

        val prompt = """
            Hora y contexto actual: $currentTimeContext

            Proyectos disponibles del usuario:
            $projectsContext

            Idea o tarea capturada:
            "$rawText"

            Clasifica la idea en el proyecto más adecuado leyendo cuidadosamente de qué trata cada proyecto, asigna prioridad numérica (1-100) y sugiere un recordatorio contextual inteligente.
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryClassifierModel,
            fallback = fallbackClassifierModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini devolvió una respuesta vacía.")
        }

        val json = JSONObject(jsonString)
        val rawProjectId = json.optString("matchedProjectId", "").trim()
        val validProject = projects.firstOrNull { it.id == rawProjectId }
            ?: projects.firstOrNull { it.name.equals(json.optString("matchedProjectName", ""), ignoreCase = true) }

        val rawPriorityLevel = json.optString("priorityLevel", "MEDIUM")
        val priorityLevel = PriorityLevel.fromRaw(rawPriorityLevel)
        val score = json.optInt("priorityScore", priorityLevel.defaultScore).coerceIn(1, 100)
        val estimated = json.optInt("estimatedMinutes", 20).coerceIn(5, 240)
        val delay = json.optInt("suggestedDelayMinutes", 120).coerceIn(15, 4320)

        val tagsArray = json.optJSONArray("tags")
        val tags = buildList {
            if (tagsArray != null) {
                for (i in 0 until minOf(tagsArray.length(), 4)) {
                    val t = tagsArray.optString(i).trim()
                    if (t.isNotEmpty()) add(t.take(24))
                }
            }
        }

        return AiClassificationResult(
            title = json.optString("title", rawText.take(80)).ifBlank { rawText.take(80) },
            aiSummary = json.optString("aiSummary", ""),
            matchedProjectId = validProject?.id ?: "",
            matchedProjectName = validProject?.name ?: json.optString("matchedProjectName", "General").ifBlank { "General" },
            priorityLevel = priorityLevel,
            priorityScore = score,
            estimatedMinutes = estimated,
            tags = tags,
            reminderText = json.optString("reminderText", "Retomar esta idea: ${rawText.take(50)}"),
            suggestedDelayMinutes = delay,
            isOfflineFallback = false
        )
    }

    fun streamProjectDigest(
        ideas: List<IdeaItem>,
        analytics: List<ProjectAnalyticsItem>,
        currentTimeContext: String
    ): Flow<String> = flow {
        val projectSummary = if (analytics.isEmpty()) {
            "Sin proyectos creados."
        } else {
            analytics.joinToString("\n") { item ->
                "- ${item.project.name}: ${item.pendingIdeas} pendientes, ${item.completedIdeas} hechas, ${item.totalMinutes} min invertidos, última actividad hace ${item.daysSinceActivity} días (abandonado=${item.isAbandoned})"
            }
        }

        val topPending = ideas.filter { !it.completed }
            .sortedByDescending { it.priorityScore }
            .take(6)
            .joinToString("\n") { idea ->
                "- [${idea.priorityScore}/100 ${idea.priority.labelEs}] ${idea.title} (${idea.projectName.ifBlank { "General" }})"
            }

        val prompt = """
            Contexto temporal: $currentTimeContext

            Estado de proyectos:
            $projectSummary

            Top ideas pendientes:
            ${topPending.ifBlank { "Sin ideas pendientes." }}

            Dame un resumen ejecutivo breve en 3 puntos:
            1) Qué idea atacar primero ahora mismo y por qué.
            2) Alerta sobre proyectos abandonados o desequilibrio de tiempo.
            3) Sugerencia inteligente de bloque o recordatorio para hoy.
        """.trimIndent()

        val result = runWithFallback(
            primary = primaryInsightModel,
            fallback = fallbackInsightModel
        ) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (result.isBlank()) {
            throw IllegalStateException("Gemini no generó contenido.")
        }
    }

    suspend fun breakdownIdeaIntoSubtasks(idea: IdeaItem): List<String> {
        val prompt = """
            Descompón esta idea en 3 a 6 pasos concretos, breves y accionables en orden lógico:
            Título: "${idea.title}"
            Contexto: "${idea.aiSummary.ifBlank { idea.rawText }}"
            Proyecto: "${idea.projectName.ifBlank { "General" }}"
            Tiempo estimado: ${idea.estimatedMinutes} min
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primarySubtasksModel,
            fallback = fallbackSubtasksModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini devolvió una lista vacía.")
        }

        val arr = JSONObject(jsonString).optJSONArray("steps") ?: return emptyList()
        return buildList {
            for (i in 0 until minOf(arr.length(), 8)) {
                val step = arr.optString(i).trim()
                if (step.isNotEmpty()) add(step.take(110))
            }
        }
    }

    suspend fun suggestProjectFromUnassigned(
        unassignedIdeas: List<IdeaItem>,
        existingProjects: List<ProjectCategory>
    ): SuggestedProject {
        val ideasList = unassignedIdeas.take(12).joinToString("\n") {
            "- ${it.title}: ${it.aiSummary.ifBlank { it.rawText.take(120) }}"
        }
        val existingNames = existingProjects.joinToString(", ") { it.name }.ifBlank { "Ninguno" }
        val prompt = """
            Proyectos que el usuario ya tiene: $existingNames

            Ideas sin proyecto (actualmente en "General"):
            $ideasList

            Propón UN proyecto nuevo (diferente a los existentes) que agrupe el tema principal de estas ideas.
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryProjectSuggesterModel,
            fallback = fallbackProjectSuggesterModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini no pudo sugerir un proyecto.")
        }

        val obj = JSONObject(jsonString)
        val name = obj.optString("name", "").trim().take(50)
        if (name.isEmpty()) {
            throw IllegalStateException("Sugerencia de proyecto vacía.")
        }
        val description = obj.optString("description", "").trim().take(300)
        val colorIndex = obj.optInt("colorIndex", existingProjects.size % 8).coerceIn(0, 7)
        return SuggestedProject(name = name, description = description, colorIndex = colorIndex)
    }

    fun classifyOfflineFallback(
        rawText: String,
        projects: List<ProjectCategory>
    ): AiClassificationResult {
        val lower = rawText.lowercase()
        val tokens = lower.split(Regex("[^a-záéíóúñ0-9]+")).filter { it.length >= 3 }.toSet()

        val bestProject = projects.maxByOrNull { project ->
            val haystack = "${project.name} ${project.description}".lowercase()
            tokens.count { token -> haystack.contains(token) }
        }?.takeIf { project ->
            val haystack = "${project.name} ${project.description}".lowercase()
            tokens.any { token -> haystack.contains(token) }
        }

        val (priority, score, delayMins) = when {
            listOf("urgente", "crítico", "hoy", "ya", "ahora", "inmediato").any { it in lower } ->
                Triple(PriorityLevel.URGENT, 92, 45)
            listOf("importante", "pronto", "mañana", "prioridad", "clave").any { it in lower } ->
                Triple(PriorityLevel.HIGH, 76, 180)
            listOf("algún día", "luego", "opcional", "después", "quizás").any { it in lower } ->
                Triple(PriorityLevel.LOW, 28, 1440)
            else -> Triple(PriorityLevel.MEDIUM, 54, 360)
        }

        val cleanTitle = rawText.trim().lineSequence().firstOrNull().orEmpty().take(85).ifBlank { "Nueva idea" }

        return AiClassificationResult(
            title = cleanTitle,
            aiSummary = "Guardada en caché offline. Se refinará con Gemini al recuperar conexión.",
            matchedProjectId = bestProject?.id ?: "",
            matchedProjectName = bestProject?.name ?: "General",
            priorityLevel = priority,
            priorityScore = score,
            estimatedMinutes = 20,
            tags = listOf("offline"),
            reminderText = "Revisar: $cleanTitle",
            suggestedDelayMinutes = delayMins,
            isOfflineFallback = true
        )
    }
}
