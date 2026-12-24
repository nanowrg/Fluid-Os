package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Base64
import com.example.data.model.AiClassificationResult
import com.example.data.model.AttachmentKind
import com.example.data.model.BioEnergyLevel
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaItem
import com.example.data.model.NeuralPulse
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.data.model.SuggestedProject
import com.example.data.model.SynapseLink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets

data class CleanedIdeaResult(
    val title: String,
    val summary: String
)

data class AttachmentAnalysisResult(
    val summary: String,
    val tasks: List<String>
)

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
                        schemaString(
                            "Título completo, claro y accionable en español. OBLIGATORIO: conserva el nombre completo de la idea sin recortarlo, sin abreviarlo, sin omitir detalles clave y sin usar puntos suspensivos (...)."
                        )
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

    private val bioneuralSchema: JSONObject by lazy {
        val linkSchema = JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("sourceId", schemaString("ID exacto de la primera idea."))
                    .put("targetId", schemaString("ID exacto de la segunda idea."))
                    .put("reason", schemaString("Por qué están conectadas en español (máx 70 caracteres)."))
                    .put("strength", JSONObject().put("type", "NUMBER").put("description", "Fuerza entre 0.3 y 1.0."))
            )
            .put("required", JSONArray(listOf("sourceId", "targetId", "reason", "strength")))

        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("headline", schemaString("Síntesis orgánica muy breve (máx 55 caracteres)."))
                    .put("insight", schemaString("Consejo accionable que conecta proyectos, bandeja y energía (máx 210 caracteres)."))
                    .put("recommendedIdeaId", schemaString("ID exacto de la mejor idea para atacar ahora según la energía y hora."))
                    .put("suggestedFocusMinutes", schemaInteger("Duración sugerida de foco entre 10 y 60 minutos."))
                    .put("synapses", JSONObject().put("type", "ARRAY").put("items", linkSchema))
            )
            .put(
                "required",
                JSONArray(listOf("headline", "insight", "recommendedIdeaId", "suggestedFocusMinutes", "synapses"))
            )
    }

    private val cleanIdeaSchema: JSONObject by lazy {
        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put(
                        "title",
                        schemaString(
                            "Título limpio y completo en español. No lo recortes, no omitas partes importantes ni agregues puntos suspensivos (...)."
                        )
                    )
                    .put("summary", schemaString("Notas ordenadas o siguiente paso claro en español (máx 320 caracteres)."))
            )
            .put("required", JSONArray(listOf("title", "summary")))
    }

    private val attachmentAnalysisSchema: JSONObject by lazy {
        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("summary", schemaString("Resumen claro y útil en español de los puntos clave del adjunto (máx 520 caracteres)."))
                    .put(
                        "tasks",
                        JSONObject()
                            .put("type", "ARRAY")
                            .put("items", JSONObject().put("type", "STRING"))
                            .put("description", "Entre 2 y 6 tareas concretas y accionables extraídas del adjunto (máx 100 caracteres cada una).")
                    )
            )
            .put("required", JSONArray(listOf("summary", "tasks")))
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
            title = ensureCompleteTitle(
                aiTitle = json.optString("title", ""),
                rawText = rawText
            ),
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

    suspend fun analyzeBioneuralEcosystem(
        ideas: List<IdeaItem>,
        analytics: List<ProjectAnalyticsItem>,
        energy: BioEnergyLevel,
        currentTimeContext: String
    ): NeuralPulse {
        val activeIdeas = ideas.filter { !it.completed }
        val byId = activeIdeas.associateBy { it.id }

        val projectLines = if (analytics.isEmpty()) {
            "Sin proyectos creados."
        } else {
            analytics.joinToString("\n") { item ->
                "- ${item.project.name}: ${item.pendingIdeas} pendientes, ${item.completedIdeas} hechas, ${item.totalMinutes} min, inactivo ${item.daysSinceActivity}d"
            }
        }
        val ideasBlock = BioneuralEngine.summarizeForPrompt(activeIdeas)
        val (peakWindow, isPeakNow) = BioneuralEngine.computePeakHourWindow(ideas)
        val untaggedCount = BioneuralEngine.countUntaggedActive(activeIdeas)
        val overdueCount = activeIdeas.count { it.dueAtMillis > 0L && it.dueAtMillis < System.currentTimeMillis() }
        val batchCluster = BioneuralEngine.detectBatchCluster(activeIdeas)
        val batchLine = batchCluster?.let { "Lote sugerido: ${it.third.size} ideas sobre «${it.first}» (~${it.second}m)." }
            ?: "Sin lotes dominantes."

        val prompt = """
            Hora y contexto actual: $currentTimeContext
            Energía biológica actual del usuario: ${energy.labelEs} (${energy.hintEs})
            Ventana de productividad pico detectada: $peakWindow (¿ahora mismo en hora pico? ${if (isPeakNow) "SÍ" else "NO"})
            Ideas vencidas: $overdueCount | Ideas sin etiqueta: $untaggedCount | $batchLine

            Proyectos (vitalidad actual):
            $projectLines

            Ideas y tareas activas (incluye bandeja sin categoría y proyectos):
            $ideasBlock

            Regla estricta: NO sugieras cambiar etiquetas en ideas que ya tienen tags distintos de SIN_ETIQUETA.
            Analiza el ecosistema de forma proactiva como una red bioneural ejecutiva:
            1) Resume el estado operativo y el siguiente movimiento clave en un headline muy corto y directo.
            2) Da un insight breve y accionable conectando hora pico, energía, riesgos vencidos, lotes y proyectos fríos.
            3) Elige recommendedIdeaId usando SOLO un ID exacto de la lista de arriba.
            4) Propón entre 2 y 6 sinapsis (synapses) con relaciones semánticas reales entre pares de IDs distintos de la lista.
        """.trimIndent()

        val jsonString = executeWithOptionalFallback(
            systemInstruction = BIONEURAL_SYSTEM_PROMPT,
            prompt = prompt,
            responseSchema = bioneuralSchema,
            maxOutputTokens = 2048
        )

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini devolvió un pulso bioneural vacío.")
        }

        val root = JSONObject(jsonString)
        val rawRecId = root.optString("recommendedIdeaId", "").trim()
        val validRec = byId[rawRecId] ?: activeIdeas.maxByOrNull { it.priorityScore }

        val seenPairs = mutableSetOf<String>()
        val rawSynapses = root.optJSONArray("synapses") ?: JSONArray()
        val validLinks = buildList {
            for (i in 0 until minOf(rawSynapses.length(), 6)) {
                val obj = rawSynapses.optJSONObject(i) ?: continue
                val srcId = obj.optString("sourceId", "").trim()
                val tgtId = obj.optString("targetId", "").trim()
                if (srcId == tgtId) continue
                val src = byId[srcId] ?: continue
                val tgt = byId[tgtId] ?: continue
                val pairKey = if (srcId < tgtId) "$srcId|$tgtId" else "$tgtId|$srcId"
                if (!seenPairs.add(pairKey)) continue
                val reason = obj.optString("reason", "Conexión semántica detectada").trim().take(80)
                val strength = obj.optDouble("strength", 0.7).toFloat().coerceIn(0.3f, 1f)
                add(
                    SynapseLink(
                        sourceId = src.id,
                        targetId = tgt.id,
                        sourceTitle = src.title.ifBlank { src.rawText.take(40) },
                        targetTitle = tgt.title.ifBlank { tgt.rawText.take(40) },
                        reason = reason,
                        strength = strength,
                        isAiGenerated = true
                    )
                )
            }
        }

        val headline = root.optString("headline", "Simbiosis bioneural activa")
            .trim().ifBlank { "Simbiosis bioneural activa" }.take(70)
        val insight = root.optString("insight", "")
            .trim().ifBlank { "Enfócate en tu prioridad más alineada a tu energía actual." }.take(240)
        val focusMins = root.optInt("suggestedFocusMinutes", 25).coerceIn(10, 60)

        return NeuralPulse(
            headline = headline,
            insight = insight,
            recommendedIdeaId = validRec?.id.orEmpty(),
            recommendedIdeaTitle = validRec?.title.orEmpty(),
            suggestedEnergy = energy,
            suggestedFocusMinutes = focusMins,
            synapseLinks = if (validLinks.isNotEmpty()) validLinks else BioneuralEngine.computeLocalSynapses(activeIdeas, 6),
            generatedAtMillis = System.currentTimeMillis(),
            isAiGenerated = true
        )
    }

    suspend fun cleanAndStructureIdea(rawText: String): CleanedIdeaResult {
        val cleanedInput = rawText.trim().take(2000)
        if (cleanedInput.isEmpty()) {
            throw IllegalArgumentException("Escribe o dicta una idea primero.")
        }
        val prompt = """
            Reescribe este texto caótico o dictado por voz en un título claro y unas notas estructuradas con el siguiente paso concreto. Conserva todas las ideas importantes sin inventar datos.

            Texto original:
            "$cleanedInput"
        """.trimIndent()

        val jsonString = executeWithOptionalFallback(
            systemInstruction = CLEAN_IDEA_SYSTEM_PROMPT,
            prompt = prompt,
            responseSchema = cleanIdeaSchema,
            maxOutputTokens = 1024
        )
        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini devolvió una respuesta vacía.")
        }
        val obj = JSONObject(jsonString)
        val title = ensureCompleteTitle(
            aiTitle = obj.optString("title", ""),
            rawText = cleanedInput
        )
        val summary = obj.optString("summary", "").trim().take(360)
        return CleanedIdeaResult(title = title, summary = summary)
    }

    suspend fun analyzeAttachment(
        attachment: IdeaAttachment,
        file: File
    ): AttachmentAnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        val configuredModel = keyStore.getModelName()
        if (!file.exists()) {
            throw GeminiApiException(0, "No se encontró el archivo adjunto en el dispositivo.")
        }

        val parts = JSONArray()
        when (attachment.kind) {
            AttachmentKind.TEXT -> {
                val textContent = readUtf8Bounded(file, MAX_AI_TEXT_BYTES)
                if (textContent.isBlank()) {
                    throw GeminiApiException(0, "El archivo de texto está vacío.")
                }
                parts.put(
                    JSONObject().put(
                        "text",
                        "Archivo: ${attachment.displayName}\n\nContenido:\n$textContent\n\n" +
                            "Resume sus puntos clave y extrae de 2 a 6 tareas concretas y accionables en español."
                    )
                )
            }
            AttachmentKind.IMAGE -> {
                val jpegBytes = encodeResizedImageJpeg(file, maxDimPx = 1024, quality = 78)
                    ?: throw GeminiApiException(0, "No se pudo preparar la imagen para analizarla con Gemini.")
                parts.put(
                    JSONObject().put(
                        "text",
                        "Analiza esta imagen adjunta (${attachment.displayName}). Resume lo más relevante y extrae de 2 a 6 tareas concretas en español."
                    )
                )
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", "image/jpeg")
                            .put("data", Base64.encodeToString(jpegBytes, Base64.NO_WRAP))
                    )
                )
            }
            AttachmentKind.PDF -> {
                val pageJpegs = renderPdfPagesAsJpeg(file, maxPages = 3, maxWidthPx = 896, quality = 72)
                if (pageJpegs.isEmpty()) {
                    throw GeminiApiException(0, "No se pudo leer este PDF (puede estar cifrado o dañado).")
                }
                parts.put(
                    JSONObject().put(
                        "text",
                        "Analiza estas primeras ${pageJpegs.size} páginas del PDF (${attachment.displayName}). " +
                            "Resume sus ideas clave y extrae de 2 a 6 tareas accionables en español."
                    )
                )
                pageJpegs.forEach { bytes ->
                    parts.put(
                        JSONObject().put(
                            "inlineData",
                            JSONObject()
                                .put("mimeType", "image/jpeg")
                                .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
                        )
                    )
                }
            }
            AttachmentKind.OTHER -> {
                if (!looksPrintableText(file)) {
                    throw GeminiApiException(0, "El análisis IA directo está disponible para texto, Markdown, Pine, imágenes y PDF.")
                }
                val textContent = readUtf8Bounded(file, MAX_AI_TEXT_BYTES)
                parts.put(
                    JSONObject().put(
                        "text",
                        "Archivo: ${attachment.displayName}\n\nContenido:\n$textContent\n\n" +
                            "Resume sus puntos clave y extrae de 2 a 6 tareas concretas en español."
                    )
                )
            }
            AttachmentKind.VIDEO, AttachmentKind.AUDIO -> {
                throw GeminiApiException(0, "El análisis IA directo está disponible para texto, Markdown, Pine, imágenes y PDF.")
            }
        }

        val jsonString = try {
            restClient.generateContentWithParts(
                apiKey = apiKey,
                modelName = configuredModel,
                systemInstruction = ATTACHMENT_SYSTEM_PROMPT,
                userParts = parts,
                responseSchema = attachmentAnalysisSchema,
                maxOutputTokens = 2048
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: GeminiApiException) {
            if (!e.isTransient || configuredModel != GeminiApiKeyStore.DEFAULT_MODEL) {
                throw e
            }
            restClient.generateContentWithParts(
                apiKey = apiKey,
                modelName = GeminiApiKeyStore.FALLBACK_MODEL,
                systemInstruction = ATTACHMENT_SYSTEM_PROMPT,
                userParts = parts,
                responseSchema = attachmentAnalysisSchema,
                maxOutputTokens = 2048
            )
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini devolvió un análisis vacío.")
        }
        val obj = JSONObject(jsonString)
        val summary = obj.optString("summary", "").trim().take(600)
        val tasksArr = obj.optJSONArray("tasks") ?: JSONArray()
        val tasks = buildList {
            for (i in 0 until minOf(tasksArr.length(), 6)) {
                val t = tasksArr.optString(i).trim()
                if (t.isNotEmpty()) add(t.take(110))
            }
        }
        AttachmentAnalysisResult(summary = summary, tasks = tasks)
    }

    private fun readUtf8Bounded(file: File, maxBytes: Int): String {
        FileInputStream(file).use { input ->
            val buf = ByteArray(minOf(file.length().coerceAtLeast(1L), maxBytes.toLong()).toInt())
            var offset = 0
            while (offset < buf.size) {
                val read = input.read(buf, offset, buf.size - offset)
                if (read <= 0) break
                offset += read
            }
            return String(buf, 0, offset, StandardCharsets.UTF_8)
        }
    }

    private fun looksPrintableText(file: File): Boolean = runCatching {
        FileInputStream(file).use { input ->
            val sample = ByteArray(minOf(file.length().toInt().coerceAtLeast(0), 2048))
            val read = input.read(sample)
            if (read <= 0) return false
            var control = 0
            for (i in 0 until read) {
                val b = sample[i].toInt() and 0xFF
                if (b == 0) return false
                if (b < 9 || b in 14..31) control++
            }
            control <= read / 10
        }
    }.getOrDefault(false)

    private fun encodeResizedImageJpeg(file: File, maxDimPx: Int, quality: Int): ByteArray? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDimPx || bounds.outHeight / sample > maxDimPx) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return null
        val out = ByteArrayOutputStream()
        decoded.compress(Bitmap.CompressFormat.JPEG, quality, out)
        decoded.recycle()
        out.toByteArray().takeIf { it.size <= MAX_AI_INLINE_BYTES }
    }.getOrNull()

    private fun renderPdfPagesAsJpeg(
        file: File,
        maxPages: Int,
        maxWidthPx: Int,
        quality: Int
    ): List<ByteArray> = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = minOf(renderer.pageCount, maxPages)
                var totalBytes = 0
                buildList {
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                            val w = maxWidthPx
                            val h = (w * ratio).toInt().coerceIn(200, 1600)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val out = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
                            bmp.recycle()
                            val bytes = out.toByteArray()
                            if (totalBytes + bytes.size <= MAX_AI_INLINE_BYTES) {
                                totalBytes += bytes.size
                                add(bytes)
                            }
                        }
                    }
                }
            }
        }
    }.getOrDefault(emptyList())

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

        val cleanTitle = ensureCompleteTitle(aiTitle = "", rawText = rawText)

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

    internal companion object {
        /**
         * Preserves the full idea title even if Gemini attempts to abbreviate,
         * clip mid-sentence, or append trailing ellipsis ("..." / "…").
         */
        fun ensureCompleteTitle(aiTitle: String, rawText: String): String {
            val normalizedRaw = rawText.trim().replace(Regex("\\s+"), " ").take(MAX_TITLE_CHARS)
            val firstLine = rawText.trim().lineSequence()
                .map { it.trim().replace(Regex("\\s+"), " ") }
                .firstOrNull { it.isNotEmpty() }
                .orEmpty()
                .take(MAX_TITLE_CHARS)
            val fallback = firstLine.ifBlank { normalizedRaw }.ifBlank { "Nueva idea" }

            val cleanedAi = aiTitle.trim().replace(Regex("\\s+"), " ").take(MAX_TITLE_CHARS)
            if (cleanedAi.isBlank()) return fallback

            val hasEllipsis = cleanedAi.endsWith("...") || cleanedAi.endsWith("…")
            if (hasEllipsis) {
                val stem = cleanedAi.removeSuffix("...").removeSuffix("…").trimEnd()
                return when {
                    fallback.length > stem.length -> fallback
                    normalizedRaw.length > stem.length -> normalizedRaw
                    else -> stem.ifBlank { fallback }
                }
            }

            // Catch silent prefix truncation (e.g. model drops the tail of a long sentence)
            val looksClipped = fallback.length >= 60 &&
                cleanedAi.length < fallback.length &&
                fallback.startsWith(cleanedAi, ignoreCase = true)
            if (looksClipped) return fallback

            // Catch overly aggressive compression on single-line long ideas
            val rawIsSingleLongLine = rawText.trim().lines().count { it.isNotBlank() } == 1 &&
                fallback.length >= 75
            if (rawIsSingleLongLine && cleanedAi.length < (fallback.length * 0.60).toInt()) {
                return fallback
            }

            return cleanedAi
        }

        const val MAX_TITLE_CHARS = 1200

        const val CLASSIFIER_SYSTEM_PROMPT =
            "Eres el motor inteligente de clasificación y prioridad de Fluid OS. " +
                "Analizas ideas y tareas en bruto del usuario, las asignas al proyecto correcto " +
                "comparando el contenido de la idea con el nombre y la descripción de cada proyecto, " +
                "calculas su prioridad del 1 al 100 (URGENT 88-100, HIGH 68-87, MEDIUM 40-67, LOW 1-39) " +
                "y sugieres un recordatorio contextual práctico en español. " +
                "REGLA ESTRICTA DE TÍTULO: Nunca cortes, acortes ni pongas '...' en el campo title. " +
                "Mantén el nombre completo de la idea tal como la expresó el usuario (solo corrige ortografía o puntuación menor si hace falta)."

        const val INSIGHT_SYSTEM_PROMPT =
            "Eres el estratega de enfoque personal de Fluid OS. Responde siempre en español claro, " +
                "directo, minimalista y accionable en 3 viñetas breves."

        const val SUBTASKS_SYSTEM_PROMPT =
            "Eres el planificador táctico de Fluid OS. Descompones ideas en pasos breves y ejecutables en español."

        const val PROJECT_SUGGESTER_SYSTEM_PROMPT =
            "Eres el arquitecto de proyectos de Fluid OS. Detectas temas comunes entre ideas sueltas en 'General' y propones un nuevo proyecto útil en español."

        const val BIONEURAL_SYSTEM_PROMPT =
            "Eres el núcleo bioneural de Fluid OS. Analizas ideas, proyectos y energía humana como un ecosistema orgánico interconectado. " +
                "Responde siempre en español natural, breve, preciso y sin relleno. Usa únicamente los IDs exactos proporcionados."

        const val CLEAN_IDEA_SYSTEM_PROMPT =
            "Eres un editor minimalista de notas en español. Conviertes texto rápido o dictado por voz en un título completo y notas ordenadas con el siguiente paso concreto, sin inventar hechos. " +
                "Nunca recortes el título ni agregues puntos suspensivos; conserva todos los detalles clave."

        const val ATTACHMENT_SYSTEM_PROMPT =
            "Eres el analista de documentos, imágenes y código de Fluid OS. Lees adjuntos (PDF, notas Markdown, código Pine Script, texto o imágenes) y devuelves un resumen breve y tareas concretas en español."

        const val MAX_AI_TEXT_BYTES = 48 * 1024
        const val MAX_AI_INLINE_BYTES = 3 * 1024 * 1024
    }
}
