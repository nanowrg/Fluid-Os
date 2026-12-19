package com.example.data.attachments

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import com.example.data.model.AttachmentKind
import com.example.data.model.IdeaAttachment
import com.example.data.model.resolveAttachmentKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

data class AttachmentImportSummary(
    val added: Int,
    val skippedTooLarge: Int,
    val failed: Int
)

/**
 * Private on-device attachment vault stored in app filesDir and indexed in MODE_PRIVATE
 * SharedPreferences. Works fully offline, requires zero storage permissions (uses SAF/Photo Picker
 * URIs), enforces canonical path confinement, and keeps Firestore rules untouched.
 */
class IdeaAttachmentStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val baseDir: File by lazy {
        File(appContext.filesDir, ATTACHMENTS_DIR).apply { mkdirs() }.canonicalFile
    }
    private val mutex = Mutex()

    private val _attachmentsByIdea = MutableStateFlow(loadIndex())
    val attachmentsByIdea: StateFlow<Map<String, List<IdeaAttachment>>> = _attachmentsByIdea.asStateFlow()

    fun getAttachments(ideaId: String): List<IdeaAttachment> =
        _attachmentsByIdea.value[ideaId].orEmpty()

    fun resolveFile(attachment: IdeaAttachment): File? {
        if (attachment.localFileName.isBlank()) return null
        // Strictly reject any path separators or parent references.
        if (attachment.localFileName.contains('/') ||
            attachment.localFileName.contains('\\') ||
            attachment.localFileName.contains("..")
        ) {
            return null
        }
        return runCatching {
            val candidate = File(baseDir, attachment.localFileName).canonicalFile
            val boundary = baseDir.path + File.separator
            if (candidate.path.startsWith(boundary) && candidate.isFile) candidate else null
        }.getOrNull()
    }

    suspend fun importFromUris(ideaId: String, uris: List<Uri>): AttachmentImportSummary =
        withContext(Dispatchers.IO) {
            if (ideaId.isBlank() || uris.isEmpty()) {
                return@withContext AttachmentImportSummary(0, 0, 0)
            }
            var added = 0
            var skippedLarge = 0
            var failed = 0

            mutex.withLock {
                val currentMap = _attachmentsByIdea.value.toMutableMap()
                val existing = currentMap[ideaId].orEmpty().toMutableList()

                for (uri in uris) {
                    if (existing.size >= MAX_ATTACHMENTS_PER_IDEA) {
                        failed++
                        continue
                    }
                    val copied = copyUriToPrivateStorage(ideaId, uri)
                    when (copied) {
                        is CopyResult.Success -> {
                            existing.add(copied.attachment)
                            added++
                        }
                        CopyResult.TooLarge -> skippedLarge++
                        CopyResult.Failed -> failed++
                    }
                }

                if (added > 0) {
                    currentMap[ideaId] = existing
                    saveIndex(currentMap)
                    _attachmentsByIdea.value = currentMap
                }
            }

            AttachmentImportSummary(added = added, skippedTooLarge = skippedLarge, failed = failed)
        }

    suspend fun removeAttachment(ideaId: String, attachmentId: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val currentMap = _attachmentsByIdea.value.toMutableMap()
            val list = currentMap[ideaId].orEmpty()
            val target = list.firstOrNull { it.id == attachmentId } ?: return@withLock
            val remaining = list.filterNot { it.id == attachmentId }
            if (remaining.isEmpty()) {
                currentMap.remove(ideaId)
            } else {
                currentMap[ideaId] = remaining
            }
            saveIndex(currentMap)
            _attachmentsByIdea.value = currentMap
            resolveFile(target)?.let { runCatching { it.delete() } }
        }
    }

    suspend fun rebindIdeaId(oldIdeaId: String, newIdeaId: String) = withContext(Dispatchers.IO) {
        if (oldIdeaId.isBlank() || newIdeaId.isBlank() || oldIdeaId == newIdeaId) return@withContext
        mutex.withLock {
            val currentMap = _attachmentsByIdea.value.toMutableMap()
            val list = currentMap.remove(oldIdeaId) ?: return@withLock
            val moved = list.map { it.copy(ideaId = newIdeaId) }
            val merged = (currentMap[newIdeaId].orEmpty() + moved).distinctBy { it.id }
            currentMap[newIdeaId] = merged
            saveIndex(currentMap)
            _attachmentsByIdea.value = currentMap
        }
    }

    fun inspectUriDisplayName(uri: Uri): String {
        val raw = queryDisplayName(uri)
        return sanitizeDisplayName(raw.ifBlank { uri.lastPathSegment?.substringAfterLast('/').orEmpty() })
    }

    private sealed interface CopyResult {
        data class Success(val attachment: IdeaAttachment) : CopyResult
        data object TooLarge : CopyResult
        data object Failed : CopyResult
    }

    private fun copyUriToPrivateStorage(ideaId: String, uri: Uri): CopyResult {
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "content" && scheme != "file") {
            return CopyResult.Failed
        }

        val resolver = appContext.contentResolver
        val rawDisplayName = queryDisplayName(uri)
            .ifBlank { uri.lastPathSegment?.substringAfterLast('/').orEmpty() }
        val displayName = sanitizeDisplayName(rawDisplayName)
        val reportedMime = runCatching { resolver.getType(uri).orEmpty() }.getOrDefault("")
        val extension = resolveSafeExtension(displayName, reportedMime)
        val effectiveMime = reportedMime.ifBlank {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension).orEmpty()
                .ifBlank { "application/octet-stream" }
        }
        val kind = resolveAttachmentKind(effectiveMime, extension)
        val reportedSize = querySizeBytes(uri)
        if (reportedSize > MAX_FILE_BYTES) {
            return CopyResult.TooLarge
        }

        val id = UUID.randomUUID().toString()
        val safeLocalName = if (extension.isNotBlank()) "$id.$extension" else id
        val finalFile = File(baseDir, safeLocalName).canonicalFile
        val tempFile = File(baseDir, "$safeLocalName.tmp").canonicalFile
        val boundary = baseDir.path + File.separator
        if (!finalFile.path.startsWith(boundary) || !tempFile.path.startsWith(boundary)) {
            return CopyResult.Failed
        }

        var totalBytes = 0L
        return try {
            val input = resolver.openInputStream(uri) ?: return CopyResult.Failed
            input.use { src ->
                FileOutputStream(tempFile).use { dst ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = src.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_FILE_BYTES) {
                            tempFile.delete()
                            return CopyResult.TooLarge
                        }
                        dst.write(buffer, 0, read)
                    }
                    dst.flush()
                }
            }
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            CopyResult.Success(
                IdeaAttachment(
                    id = id,
                    ideaId = ideaId,
                    displayName = displayName,
                    mimeType = effectiveMime,
                    extension = extension,
                    kind = kind,
                    localFileName = safeLocalName,
                    sizeBytes = totalBytes,
                    addedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed copying attachment: ${e.javaClass.simpleName}")
            runCatching { tempFile.delete() }
            runCatching { finalFile.delete() }
            CopyResult.Failed
        }
    }

    private fun queryDisplayName(uri: Uri): String = runCatching {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx).orEmpty() else ""
                } else ""
            }.orEmpty()
    }.getOrDefault("")

    private fun querySizeBytes(uri: Uri): Long = runCatching {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
                } else -1L
            } ?: -1L
    }.getOrDefault(-1L)

    private fun sanitizeDisplayName(raw: String): String {
        val cleaned = raw
            .replace('\\', '_')
            .replace('/', '_')
            .filter { it.code >= 32 && it.code != 127 }
            .trim()
            .take(100)
        return cleaned.ifBlank { "archivo_adjunto" }
    }

    private fun resolveSafeExtension(displayName: String, mimeType: String): String {
        val fromName = displayName.substringAfterLast('.', "")
            .lowercase(Locale.ROOT)
            .filter { it.isLetterOrDigit() }
            .take(12)
        if (fromName.isNotEmpty() && displayName.contains('.')) return fromName
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(
            mimeType.lowercase(Locale.ROOT).substringBefore(';').trim()
        ).orEmpty().lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }.take(12)
        return fromMime
    }

    private fun loadIndex(): Map<String, List<IdeaAttachment>> {
        val raw = prefs.getString(KEY_INDEX_JSON, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, List<IdeaAttachment>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val ideaId = keys.next()
                val arr = root.optJSONArray(ideaId) ?: continue
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val localName = obj.optString("localFileName")
                        if (localName.isBlank()) continue
                        val ext = obj.optString("extension")
                        val mime = obj.optString("mimeType", "application/octet-stream")
                        val kindRaw = obj.optString("kind")
                        val kind = AttachmentKind.entries.firstOrNull { it.name == kindRaw }
                            ?: resolveAttachmentKind(mime, ext)
                        add(
                            IdeaAttachment(
                                id = obj.optString("id"),
                                ideaId = ideaId,
                                displayName = obj.optString("displayName", "archivo"),
                                mimeType = mime,
                                extension = ext,
                                kind = kind,
                                localFileName = localName,
                                sizeBytes = obj.optLong("sizeBytes", 0L),
                                addedAtMillis = obj.optLong("addedAtMillis", 0L)
                            )
                        )
                    }
                }
                if (items.isNotEmpty()) {
                    result[ideaId] = items
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun saveIndex(map: Map<String, List<IdeaAttachment>>) {
        val root = JSONObject()
        for ((ideaId, list) in map) {
            if (list.isEmpty()) continue
            val arr = JSONArray()
            list.forEach { item ->
                arr.put(
                    JSONObject()
                        .put("id", item.id)
                        .put("displayName", item.displayName)
                        .put("mimeType", item.mimeType)
                        .put("extension", item.extension)
                        .put("kind", item.kind.name)
                        .put("localFileName", item.localFileName)
                        .put("sizeBytes", item.sizeBytes)
                        .put("addedAtMillis", item.addedAtMillis)
                )
            }
            root.put(ideaId, arr)
        }
        prefs.edit().putString(KEY_INDEX_JSON, root.toString()).apply()
    }

    companion object {
        private const val TAG = "IdeaAttachmentStore"
        private const val PREFS_NAME = "fluid_os_attachments"
        private const val KEY_INDEX_JSON = "attachments_index_v1"
        private const val ATTACHMENTS_DIR = "idea_attachments"
        private const val MAX_FILE_BYTES = 50L * 1024L * 1024L
        private const val MAX_ATTACHMENTS_PER_IDEA = 15
    }
}
