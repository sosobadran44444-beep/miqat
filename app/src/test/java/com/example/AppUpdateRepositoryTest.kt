package com.example

import com.example.update.AppUpdateManagerRepository
import com.example.update.RemoteReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateRepositoryTest {

    @Test
    fun normalizeUpdateFeedUrl_handlesGitHubShortRepoAndWebUrl() {
        assertEquals(
            "https://api.github.com/repos/user123/miqat-app/releases/latest",
            AppUpdateManagerRepository.normalizeUpdateFeedUrl("user123/miqat-app")
        )
        assertEquals(
            "https://api.github.com/repos/user123/miqat-app/releases/latest",
            AppUpdateManagerRepository.normalizeUpdateFeedUrl("https://github.com/user123/miqat-app")
        )
        assertEquals(
            "https://example.com/app/version.json",
            AppUpdateManagerRepository.normalizeUpdateFeedUrl("https://example.com/app/version.json")
        )
        assertEquals("", AppUpdateManagerRepository.normalizeUpdateFeedUrl("   "))
    }

    @Test
    fun parseRemoteReleaseJson_supportsGitHubReleasesAndCustomManifest() {
        val githubJson = """
            {
              "tag_name": "v1.3.0",
              "name": "تحديث رمضان",
              "body": "إضافة مزايا جديدة",
              "html_url": "https://github.com/user/repo/releases/tag/v1.3.0",
              "assets": [
                { "browser_download_url": "https://github.com/user/repo/releases/download/v1.3.0/miqat.apk" }
              ]
            }
        """.trimIndent()

        val parsedGithub = AppUpdateManagerRepository.parseRemoteReleaseJson(githubJson, "")
        assertNotNull(parsedGithub)
        assertEquals("1.3.0", parsedGithub?.versionName)
        assertEquals("إضافة مزايا جديدة", parsedGithub?.releaseNotes)
        assertEquals(
            "https://github.com/user/repo/releases/download/v1.3.0/miqat.apk",
            parsedGithub?.downloadUrl
        )

        val customJson = """
            {
              "versionCode": 5,
              "versionName": "1.4",
              "notes": "تحسينات عامة",
              "downloadUrl": "https://example.com/miqat-1.4.apk"
            }
        """.trimIndent()

        val parsedCustom = AppUpdateManagerRepository.parseRemoteReleaseJson(customJson, "")
        assertNotNull(parsedCustom)
        assertEquals(5, parsedCustom?.versionCode)
        assertEquals("1.4", parsedCustom?.versionName)
        assertEquals("تحسينات عامة", parsedCustom?.releaseNotes)
        assertEquals("https://example.com/miqat-1.4.apk", parsedCustom?.downloadUrl)
    }

    @Test
    fun isNewerRelease_detectsHigherVersionCodeOrSemanticVersion() {
        val newerByCode = RemoteReleaseInfo(
            versionCode = 3,
            versionName = "1.1",
            releaseNotes = "Bug fixes",
            downloadUrl = "https://example.com/app.apk"
        )
        assertTrue(AppUpdateManagerRepository.isNewerRelease(newerByCode, currentVersionCode = 2, currentVersionName = "1.1"))

        val newerBySemver = RemoteReleaseInfo(
            versionCode = 2,
            versionName = "1.2.0",
            releaseNotes = "New features",
            downloadUrl = "https://example.com/app.apk"
        )
        assertTrue(AppUpdateManagerRepository.isNewerRelease(newerBySemver, currentVersionCode = 2, currentVersionName = "1.1"))

        val sameVersion = RemoteReleaseInfo(
            versionCode = 2,
            versionName = "1.1",
            releaseNotes = "Same",
            downloadUrl = "https://example.com/app.apk"
        )
        assertFalse(AppUpdateManagerRepository.isNewerRelease(sameVersion, currentVersionCode = 2, currentVersionName = "1.1"))
    }
}
