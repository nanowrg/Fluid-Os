package com.example.ai

import android.content.Context
import com.example.data.model.BioEnergyLevel
import com.example.data.model.IdeaItem
import com.example.data.model.NeuralPulse
import com.example.data.model.PriorityLevel
import com.example.data.model.ProactiveNudge
import com.example.data.model.ProactiveNudgeAction
import com.example.data.model.ProjectCategory
import com.example.data.model.SynapseLink
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local zero-latency bioneural helper that computes instant semantic synapses
 * between ideas/projects and persists the user's energy rhythm and last Gemini
 * neural synthesis in private device storage.
 */
object BioneuralEngine {

    private val STOP_WORDS = setOf(
        "para", "como", "esta", "este", "esto", "sobre", "entre", "desde", "hasta",
        "todo", "toda", "todos", "todas", "pero", "más", "mas", "solo", "muy",
        "bien", "hacer", "crear", "tener", "debe", "puede", "una", "uno", "unos",
        "unas", "los", "las", "del", "con", "sin", "por", "que", "qué", "general",
        "idea", "tarea", "nuevo", "nueva", "revisar", "ver", "usar"
    )

    private val TOKEN_REGEX = Regex("[^a-záéíóúñü0-9]+")

    fun extractTokens(text: String): Set<String> =
        text.lowercase()
            .split(TOKEN_REGEX)
            .filter { it.length >= 4 && it !in STOP_WORDS }
            .toSet()

    fun computeLocalSynapses(
        ideas: List<IdeaItem>,
        maxLinks: Int = 6
    ): List<SynapseLink> {
        val active = ideas.filter { !it.completed }.take(28)
        if (active.size < 2) return emptyList()

        val tokenMap = active.associate { idea ->
            val tagSet = idea.tags.map { it.lowercase().trim() }.filter { it.length >= 3 }.toSet()
            val textTokens = extractTokens("${idea.title} ${idea.aiSummary} ${idea.rawText}")
            idea.id to (tagSet to textTokens)
        }

        val candidates = mutableListOf<SynapseLink>()
        for (i in active.indices) {
            val a = active[i]
            val (tagsA, wordsA) = tokenMap[a.id] ?: continue
            for (j in (i + 1) until active.size) {
                val b = active[j]
                val (tagsB, wordsB) = tokenMap[b.id] ?: continue
                val sharedTags = tagsA.intersect(tagsB)
                val sharedWords = wordsA.intersect(wordsB)

                val crossProjectBonus = if (a.projectId != b.projectId) 0.16f else 0f
                val rawScore = sharedTags.size * 0.34f + sharedWords.size * 0.22f + crossProjectBonus
                if (sharedTags.isEmpty() && sharedWords.isEmpty()) continue
                if (rawScore < 0.28f) continue

                val reason = when {
                    sharedTags.isNotEmpty() -> "Comparten #${sharedTags.first()}"
                    sharedWords.isNotEmpty() && a.projectId != b.projectId ->
                        "Tema común entre áreas: «${sharedWords.first()}»"
                    else -> "Relacionadas por «${sharedWords.first()}»"
                }

                candidates.add(
                    SynapseLink(
                        sourceId = a.id,
                        targetId = b.id,
                        sourceTitle = a.title.ifBlank { a.rawText },
                        targetTitle = b.title.ifBlank { b.rawText },
                        reason = reason,
                        strength = rawScore.coerceIn(0.32f, 0.98f),
                        isAiGenerated = false
                    )
                )
            }
        }

        return candidates
            .sortedByDescending { it.strength }
            .take(maxLinks)
    }

