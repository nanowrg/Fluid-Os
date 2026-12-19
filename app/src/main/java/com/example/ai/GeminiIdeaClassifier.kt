package com.example.ai

import com.example.data.model.AiClassificationResult
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.data.model.SuggestedProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import org.json.JSONArray
import org.json.JSONObject

class GeminiIdeaClassifier(
    private val keyStore: GeminiApiKeyStore,
    private val restClient: GeminiRestClient = GeminiRestClient()
) {

    private val classificationSchema: JSONObject by lazy {
        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put(
                        "title",
                        schemaString("Título claro, breve y accionable en español (máx 90 caracteres).")
                    )
                    .put(
                        "aiSummary",
                        schemaString("Siguiente paso concreto o nota de contexto útil en español (máx 180 caracteres).")
                    )
                    .put(
                        "matchedProjectId",
                        schemaString("El ID exacto del proyecto que mejor encaja con la idea según su descripción, o cadena vacía si ninguno aplica.")
                    )
                    .put(
                        "matchedProjectName",
                        schemaString("Nombre del proyecto seleccionado, o 'General' si no hay proyectos creados.")
                    )
                    .put(
                        "priorityLevel",
                        JSONObject()
                            .put("type", "STRING")
                            .put("enum", JSONArray(listOf("URGENT", "HIGH", "MEDIUM", "LOW")))
                            .put("description", "Nivel de prioridad de la idea.")
                    )
                    .put(
                        "priorityScore",
                        schemaInteger("Puntuación numérica de prioridad de 1 a 100 (mayor = más prioritario).")
                    )
                    .put(
                        "estimatedMinutes",
                        schemaInteger("Tiempo estimado realista en minutos entre 5 y 240.")
                    )
                    .put(
                        "tags",
                        JSONObject()
                            .put("type", "ARRAY")
                            .put("items", JSONObject().put("type", "STRING"))
                            .put("description", "Entre 1 y 3 etiquetas cortas relevantes en minúsculas.")
                    )
                    .put(
                        "reminderText",
                        schemaString("Recordatorio contextual inteligente breve adaptado al momento del día y urgencia.")
                    )
                    .put(
                        "suggestedDelayMinutes",
                        schemaInteger("Minutos recomendados desde ahora para enviar el recordatorio (ej: 30, 120, 480, 1440).")
                    )
            )
            .put(
                "required",
                JSONArray(
                    listOf(
                        "title",
                        "aiSummary",
                        "matchedProjectId",
                        "matchedProjectName",
                        "priorityLevel",
                        "priorityScore",
                        "estimatedMinutes",
                        "tags",
                        "reminderText",
                        "suggestedDelayMinutes"
                    )
                )
            )
    }

    private val subtasksSchema: JSONObject by lazy {
        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject().put(
                    "steps",
                    JSONObject()
                        .put("type", "ARRAY")
                        .put("items", JSONObject().put("type", "STRING"))
                        .put("description", "Entre 3 y 6 pasos concretos, cortos y accionables en español (máx 100 caracteres cada uno).")
                )
            )
            .put("required", JSONArray(listOf("steps")))
    }

    private val suggestProjectSchema: JSONObject by lazy {
        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("name", schemaString("Nombre corto y claro del proyecto sugerido (máx 40 caracteres)."))
                    .put("description", schemaString("Descripción clara de qué trata este proyecto para futuras clasificaciones IA (máx 260 caracteres)."))
                    .put("colorIndex", schemaInteger("Índice de color sugerido entre 0 y 7."))
            )
            .put("required", JSONArray(listOf("name", "description", "colorIndex")))
    }

    fun hasApiKey(): Boolean = keyStore.hasApiKey()

    private fun requireApiKey(): String =
        keyStore.getApiKey()?.takeIf { it.isNotBlank() } ?: throw GeminiApiKeyMissingException()

    private suspend fun executeWithOptionalFallback(
        systemInstruction: String,
        prompt: String,
        responseSchema: JSONObject?,
        maxOutputTokens: Int
    ): String {
        val apiKey = requireApiKey()
        val configuredModel = keyStore.getModelName()
        try {
            return restClient.generateContent(
                apiKey = apiKey,
                modelName = configuredModel,
                systemInstruction = systemInstruction,
                prompt = prompt,
                responseSchema = responseSchema,
                maxOutputTokens = maxOutputTokens
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: GeminiApiException) {
            if (!e.isTransient || configuredModel != GeminiApiKeyStore.DEFAULT_MODEL) {
                throw e
            }
            return restClient.generateContent(
                apiKey = apiKey,
                modelName = GeminiApiKeyStore.FALLBACK_MODEL,
                systemInstruction = systemInstruction,
                prompt = prompt,
                responseSchema = responseSchema,
                maxOutputTokens = maxOutputTokens
            )
        }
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

        val jsonString = executeWithOptionalFallback(
            systemInstruction = CLASSIFIER_SYSTEM_PROMPT,
            prompt = prompt,
            responseSchema = classificationSchema,
            maxOutputTokens = 4096
        )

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
        val apiKey = requireApiKey()
        val modelName = keyStore.getModelName()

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

        var emittedAny = false
        try {
            restClient.streamGenerateContent(
                apiKey = apiKey,
                modelName = modelName,
                systemInstruction = INSIGHT_SYSTEM_PROMPT,
                prompt = prompt,
                maxOutputTokens = 2048
            ).collect { partial ->
                emittedAny = true
                emit(partial)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GeminiApiException) {
            if (!emittedAny && e.isTransient && modelName == GeminiApiKeyStore.DEFAULT_MODEL) {
                emitAll(
                    restClient.streamGenerateContent(
                        apiKey = apiKey,
                        modelName = GeminiApiKeyStore.FALLBACK_MODEL,
                        systemInstruction = INSIGHT_SYSTEM_PROMPT,
                        prompt = prompt,
                        maxOutputTokens = 2048
                    )
                )
            } else {
                throw e
            }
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

        val jsonString = executeWithOptionalFallback(
            systemInstruction = SUBTASKS_SYSTEM_PROMPT,
            prompt = prompt,
            responseSchema = subtasksSchema,
            maxOutputTokens = 2048
        )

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

        val jsonString = executeWithOptionalFallback(
            systemInstruction = PROJECT_SUGGESTER_SYSTEM_PROMPT,
            prompt = prompt,
            responseSchema = suggestProjectSchema,
            maxOutputTokens = 2048
        )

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
            aiSummary = "Guardada en caché offline. Se refinará con Gemini al configurar tu API Key y recuperar conexión.",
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

    private fun schemaString(description: String): JSONObject =
        JSONObject().put("type", "STRING").put("description", description)

    private fun schemaInteger(description: String): JSONObject =
        JSONObject().put("type", "INTEGER").put("description", description)

    private companion object {
        const val CLASSIFIER_SYSTEM_PROMPT =
            "Eres el motor inteligente de clasificación y prioridad de Fluid OS. " +
                "Analizas ideas y tareas en bruto del usuario, las asignas al proyecto correcto " +
                "comparando el contenido de la idea con el nombre y la descripción de cada proyecto, " +
                "calculas su prioridad del 1 al 100 (URGENT 88-100, HIGH 68-87, MEDIUM 40-67, LOW 1-39) " +
                "y sugieres un recordatorio contextual práctico en español."

        const val INSIGHT_SYSTEM_PROMPT =
            "Eres el estratega de enfoque personal de Fluid OS. Responde siempre en español claro, " +
                "directo, minimalista y accionable en 3 viñetas breves."

        const val SUBTASKS_SYSTEM_PROMPT =
            "Eres el planificador táctico de Fluid OS. Descompones ideas en pasos breves y ejecutables en español."

        const val PROJECT_SUGGESTER_SYSTEM_PROMPT =
            "Eres el arquitecto de proyectos de Fluid OS. Detectas temas comunes entre ideas sueltas en 'General' y propones un nuevo proyecto útil en español."
    }
}
