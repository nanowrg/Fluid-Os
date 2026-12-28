package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.update.AppUpdateCheckResult
import com.example.update.AppUpdateManager
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateManagerTest {

    @Test
    fun versionComparison_handlesNumericOrderingCorrectly() {
        assertTrue(AppUpdateManager.isNewerVersion("v1.10.0", "1.2.0"))
        assertTrue(AppUpdateManager.isNewerVersion("v1.0.1", "1.0"))
        assertTrue(AppUpdateManager.isNewerVersion("2.0.0", "v1.9.9"))
        assertTrue(AppUpdateManager.isNewerVersion("V1.2.3", "1.2.2"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.0", "1.0"))
        assertFalse(AppUpdateManager.isNewerVersion("1.2.0", "v1.2.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.1.9", "1.2.0"))
        assertFalse(AppUpdateManager.isNewerVersion("invalid-tag", "1.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.2.0", "bad"))
        assertEquals(0, AppUpdateManager.compareVersions("v1.0.0+build12", "1.0"))
    }

    @Test
    fun urlValidation_allowsOnlyHttpsOfficialGitHubHosts() {
        assertTrue(AppUpdateManager.isAllowedGitHubUrl("https://github.com/nanowrg/Fluid-Os/releases/download/v1.1.0/app.apk"))
        assertTrue(AppUpdateManager.isAllowedGitHubUrl("https://api.github.com/repos/nanowrg/Fluid-Os/releases/latest"))
        assertTrue(AppUpdateManager.isAllowedGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset-123/app.apk"))
        assertTrue(AppUpdateManager.isAllowedGitHubUrl("https://release-assets.githubusercontent.com/file.apk"))
        assertTrue(AppUpdateManager.isAllowedGitHubUrl("https://github-releases.githubusercontent.com/file.apk"))
        assertTrue(AppUpdateManager.isAllowedGitHubUrl("https://github.com:443/nanowrg/Fluid-Os/releases/latest"))

        assertFalse(AppUpdateManager.isAllowedGitHubUrl("http://github.com/nanowrg/Fluid-Os/releases/latest"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("http://api.github.com/repos/nanowrg/Fluid-Os/releases/latest"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("https://github.com.evil.com/app.apk"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("https://evilgithub.com/app.apk"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("https://user:pass@github.com/nanowrg/Fluid-Os/app.apk"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("https://github.com:8443/app.apk"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("https://localhost/app.apk"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("https://example.com/app.apk"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl(""))
    }

    @Test
    fun releasePageUrlValidation_requiresGitHubComHttps() {
        assertTrue(AppUpdateManager.isAllowedGitHubReleasePageUrl("https://github.com/nanowrg/Fluid-Os/releases/tag/v1.2.0"))
        assertFalse(AppUpdateManager.isAllowedGitHubReleasePageUrl("https://api.github.com/repos/nanowrg/Fluid-Os/releases/latest"))
        assertFalse(AppUpdateManager.isAllowedGitHubReleasePageUrl("http://github.com/nanowrg/Fluid-Os/releases/tag/v1.2.0"))
    }

    @Test
    fun sanitizeApkFileName_preventsTraversalAndNormalizes() {
        assertEquals("evil.apk", AppUpdateManager.sanitizeApkFileName("../../evil.apk"))
        assertEquals("app.apk", AppUpdateManager.sanitizeApkFileName("dir/sub\\app?.apk"))
        assertEquals("FluidOS-v2.0.0.apk", AppUpdateManager.sanitizeApkFileName("FluidOS-v2.0.0"))
        assertEquals("FluidOS-v1.5.0.apk", AppUpdateManager.sanitizeApkFileName("  FluidOS-v1.5.0.apk  "))
        assertEquals("FluidOS-update.apk", AppUpdateManager.sanitizeApkFileName(""))
        assertEquals("FluidOS-update.apk", AppUpdateManager.sanitizeApkFileName("..."))
        assertEquals("FluidOS-update.apk", AppUpdateManager.sanitizeApkFileName("/.apk"))

        val longName = "A".repeat(140) + ".apk"
        val sanitized = AppUpdateManager.sanitizeApkFileName(longName)
        assertTrue(sanitized.endsWith(".apk"))
        assertTrue(sanitized.length <= 100)
    }

    @Test
    fun resolveSafeDestinationFile_staysInsideUpdatesDir() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val resolved = AppUpdateManager.resolveSafeDestinationFile(updatesDir, "../../escape.apk")
        assertTrue(resolved.canonicalPath.startsWith(updatesDir.canonicalPath + File.separator))
        assertEquals("escape.apk", resolved.name)
    }

    @Test
    fun parseLatestReleaseJson_parsesValidReleaseAndIgnoresDraftOrPrerelease() {
        val validJson = """
            {
              "tag_name": "v1.2.0",
              "name": "Fluid OS 1.2.0",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/nanowrg/Fluid-Os/releases/tag/v1.2.0",
              "body": "- Mejoras de rendimiento\n- Nuevo actualizador",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://github.com/nanowrg/Fluid-Os/releases/download/v1.2.0/checksums.txt",
                  "size": 120
                },
                {
                  "name": "FluidOS-v1.2.0-debug.apk",
                  "browser_download_url": "https://github.com/nanowrg/Fluid-Os/releases/download/v1.2.0/FluidOS-v1.2.0-debug.apk",
                  "size": 15000000
                },
                {
                  "name": "FluidOS-v1.2.0.apk",
                  "browser_download_url": "https://github.com/nanowrg/Fluid-Os/releases/download/v1.2.0/FluidOS-v1.2.0.apk",
                  "size": 12345678
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateManager.parseLatestReleaseJson(validJson, "1.0")
        assertNotNull(parsed)
        assertEquals("v1.2.0", parsed?.tagName)
        assertEquals("1.2.0", parsed?.versionName)
        assertEquals("FluidOS-v1.2.0.apk", parsed?.apkFileName)
        assertEquals(12345678L, parsed?.apkSizeBytes)
        assertTrue(parsed?.releaseNotes?.contains("Nuevo actualizador") == true)

        assertNull(AppUpdateManager.parseLatestReleaseJson(validJson, "1.2.0"))
        assertNull(AppUpdateManager.parseLatestReleaseJson(validJson, "2.0.0"))

        val draftJson = validJson.replace("\"draft\": false", "\"draft\": true")
        assertNull(AppUpdateManager.parseLatestReleaseJson(draftJson, "1.0"))

        val prereleaseJson = validJson.replace("\"prerelease\": false", "\"prerelease\": true")
        assertNull(AppUpdateManager.parseLatestReleaseJson(prereleaseJson, "1.0"))

        val badHostAssetJson = validJson
            .replace(
                "https://github.com/nanowrg/Fluid-Os/releases/download/v1.2.0/FluidOS-v1.2.0-debug.apk",
                "https://evil.example.com/debug.apk"
            )
            .replace(
                "https://github.com/nanowrg/Fluid-Os/releases/download/v1.2.0/FluidOS-v1.2.0.apk",
                "http://github.com/nanowrg/Fluid-Os/releases/download/v1.2.0/FluidOS-v1.2.0.apk"
            )
        assertNull(AppUpdateManager.parseLatestReleaseJson(badHostAssetJson, "1.0"))
    }

    @Test
    fun autoCheck_isSkippedUnderRobolectric() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val manager = AppUpdateManager(context)
        assertTrue(AppUpdateManager.isRunningInRobolectric())
        assertFalse(manager.shouldAutoCheck())
    }

    @Test
    fun checkForUpdate_blocksUnsafeRedirectToNonGitHubHost() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val redirectClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(302)
                    .message("Found")
                    .header("Location", "https://evil.example.com/latest")
                    .body("".toResponseBody("text/plain".toMediaType()))
                    .build()
            }
            .build()

        val manager = AppUpdateManager(
            context = context,
            repoSlug = "nanowrg/Fluid-Os",
            client = redirectClient
        )
        val result = manager.checkForUpdate(force = true, currentVersion = "1.0")
        assertTrue(result is AppUpdateCheckResult.Failure)
    }

    @Test
    fun defaultRepo_pointsToRealFluidOsRepository() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val manager = AppUpdateManager(context)
        assertEquals("nanowrg/Fluid-Os", AppUpdateManager.DEFAULT_GITHUB_REPO)
        assertEquals(
            "https://api.github.com/repos/nanowrg/Fluid-Os/releases/latest",
            manager.latestReleaseApiUrl()
        )
        assertTrue(AppUpdateManager.isAllowedGitHubUrl(manager.latestReleaseApiUrl()))
    }
}
