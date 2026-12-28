package com.example

import com.example.data.update.AppUpdateParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppUpdateParserTest {

    @Test
    fun isNewerVersion_handlesSemverAndPrefix() {
        assertTrue(AppUpdateParser.isNewerVersion("v1.0.1", "1.0"))
        assertTrue(AppUpdateParser.isNewerVersion("v1.1.0", "1.0.9"))
        assertTrue(AppUpdateParser.isNewerVersion("v2.0.0", "1.99.99"))
        assertFalse(AppUpdateParser.isNewerVersion("v1.0.0", "1.0"))
        assertFalse(AppUpdateParser.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(AppUpdateParser.isNewerVersion("v0.9.9", "1.0.0"))
        assertFalse(AppUpdateParser.isNewerVersion("", "1.0.0"))
    }

    @Test
    fun isAllowedHttpsUrl_restrictsToHttpsGitHubHosts() {
        assertTrue(AppUpdateParser.isAllowedHttpsUrl("https://github.com/nanowrg/TradeCanvas/releases/download/v1.0.1/TradeCanvas-v1.0.1.apk"))
        assertTrue(AppUpdateParser.isAllowedHttpsUrl("https://objects.githubusercontent.com/some/path"))
        assertTrue(AppUpdateParser.isAllowedHttpsUrl("https://release-assets.githubusercontent.com/some/path"))
        assertFalse(AppUpdateParser.isAllowedHttpsUrl("http://github.com/nanowrg/TradeCanvas/releases/download/v1.0.1/a.apk"))
        assertFalse(AppUpdateParser.isAllowedHttpsUrl("https://evil.example.com/app.apk"))
        assertFalse(AppUpdateParser.isAllowedHttpsUrl("https://github.com.evil.com/app.apk"))
    }

    @Test
    fun parseReleaseJson_extractsApkAssetAndMetadata() {
        val json = """
            {
              "tag_name": "v1.2.3",
              "name": "TradeCanvas v1.2.3",
              "body": "Mejoras de rendimiento",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/nanowrg/TradeCanvas/releases/tag/v1.2.3",
              "assets": [
                {
                  "name": "checksums.txt",
                  "size": 120,
                  "browser_download_url": "https://github.com/nanowrg/TradeCanvas/releases/download/v1.2.3/checksums.txt"
                },
                {
                  "name": "TradeCanvas-v1.2.3.apk",
                  "size": 6500000,
                  "browser_download_url": "https://github.com/nanowrg/TradeCanvas/releases/download/v1.2.3/TradeCanvas-v1.2.3.apk"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdateParser.parseReleaseJson(json)
        assertNotNull(release)
        assertEquals("v1.2.3", release!!.tagName)
        assertEquals("1.2.3", release.versionName)
        assertEquals("TradeCanvas-v1.2.3.apk", release.apkFileName)
        assertEquals(6500000L, release.apkSizeBytes)
        assertEquals("Mejoras de rendimiento", release.changelog)
    }

    @Test
    fun parseReleaseJson_ignoresDraftPrereleaseAndNonHttpsApk() {
        val draftJson = """{"tag_name":"v1.2.3","draft":true,"assets":[{"name":"a.apk","browser_download_url":"https://github.com/a/b/a.apk"}]}"""
        val preJson = """{"tag_name":"v1.2.3","prerelease":true,"assets":[{"name":"a.apk","browser_download_url":"https://github.com/a/b/a.apk"}]}"""
        val httpJson = """{"tag_name":"v1.2.3","assets":[{"name":"a.apk","browser_download_url":"http://github.com/a/b/a.apk"}]}"""
        assertNull(AppUpdateParser.parseReleaseJson(draftJson))
        assertNull(AppUpdateParser.parseReleaseJson(preJson))
        assertNull(AppUpdateParser.parseReleaseJson(httpJson))
    }

    @Test
    fun sanitizeApkFileName_preventsPathTraversal() {
        val safe = AppUpdateParser.sanitizeApkFileName("../../evil/app.apk", "v1.0.1")
        assertEquals("app.apk", safe)
        val fallback = AppUpdateParser.sanitizeApkFileName("not-an-apk.txt", "v1.0.1")
        assertEquals("TradeCanvas-v1.0.1.apk", fallback)
    }
}