    fun findRelatedIdeas(
        target: IdeaItem,
        allIdeas: List<IdeaItem>,
        aiSynapses: List<SynapseLink>,
        limit: Int = 3
    ): List<Pair<IdeaItem, String>> {
        val byId = allIdeas.associateBy { it.id }
        val results = LinkedHashMap<String, Pair<IdeaItem, String>>()

        // Prioritize Gemini-discovered synapses first.
        for (link in aiSynapses) {
            val otherId = when (target.id) {
                link.sourceId -> link.targetId
                link.targetId -> link.sourceId
                else -> null
            } ?: continue
            val other = byId[otherId] ?: continue
            if (other.id != target.id && other.id !in results) {
                results[other.id] = other to link.reason
            }
            if (results.size >= limit) return results.values.toList()
        }

        // Fill remaining slots with instant local token/tag similarity.
        val targetTags = target.tags.map { it.lowercase().trim() }.filter { it.length >= 3 }.toSet()
        val targetWords = extractTokens("${target.title} ${target.aiSummary} ${target.rawText}")
        if (targetTags.isEmpty() && targetWords.isEmpty()) return results.values.toList()

        val localMatches = allIdeas
            .asSequence()
            .filter { it.id != target.id && it.id !in results }
            .mapNotNull { candidate ->
                val cTags = candidate.tags.map { it.lowercase().trim() }.filter { it.length >= 3 }.toSet()
                val cWords = extractTokens("${candidate.title} ${candidate.aiSummary} ${candidate.rawText}")
                val sharedTag = targetTags.intersect(cTags).firstOrNull()
                val sharedWord = targetWords.intersect(cWords).firstOrNull()
                val score = targetTags.intersect(cTags).size * 3 + targetWords.intersect(cWords).size * 2
                if (score <= 0) null
                else {
                    val reason = when {
                        sharedTag != null -> "Etiqueta común #$sharedTag"
                        sharedWord != null -> "Concepto común: «$sharedWord»"
                        else -> "Idea afín"
                    }
                    Triple(score, candidate, reason)
                }
            }
            .sortedByDescending { it.first }
            .take(limit - results.size)

        for ((_, idea, reason) in localMatches) {
            results[idea.id] = idea to reason
        }
        return results.values.toList()
    }

    fun hasRealTags(tags: List<String>): Boolean =
        tags.any { it.trim().isNotEmpty() && !it.trim().equals("offline", ignoreCase = true) }

    fun countUntaggedActive(ideas: List<IdeaItem>): Int =
        ideas.count { !it.completed && !hasRealTags(it.tags) }

