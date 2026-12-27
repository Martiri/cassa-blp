package it.agesci.cassablp.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateClientTest {

    @Test
    fun isRemoteNewer_comparesNumericSegmentsCorrectly() {
        assertTrue(AppUpdateClient.isRemoteNewer("1.0.1", "1.0.2"))
        assertTrue(AppUpdateClient.isRemoteNewer("1.0.1", "1.1.0"))
        assertTrue(AppUpdateClient.isRemoteNewer("1.0.1", "2.0.0"))
        assertTrue(AppUpdateClient.isRemoteNewer("2.1.2", "2.1.10"))
        assertTrue(AppUpdateClient.isRemoteNewer("v1.0.1", "v1.0.2"))
        assertTrue(AppUpdateClient.isRemoteNewer("1.0", "1.0.1"))
        assertTrue(AppUpdateClient.isRemoteNewer("1.0.1-beta", "1.0.2"))

        assertFalse(AppUpdateClient.isRemoteNewer("1.0.1", "1.0.1"))
        assertFalse(AppUpdateClient.isRemoteNewer("1.0.2", "1.0.1"))
        assertFalse(AppUpdateClient.isRemoteNewer("2.1.10", "2.1.2"))
        assertFalse(AppUpdateClient.isRemoteNewer("1.0.1", ""))
        assertFalse(AppUpdateClient.isRemoteNewer("1.0.1", "invalid"))
    }

    @Test
    fun parseReleaseJson_prefersVersionedCassaApk() {
        val json = """
            {
              "tag_name": "v1.1.0",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/Martiri/cassa-blp/releases/tag/v1.1.0",
              "body": "### Cassa BLP v1.1.0\n\n- Auto update",
              "assets": [
                {
                  "name": "other.apk",
                  "browser_download_url": "https://github.com/Martiri/cassa-blp/releases/download/v1.1.0/other.apk"
                },
                {
                  "name": "CassaBLP-v1.1.0.apk",
                  "browser_download_url": "https://github.com/Martiri/cassa-blp/releases/download/v1.1.0/CassaBLP-v1.1.0.apk"
                }
              ]
            }
        """.trimIndent()

        val result = AppUpdateClient.parseReleaseJson(json, "1.0.2")
        assertNotNull(result)
        assertEquals("1.1.0", result?.latestVersion)
        assertEquals(
            "https://github.com/Martiri/cassa-blp/releases/download/v1.1.0/CassaBLP-v1.1.0.apk",
            result?.downloadUrl
        )
        assertEquals("https://github.com/Martiri/cassa-blp/releases/tag/v1.1.0", result?.releasePageUrl)
        assertEquals("Cassa BLP v1.1.0\n- Auto update", result?.releaseNotes)
    }

    @Test
    fun parseReleaseJson_fallsBackToHtmlUrlWhenNoApkAsset() {
        val json = """
            {
              "tag_name": "v1.1.0",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/Martiri/cassa-blp/releases/tag/v1.1.0",
              "body": "",
              "assets": []
            }
        """.trimIndent()

        val result = AppUpdateClient.parseReleaseJson(json, "1.0.2")
        assertNotNull(result)
        assertEquals("https://github.com/Martiri/cassa-blp/releases/tag/v1.1.0", result?.downloadUrl)
    }

    @Test
    fun parseReleaseJson_ignoresDraftPrereleaseAndOlderVersions() {
        val draftJson = """{"tag_name":"v9.0.0","draft":true,"prerelease":false,"assets":[]}"""
        val preJson = """{"tag_name":"v9.0.0","draft":false,"prerelease":true,"assets":[]}"""
        val sameJson = """{"tag_name":"v1.0.2","draft":false,"prerelease":false,"assets":[]}"""
        val olderJson = """{"tag_name":"v1.0.1","draft":false,"prerelease":false,"assets":[]}"""

        assertNull(AppUpdateClient.parseReleaseJson(draftJson, "1.0.2"))
        assertNull(AppUpdateClient.parseReleaseJson(preJson, "1.0.2"))
        assertNull(AppUpdateClient.parseReleaseJson(sameJson, "1.0.2"))
        assertNull(AppUpdateClient.parseReleaseJson(olderJson, "1.0.2"))
    }
}
