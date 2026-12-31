package com.example.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.network.SharedHttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AppUpdateRelease(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long
)

sealed interface AppUpdateCheckResult {
    data class UpdateAvailable(val release: AppUpdateRelease) : AppUpdateCheckResult
    data object UpToDate : AppUpdateCheckResult
    data class Failure(val message: String) : AppUpdateCheckResult
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val checkedAtMillis: Long) : AppUpdateState
    data class Available(val release: AppUpdateRelease) : AppUpdateState
    data class Downloading(
        val release: AppUpdateRelease,
        val bytesRead: Long,
        val totalBytes: Long
    ) : AppUpdateState
    data class NeedsPermission(
        val release: AppUpdateRelease,
        val apkFile: File
    ) : AppUpdateState
    data class ReadyToInstall(
        val release: AppUpdateRelease,
        val apkFile: File
    ) : AppUpdateState
    data class Error(
        val message: String,
        val release: AppUpdateRelease? = null
    ) : AppUpdateState
}

class AppUpdateManager(
    private val context: Context,
    private val repoSlug: String = DEFAULT_GITHUB_REPO,
    private val client: OkHttpClient = defaultHttpClient()
) {
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    val updatesDir: File
        get() = File(context.cacheDir, UPDATES_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun shouldAutoCheck(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isRunningInRobolectric()) return false
        val last = prefs.getLong(KEY_LAST_CHECK_MILLIS, 0L)
        return (nowMillis - last) >= CHECK_COOLDOWN_MS || last == 0L
    }

    fun recordCheckTimestamp(nowMillis: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_CHECK_MILLIS, nowMillis).apply()
    }

    fun latestReleaseApiUrl(): String =
        "https://api.github.com/repos/$repoSlug/releases/latest"

    suspend fun checkForUpdate(
        force: Boolean = false,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        if (!force && !shouldAutoCheck()) {
            return@withContext AppUpdateCheckResult.UpToDate
        }
        val url = latestReleaseApiUrl()
        if (!isAllowedGitHubUrl(url)) {
            return@withContext AppUpdateCheckResult.Failure("URL de actualización no permitida.")
        }
        recordCheckTimestamp()
        try {
            val response = executeWithValidatedRedirects(
                initialUrl = url,
                acceptHeader = "application/vnd.github+json",
                isCancelled = { false }
            )
            response.use { resp ->
                if (resp.code == 404) {
                    return@withContext AppUpdateCheckResult.Failure(
                        "No se encontró ninguna release publicada en $repoSlug."
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext AppUpdateCheckResult.Failure(
                        "Error al consultar GitHub (HTTP ${resp.code})."
                    )
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext AppUpdateCheckResult.Failure("Respuesta vacía de GitHub.")
                }
                val parsed = parseLatestReleaseJson(body, currentVersion)
                if (parsed != null) {
                    AppUpdateCheckResult.UpdateAvailable(parsed)
                } else {
                    AppUpdateCheckResult.UpToDate
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (se: SecurityException) {
            AppUpdateCheckResult.Failure(se.message ?: "URL de actualización bloqueada por seguridad.")
        } catch (ioe: IOException) {
            AppUpdateCheckResult.Failure("Sin conexión con GitHub. Intenta de nuevo.")
        } catch (e: Exception) {
            AppUpdateCheckResult.Failure("No se pudo verificar actualizaciones.")
        }
    }

    suspend fun downloadApk(
        release: AppUpdateRelease,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean
    ): File = withContext(Dispatchers.IO) {
        if (!isAllowedGitHubUrl(release.apkDownloadUrl)) {
            throw SecurityException("URL de descarga no permitida.")
        }

        val dir = updatesDir
        clearOldUpdateFiles(dir)

        val finalFile = resolveSafeDestinationFile(dir, release.apkFileName)
        val tempFile = resolveSafeDestinationFile(dir, "${finalFile.name}.tmp")

        val response = executeWithValidatedRedirects(
            initialUrl = release.apkDownloadUrl,
            acceptHeader = "application/octet-stream",
            isCancelled = isCancelled
        )

        var succeeded = false
        try {
            response.use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("Descarga fallida (HTTP ${resp.code}).")
                }
                val body = resp.body ?: throw IOException("El archivo APK está vacío.")
                val declaredLength = body.contentLength()
                val expectedTotal = if (declaredLength > 0L) declaredLength else release.apkSizeBytes
                if (expectedTotal > MAX_APK_BYTES) {
                    throw SecurityException("El APK excede el tamaño máximo permitido.")
                }

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var totalRead = 0L
                        var lastReportMillis = 0L

                        while (true) {
                            if (isCancelled()) {
                                throw CancellationException("Descarga cancelada")
                            }
                            val count = input.read(buffer)
                            if (count == -1) break
                            totalRead += count
                            if (totalRead > MAX_APK_BYTES) {
                                throw SecurityException("El APK excede el tamaño máximo permitido.")
                            }
                            output.write(buffer, 0, count)

                            val now = System.currentTimeMillis()
                            if (now - lastReportMillis >= 80L || (expectedTotal > 0L && totalRead >= expectedTotal)) {
                                lastReportMillis = now
                                onProgress(totalRead, expectedTotal)
                            }
                        }
                        output.flush()
                        if (totalRead == 0L) {
                            throw IOException("La descarga devolvió 0 bytes.")
                        }
                        onProgress(totalRead, if (expectedTotal > 0L) expectedTotal else totalRead)
                    }
                }
            }

            if (isCancelled()) {
                throw CancellationException("Descarga cancelada")
            }

            if (finalFile.exists()) {
                finalFile.delete()
            }
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            succeeded = true
            finalFile
        } finally {
            if (!succeeded) {
                runCatching { tempFile.delete() }
                runCatching { finalFile.delete() }
            }
        }
    }

    private fun executeWithValidatedRedirects(
        initialUrl: String,
        acceptHeader: String,
        isCancelled: () -> Boolean
    ): Response {
        var currentUrl = initialUrl
        var redirects = 0

        while (true) {
            if (isCancelled()) {
                throw CancellationException("Operación cancelada")
            }
            if (!isAllowedGitHubUrl(currentUrl)) {
                throw SecurityException("Dominio o protocolo no permitido: solo HTTPS oficial de GitHub.")
            }
            val parsedCurrent = currentUrl.toHttpUrlOrNull()
                ?: throw SecurityException("URL de actualización inválida.")

            val request = Request.Builder()
                .url(parsedCurrent)
                .header("Accept", acceptHeader)
                .header("User-Agent", "FluidOS-Android/${BuildConfig.VERSION_NAME}")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val code = response.code
            val isRedirect = code == 301 || code == 302 || code == 303 || code == 307 || code == 308
            if (!isRedirect) {
                return response
            }

            val locationHeader = response.header("Location")
            response.close()

            if (locationHeader.isNullOrBlank()) {
                throw IOException("Redirección sin destino válido.")
            }
            redirects++
            if (redirects > MAX_REDIRECTS) {
                throw SecurityException("Demasiadas redirecciones al conectar con GitHub.")
            }

            val resolvedNext = parsedCurrent.resolve(locationHeader)
                ?: throw SecurityException("Redirección inválida.")
            val nextUrlString = resolvedNext.toString()
            if (!isAllowedGitHubUrl(nextUrlString)) {
                throw SecurityException("Redirección bloqueada hacia un dominio no autorizado.")
            }
            currentUrl = nextUrlString
        }
    }

    fun clearOldUpdateFiles(dir: File = updatesDir) {
        if (!dir.exists()) return
        val children = dir.listFiles() ?: return
        for (file in children) {
            if (file.isFile && (file.name.endsWith(".apk", ignoreCase = true) || file.name.endsWith(".tmp", ignoreCase = true))) {
                runCatching { file.delete() }
            }
        }
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownAppSourcesSettings(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } else {
                true
            }
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        return try {
            val safeDirCanonical = updatesDir.canonicalPath + File.separator
            val fileCanonical = apkFile.canonicalPath
            if (!apkFile.exists() || !fileCanonical.startsWith(safeDirCanonical)) {
                return false
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openReleasePage(htmlUrl: String): Boolean {
        if (!isAllowedGitHubReleasePageUrl(htmlUrl)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(htmlUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val DEFAULT_GITHUB_REPO = "nanowrg/Fluid-Os"
        const val CHECK_COOLDOWN_MS = 30L * 60_000L
        const val MAX_REDIRECTS = 5
        const val MAX_APK_BYTES = 250L * 1024L * 1024L
        const val UPDATES_DIR_NAME = "updates"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        private const val PREFS_NAME = "fluid_app_updater_prefs"
        private const val KEY_LAST_CHECK_MILLIS = "last_check_millis"
        private const val DEFAULT_APK_FILE_NAME = "FluidOS-update.apk"
        private const val MAX_FILE_NAME_LENGTH = 100

        val ALLOWED_GITHUB_HOSTS: Set<String> = setOf(
            "github.com",
            "api.github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com"
        )

        private val VERSION_REGEX = Regex("^([0-9]+(?:\\.[0-9]+)*)$")

        fun defaultHttpClient(): OkHttpClient {
            return SharedHttpClient.client.newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build()
        }

        fun isRunningInRobolectric(): Boolean {
            return Build.FINGERPRINT.equals("robolectric", ignoreCase = true) ||
                Build.HARDWARE.contains("robolectric", ignoreCase = true) ||
                Build.MODEL.contains("robolectric", ignoreCase = true) ||
                System.getProperty("robolectric.offline") != null
        }

        fun isAllowedGitHubUrl(rawUrl: String): Boolean {
            if (rawUrl.isBlank()) return false
            if (rawUrl.any { it.isWhitespace() || it.code < 0x20 }) return false
            val uri = try {
                URI(rawUrl)
            } catch (_: Exception) {
                return false
            }
            val okUrl = rawUrl.toHttpUrlOrNull() ?: return false

            val uriScheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
            if (uriScheme != "https" || okUrl.scheme != "https") return false
            if (uri.rawUserInfo != null || okUrl.username.isNotEmpty() || okUrl.password.isNotEmpty()) return false

            val uriHost = uri.host?.lowercase(Locale.ROOT) ?: return false
            val okHost = okUrl.host.lowercase(Locale.ROOT)
            if (uriHost != okHost) return false
            if (uriHost !in ALLOWED_GITHUB_HOSTS) return false

            if (uri.port != -1 && uri.port != 443) return false
            if (okUrl.port != 443) return false

            return true
        }

        fun isAllowedGitHubReleasePageUrl(rawUrl: String): Boolean {
            if (!isAllowedGitHubUrl(rawUrl)) return false
            val okUrl = rawUrl.toHttpUrlOrNull() ?: return false
            return okUrl.host.lowercase(Locale.ROOT) == "github.com" &&
                okUrl.encodedPath.startsWith("/")
        }

        fun normalizeVersionTag(rawVersion: String): String {
            var trimmed = rawVersion.trim()
            if (trimmed.startsWith("v", ignoreCase = true)) {
                trimmed = trimmed.substring(1)
            }
            trimmed = trimmed.substringBefore("-").substringBefore("+").trim()
            return trimmed
        }

        fun parseVersionSegments(rawVersion: String): List<Int>? {
            val normalized = normalizeVersionTag(rawVersion)
            if (!VERSION_REGEX.matches(normalized)) return null
            return try {
                normalized.split(".").map { it.toInt() }
            } catch (_: NumberFormatException) {
                null
            }
        }

        fun compareVersions(remoteTag: String, currentVersion: String): Int? {
            val remoteParts = parseVersionSegments(remoteTag) ?: return null
            val currentParts = parseVersionSegments(currentVersion) ?: return null
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r.compareTo(c)
            }
            return 0
        }

        fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val cmp = compareVersions(remoteTag, currentVersion) ?: return false
            return cmp > 0
        }

        fun sanitizeApkFileName(rawName: String): String {
            val base = rawName
                .trim()
                .substringAfterLast('/')
                .substringAfterLast('\\')
            if (base.isBlank() || base.equals(".apk", ignoreCase = true)) {
                return DEFAULT_APK_FILE_NAME
            }
            val cleaned = base
                .replace(Regex("[\\u0000-\\u001F\\u007F]"), "")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .replace(Regex("\\.{2,}"), ".")
                .trimStart('.', '_')
                .trim()

            if (cleaned.isBlank() || cleaned.equals(".apk", ignoreCase = true)) {
                return DEFAULT_APK_FILE_NAME
            }

            val withoutExt = if (cleaned.endsWith(".apk", ignoreCase = true)) {
                cleaned.dropLast(4).trimEnd('.', '_')
            } else {
                cleaned.trimEnd('.', '_')
            }

            if (withoutExt.isBlank()) {
                return DEFAULT_APK_FILE_NAME
            }

            val maxStemLen = MAX_FILE_NAME_LENGTH - 4
            val clampedStem = if (withoutExt.length > maxStemLen) {
                withoutExt.take(maxStemLen).trimEnd('.', '_')
            } else {
                withoutExt
            }
            return if (clampedStem.isBlank()) DEFAULT_APK_FILE_NAME else "$clampedStem.apk"
        }

        fun resolveSafeDestinationFile(updatesDir: File, rawFileName: String): File {
            val safeName = sanitizeApkFileName(rawFileName)
            val destination = File(updatesDir, safeName)
            val allowedPrefix = updatesDir.canonicalPath + File.separator
            if (!destination.canonicalPath.startsWith(allowedPrefix)) {
                throw SecurityException("Nombre de archivo APK inválido.")
            }
            return destination
        }

        fun parseLatestReleaseJson(
            jsonBody: String,
            currentVersion: String
        ): AppUpdateRelease? {
            val root = try {
                JSONObject(jsonBody)
            } catch (_: Exception) {
                return null
            }

            if (root.optBoolean("draft", false)) return null
            if (root.optBoolean("prerelease", false)) return null

            val tagName = root.optString("tag_name", "").trim()
            if (tagName.isBlank()) return null
            if (!isNewerVersion(tagName, currentVersion)) return null

            val assets = root.optJSONArray("assets") ?: return null
            var fallbackApk: Triple<String, String, Long>? = null
            var preferredApk: Triple<String, String, Long>? = null

            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "").trim()
                if (!assetName.endsWith(".apk", ignoreCase = true)) continue
                val assetState = asset.optString("state", "uploaded")
                if (assetState.equals("starter", ignoreCase = true)) continue

                val downloadUrl = asset.optString("browser_download_url", "").trim()
                if (!isAllowedGitHubUrl(downloadUrl)) continue

                val sizeBytes = asset.optLong("size", 0L).coerceAtLeast(0L)
                val safeName = sanitizeApkFileName(assetName)
                val candidate = Triple(downloadUrl, safeName, sizeBytes)

                if (fallbackApk == null) {
                    fallbackApk = candidate
                }
                if (preferredApk == null && !assetName.contains("debug", ignoreCase = true)) {
                    preferredApk = candidate
                }
            }

            val chosenApk = preferredApk ?: fallbackApk ?: return null
            val rawHtmlUrl = root.optString("html_url", "").trim()
            val safeHtmlUrl = if (isAllowedGitHubReleasePageUrl(rawHtmlUrl)) rawHtmlUrl else ""

            val title = root.optString("name", "").trim().ifBlank { "Fluid OS $tagName" }
            val body = root.optString("body", "").trim()

            return AppUpdateRelease(
                tagName = tagName,
                versionName = normalizeVersionTag(tagName),
                title = title,
                releaseNotes = body,
                htmlUrl = safeHtmlUrl,
                apkDownloadUrl = chosenApk.first,
                apkFileName = chosenApk.second,
                apkSizeBytes = chosenApk.third
            )
        }

        fun formatMb(bytes: Long): String {
            if (bytes <= 0L) return "Tamaño desconocido"
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            return String.format(Locale.US, "%.1f MB", mb)
        }
    }
}