    /**
     * Learns the user's most productive 3-hour window from completed idea timestamps.
     * Returns (label, isPeakNow), e.g. ("09–12h", true).
     */
    fun computePeakHourWindow(
        ideas: List<IdeaItem>,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<String, Boolean> {
        val completed = ideas.filter { it.completed && it.completedAt != null }
        if (completed.size < 3) {
            return "Aprendiendo" to false
        }
        val buckets = IntArray(8) // 8 blocks of 3 hours: 0-3, 3-6, 6-9, 9-12, 12-15, 15-18, 18-21, 21-24
        val cal = java.util.Calendar.getInstance()
        for (idea in completed) {
            val ms = idea.completedAt?.toDate()?.time ?: continue
            cal.timeInMillis = ms
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            buckets[(hour / 3).coerceIn(0, 7)]++
        }
        val bestIdx = buckets.indices.maxByOrNull { buckets[it] } ?: 3
        if (buckets[bestIdx] == 0) return "Aprendiendo" to false
        val startH = bestIdx * 3
        val endH = startH + 3
        cal.timeInMillis = nowMillis
        val currentHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val isNow = currentHour in startH until endH
        val label = String.format(java.util.Locale.US, "%02d–%02dh", startH, endH % 24)
        return label to isNow
    }

    /**
     * Detects the strongest batch cluster (2+ pending ideas sharing a topic word or tag)
     * so the user can knock them out in one focused sprint.
     */
    fun detectBatchCluster(ideas: List<IdeaItem>): Triple<String, Int, List<IdeaItem>>? {
        val pending = ideas.filter { !it.completed }
        if (pending.size < 2) return null

        val groups = mutableMapOf<String, MutableList<IdeaItem>>()
        for (idea in pending) {
            val tagKeys = idea.tags
                .map { it.trim().lowercase() }
                .filter { it.length >= 3 && it != "offline" }
                .distinct()
            val keys = if (tagKeys.isNotEmpty()) tagKeys else extractTokens("${idea.title} ${idea.rawText}").take(3)
            for (k in keys) {
                groups.getOrPut(k) { mutableListOf() }.add(idea)
            }
        }
        val best = groups.entries
            .filter { it.value.size >= 2 }
            .maxByOrNull { (_, list) -> list.size * 100 + list.sumOf { it.priorityScore.toInt() } }
            ?: return null
        val totalMin = best.value.sumOf { it.estimatedMinutes.toInt().coerceAtLeast(5) }
        return Triple(best.key, totalMin, best.value)
    }

    fun buildProactiveNudges(
        ideas: List<IdeaItem>,
        projects: List<ProjectCategory>,
        energy: BioEnergyLevel,
        synapses: List<SynapseLink>,
        isPeakNow: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ProactiveNudge> {
        val pending = ideas.filter { !it.completed }
        if (pending.isEmpty()) return emptyList()

        val nudges = mutableListOf<ProactiveNudge>()

        // 1. Overdue rescue nudge
        val overdue = pending
            .filter { it.dueAtMillis > 0L && it.dueAtMillis < nowMillis }
            .sortedWith(compareByDescending<IdeaItem> { it.priorityScore }.thenBy { it.dueAtMillis })
        if (overdue.isNotEmpty()) {
            val first = overdue.first()
            nudges.add(
                ProactiveNudge(
                    id = "nudge_overdue_${first.id}",
                    badge = "Riesgo (${overdue.size})",
                    title = first.title.ifBlank { first.rawText },
                    metric = "Vencida · ~${first.estimatedMinutes}m",
                    actionLabel = "Foco",
                    actionType = com.example.data.model.ProactiveNudgeAction.START_FOCUS,
                    targetIdeaId = first.id,
                    suggestedMinutes = first.estimatedMinutes.toInt().coerceIn(10, 40),
                    isUrgent = true
                )
            )
        }

        // 2. Untagged ideas auto-tagging opportunity (strictly respects already-tagged ideas!)
        val untaggedCount = countUntaggedActive(pending)
        if (untaggedCount >= 2) {
            nudges.add(
                ProactiveNudge(
                    id = "nudge_untagged",
                    badge = "Etiquetas",
                    title = "$untaggedCount ideas sin etiqueta",
                    metric = "Solo asigna a las vacías",
                    actionLabel = "Etiquetar",
                    actionType = com.example.data.model.ProactiveNudgeAction.TAG_UNTAGGED
                )
            )
        }

        // 3. Batch sprint synergy cluster
        val cluster = detectBatchCluster(pending)
        if (cluster != null) {
            val (topic, totalMin, items) = cluster
            val lead = items.maxByOrNull { it.priorityScore } ?: items.first()
            nudges.add(
                ProactiveNudge(
                    id = "nudge_batch_$topic",
                    badge = "Lote (${items.size})",
                    title = "Agrupa «$topic» en un bloque",
                    metric = "~${totalMin.coerceAtMost(90)}m total",
                    actionLabel = "Foco",
                    actionType = com.example.data.model.ProactiveNudgeAction.START_FOCUS,
                    targetIdeaId = lead.id,
                    suggestedMinutes = totalMin.coerceIn(15, 45)
                )
            )
        }

        // 4. Peak-hour deep work or Low-energy quick-win booster
        if (nudges.size < 3) {
            val pick = when {
                energy == BioEnergyLevel.LOW -> pending
                    .filter { it.estimatedMinutes <= 20L }
                    .maxByOrNull { it.priorityScore }
                isPeakNow -> pending
                    .filter { it.estimatedMinutes >= 25L }
                    .maxByOrNull { it.priorityScore }
                else -> pending.maxByOrNull { it.priorityScore }
            }
            if (pick != null && nudges.none { it.targetIdeaId == pick.id }) {
                nudges.add(
                    ProactiveNudge(
                        id = "nudge_momentum_${pick.id}",
                        badge = when {
                            isPeakNow -> "Hora pico"
                            energy == BioEnergyLevel.LOW -> "Victoria rápida"
                            else -> "Impulso"
                        },
                        title = pick.title.ifBlank { pick.rawText },
                        metric = "Prio ${pick.priorityScore} · ~${pick.estimatedMinutes}m",
                        actionLabel = "Iniciar",
                        actionType = com.example.data.model.ProactiveNudgeAction.START_FOCUS,
                        targetIdeaId = pick.id,
                        suggestedMinutes = pick.estimatedMinutes.toInt().coerceIn(10, 45)
                    )
                )
            }
        }

        // 5. Cold project wake-up if slot remains
        if (nudges.size < 3) {
            val weekAgo = nowMillis - 7L * 24L * 60L * 60L * 1000L
            val coldProj = projects.firstOrNull { proj ->
                val projPending = pending.filter { it.projectId == proj.id }
                val latestUpdate = ideas
                    .filter { it.projectId == proj.id }
                    .maxOfOrNull { it.completedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                    ?: 0L
                projPending.isNotEmpty() && latestUpdate in 1L until weekAgo
            }
            if (coldProj != null) {
                val pCount = pending.count { it.projectId == coldProj.id }
                nudges.add(
                    ProactiveNudge(
                        id = "nudge_cold_${coldProj.id}",
                        badge = "Proyecto frío",
                        title = coldProj.name,
                        metric = "$pCount pend. · +7d sin avance",
                        actionLabel = "Abrir",
                        actionType = com.example.data.model.ProactiveNudgeAction.OPEN_PROJECT,
                        targetProjectId = coldProj.id
                    )
                )
            }
        }

        return nudges.take(3)
    }

    fun buildLocalPulse(
        ideas: List<IdeaItem>,
        projects: List<ProjectCategory>,
        energy: BioEnergyLevel
    ): NeuralPulse {
        val pending = ideas.filter { !it.completed }
        val localLinks = computeLocalSynapses(pending, maxLinks = 6)
        val (peakWindow, isPeakNow) = computePeakHourWindow(ideas)
        val untaggedCount = countUntaggedActive(pending)
        val batchCluster = detectBatchCluster(pending)
        val batchHint = batchCluster?.let { (topic, mins, items) ->
            "${items.size}× «$topic» · ${mins}m"
        }.orEmpty()
        val nudges = buildProactiveNudges(
            ideas = ideas,
            projects = projects,
            energy = energy,
            synapses = localLinks,
            isPeakNow = isPeakNow
        )

        val recommended = when (energy) {
            BioEnergyLevel.LOW -> pending
                .sortedWith(compareBy<IdeaItem> { it.estimatedMinutes }.thenByDescending { it.priorityScore })
                .firstOrNull()
            BioEnergyLevel.HIGH -> pending
                .sortedWith(compareByDescending<IdeaItem> { it.priorityScore }.thenByDescending { it.estimatedMinutes })
                .firstOrNull()
            BioEnergyLevel.BALANCED -> pending
                .sortedWith(
                    compareByDescending<IdeaItem> {
                        val fits = if (it.estimatedMinutes <= energy.idealMaxMinutes) 20 else 0
                        it.priorityScore.toInt() + fits
                    }
                )
                .firstOrNull()
        }

        val unassignedCount = pending.count { it.projectId.isBlank() }
        val activeProjects = projects.count { p -> pending.any { it.projectId == p.id } }

        val headline = when {
            pending.isEmpty() -> "Red despejada y en calma"
            isPeakNow && recommended != null -> "En tu hora pico ($peakWindow)"
            energy == BioEnergyLevel.HIGH && recommended != null -> "Ventana óptima de enfoque profundo"
            energy == BioEnergyLevel.LOW -> "Modo ligero: pasos cortos sin fricción"
            localLinks.isNotEmpty() -> "${localLinks.size} conexiones activas en tu red"
            else -> "$activeProjects proyectos con pulso activo"
        }

        val insight = when {
            pending.isEmpty() -> "Captura una idea o pulsa Sync cuando tengas nuevas tareas."
            batchCluster != null -> "Agrupa ${batchCluster.third.size} ideas de «${batchCluster.first}» (~${batchCluster.second}m)."
            unassignedCount >= 2 -> "$unassignedCount ideas sin categoría listas para organizar."
            localLinks.isNotEmpty() -> "Afinidad entre «${localLinks.first().sourceTitle}» y «${localLinks.first().targetTitle}»."
            recommended != null -> "Para energía ${energy.labelEs.lowercase()}, avanza «${recommended.title}» (~${recommended.estimatedMinutes}m)."
            else -> "Pulsa Sync para que Gemini detecte conexiones ocultas."
        }

        val suggestedMinutes = when (energy) {
            BioEnergyLevel.LOW -> (recommended?.estimatedMinutes?.toInt() ?: 10).coerceIn(5, 15)
            BioEnergyLevel.BALANCED -> (recommended?.estimatedMinutes?.toInt() ?: 25).coerceIn(15, 35)
            BioEnergyLevel.HIGH -> (recommended?.estimatedMinutes?.toInt() ?: 45).coerceIn(25, 60)
        }

        return NeuralPulse(
            headline = headline,
            insight = insight,
            recommendedIdeaId = recommended?.id.orEmpty(),
            recommendedIdeaTitle = recommended?.title.orEmpty(),
            suggestedEnergy = energy,
            suggestedFocusMinutes = suggestedMinutes,
            synapseLinks = localLinks,
            generatedAtMillis = System.currentTimeMillis(),
            isAiGenerated = false,
            peakHourWindow = peakWindow,
            isPeakHourNow = isPeakNow,
            untaggedCount = untaggedCount,
            batchHint = batchHint,
            proactiveNudges = nudges
        )
    }

    /**
     * Maps a list of projects and inbox items into a compact list of priority signals
     * so we never overflow Gemini prompts.
     */
    fun summarizeForPrompt(ideas: List<IdeaItem>): String {
        val active = ideas.filter { !it.completed }
            .sortedWith(
                compareByDescending<IdeaItem> { it.priority == PriorityLevel.URGENT }
                    .thenByDescending { it.priorityScore }
            )
            .take(18)
        if (active.isEmpty()) return "Sin ideas activas."
        return active.joinToString("\n") { idea ->
            val area = idea.projectName.ifBlank { "Bandeja sin categoría" }
            val tagPart = if (idea.tags.isNotEmpty()) " tags=${idea.tags.joinToString(",")}" else " tags=SIN_ETIQUETA"
            "- id=\"${idea.id}\" | área=\"$area\" | título=\"${idea.title.take(1200)}\" | prio=${idea.priorityScore} | est=${idea.estimatedMinutes}m$tagPart"
        }
    }
}

class BioneuralCacheStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadEnergyLevel(): BioEnergyLevel =
        BioEnergyLevel.fromRaw(prefs.getString(KEY_ENERGY, BioEnergyLevel.BALANCED.raw))

    fun saveEnergyLevel(level: BioEnergyLevel) {
        prefs.edit().putString(KEY_ENERGY, level.raw).apply()
    }

    fun loadCachedPulse(): NeuralPulse? {
        val raw = prefs.getString(KEY_PULSE_JSON, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val linksArr = obj.optJSONArray("synapseLinks") ?: JSONArray()
            val links = buildList {
                for (i in 0 until minOf(linksArr.length(), 8)) {
                    val item = linksArr.optJSONObject(i) ?: continue
                    val src = item.optString("sourceId")
                    val tgt = item.optString("targetId")
                    if (src.isBlank() || tgt.isBlank()) continue
                    add(
                        SynapseLink(
                            sourceId = src,
                            targetId = tgt,
                            sourceTitle = item.optString("sourceTitle"),
                            targetTitle = item.optString("targetTitle"),
                            reason = item.optString("reason"),
                            strength = item.optDouble("strength", 0.6).toFloat().coerceIn(0.25f, 1f),
                            isAiGenerated = item.optBoolean("isAiGenerated", true)
                        )
                    )
                }
            }
            NeuralPulse(
                headline = obj.optString("headline"),
                insight = obj.optString("insight"),
                recommendedIdeaId = obj.optString("recommendedIdeaId"),
                recommendedIdeaTitle = obj.optString("recommendedIdeaTitle"),
                suggestedEnergy = BioEnergyLevel.fromRaw(obj.optString("suggestedEnergy")),
                suggestedFocusMinutes = obj.optInt("suggestedFocusMinutes", 25).coerceIn(5, 90),
                synapseLinks = links,
                generatedAtMillis = obj.optLong("generatedAtMillis", 0L),
                isAiGenerated = obj.optBoolean("isAiGenerated", true)
            ).takeIf { it.headline.isNotBlank() }
        }.getOrNull()
    }

    fun savePulse(pulse: NeuralPulse) {
        val linksArr = JSONArray()
        pulse.synapseLinks.take(8).forEach { link ->
            linksArr.put(
                JSONObject()
                    .put("sourceId", link.sourceId)
                    .put("targetId", link.targetId)
                    .put("sourceTitle", link.sourceTitle.take(1200))
                    .put("targetTitle", link.targetTitle.take(1200))
                    .put("reason", link.reason.take(120))
                    .put("strength", link.strength.toDouble())
                    .put("isAiGenerated", link.isAiGenerated)
            )
        }
        val root = JSONObject()
            .put("headline", pulse.headline.take(90))
            .put("insight", pulse.insight.take(260))
            .put("recommendedIdeaId", pulse.recommendedIdeaId)
            .put("recommendedIdeaTitle", pulse.recommendedIdeaTitle.take(1200))
            .put("suggestedEnergy", pulse.suggestedEnergy.raw)
            .put("suggestedFocusMinutes", pulse.suggestedFocusMinutes)
            .put("synapseLinks", linksArr)
            .put("generatedAtMillis", pulse.generatedAtMillis)
            .put("isAiGenerated", pulse.isAiGenerated)
        prefs.edit().putString(KEY_PULSE_JSON, root.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "fluid_os_bioneural_cache"
        private const val KEY_ENERGY = "bio_energy_level"
        private const val KEY_PULSE_JSON = "last_neural_pulse_json"
    }
}
