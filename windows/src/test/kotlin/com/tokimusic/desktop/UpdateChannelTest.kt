package com.tokimusic.desktop

import com.tokimusic.desktop.update.ChannelRelease
import com.tokimusic.desktop.update.UpdateChannel
import com.tokimusic.desktop.update.UpdateCheckResult
import com.tokimusic.desktop.update.evaluateUpdate
import com.tokimusic.desktop.update.parseLatestRelease
import com.tokimusic.desktop.update.pickLatestTestRelease
import com.tokimusic.desktop.update.testCodeFromTag
import com.tokimusic.desktop.update.updateChannelForPackage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** 更新渠道分离（2026-12-14）：标准版读标准版，测试版读测试版。 */
class UpdateChannelTest {

    @Test fun channelForPackage() {
        assertEquals(UpdateChannel.TEST, updateChannelForPackage("TokiMusicTest"))
        assertEquals(UpdateChannel.STANDARD, updateChannelForPackage("TokiMusic"))
    }

    @Test fun testCodeFromTagParses() {
        assertEquals(261203, testCodeFromTag("test-261203"))
        assertNull(testCodeFromTag("v0.1.29"))
        assertNull(testCodeFromTag("test-"))
        assertNull(testCodeFromTag("test-2612a3"))
    }

    private fun releasesListJson() = """
        [
          {"tag_name": "v0.1.29", "prerelease": false,
           "assets": [{"name": "TokiMusic-0.1.29.exe", "state":"uploaded","size":1024,"browser_download_url": "https://github.com/ichiyotsu/tokimusic/releases/download/v0.1.29/TokiMusic-0.1.29.exe"}]},
          {"tag_name": "test-261201", "prerelease": true,
           "assets": [{"name": "TokiMusicTest-261201.exe", "state":"uploaded","size":1024,"browser_download_url": "https://github.com/ichiyotsu/tokimusic/releases/download/test-261201/TokiMusicTest-261201.exe"}]},
          {"tag_name": "test-261203", "prerelease": true,
           "assets": [
             {"name": "TokiMusicTest-261203.apk", "state":"uploaded","size":1024,"browser_download_url": "https://example.com/261203.apk"},
             {"name": "TokiMusicTest-261203.exe", "state":"uploaded","size":1024,"browser_download_url": "https://github.com/ichiyotsu/tokimusic/releases/download/test-261203/TokiMusicTest-261203.exe"}
           ]},
          {"tag_name": "test-261299", "prerelease": false,
           "assets": [{"name": "TokiMusicTest-261299.exe", "state":"uploaded","size":1024,"browser_download_url": "https://github.com/ichiyotsu/tokimusic/releases/download/test-261299/TokiMusicTest-261299.exe"}]}
        ]
    """.trimIndent()

    @Test fun pickLatestTestReleaseFiltersAndPicksMaxCode() {
        val release = pickLatestTestRelease(releasesListJson())!!
        assertEquals("261203", release.version)
        assertEquals("https://github.com/ichiyotsu/tokimusic/releases/download/test-261203/TokiMusicTest-261203.exe", release.exeUrl)
    }

    @Test fun pickLatestTestReleaseNoneWhenNoTestRelease() {
        assertNull(pickLatestTestRelease("""[{"tag_name": "v0.1.29", "prerelease": false, "assets": []}]"""))
        assertNull(pickLatestTestRelease("[]"))
    }

    @Test fun parseLatestReleaseStandard() {
        val release = parseLatestRelease(
            """{"tag_name": "v0.1.29", "assets": [
                {"name": "TokiMusic-0.1.29.exe", "state":"uploaded","size":1024,"browser_download_url": "https://github.com/ichiyotsu/tokimusic/releases/download/v0.1.29/TokiMusic-0.1.29.exe"}
            ]}""",
        )!!
        assertEquals("0.1.29", release.version)
        assertEquals("https://github.com/ichiyotsu/tokimusic/releases/download/v0.1.29/TokiMusic-0.1.29.exe", release.exeUrl)
    }

    @Test fun evaluateTestChannel() {
        val newer = evaluateUpdate(UpdateChannel.TEST, "261202", ChannelRelease("261203", "https://github.com/ichiyotsu/tokimusic/releases/download/test-261203/TokiMusicTest-261203.exe"))
        assertTrue(newer is UpdateCheckResult.UpdateAvailable)
        assertEquals(
            UpdateCheckResult.UpToDate,
            evaluateUpdate(UpdateChannel.TEST, "261203", ChannelRelease("261203", null)),
        )
        assertEquals(
            UpdateCheckResult.UpToDate,
            evaluateUpdate(UpdateChannel.TEST, "261203", null),
        )
    }

    @Test fun evaluateStandardChannel() {
        assertTrue(
            evaluateUpdate(UpdateChannel.STANDARD, "0.1.28", ChannelRelease("0.1.29", "https://github.com/ichiyotsu/tokimusic/releases/download/v0.1.29/TokiMusic-0.1.29.exe"))
                is UpdateCheckResult.UpdateAvailable,
        )
        assertEquals(
            UpdateCheckResult.UpToDate,
            evaluateUpdate(UpdateChannel.STANDARD, "0.1.29", ChannelRelease("0.1.29", null)),
        )
    }
    @Test fun apkOnlyAndWrongDownloadHostDoNotHideNewestWindowsTest() {
        val result = pickLatestTestRelease(
            """[
                {"tag_name":"test-261209","prerelease":true,"assets":[{"name":"TokiMusicTest-261209.apk","state":"uploaded","size":1024,"browser_download_url":"https://github.com/ichiyotsu/tokimusic/releases/download/test-261209/TokiMusicTest-261209.apk"}]},
                {"tag_name":"test-261208","prerelease":true,"assets":[{"name":"TokiMusicTest-261208.exe","state":"uploaded","size":1024,"browser_download_url":"https://example.com/install.exe"}]},
                {"tag_name":"test-261206","prerelease":true,"assets":[{"name":"TokiMusicTest-26.12.6.exe","state":"uploaded","size":1024,"browser_download_url":"https://github.com/ichiyotsu/tokimusic/releases/download/test-261206/TokiMusicTest-26.12.6.exe"}]}
            ]""",
        )!!
        assertEquals("261206", result.version)
        assertEquals(UpdateCheckResult.UpToDate, evaluateUpdate(UpdateChannel.TEST, "261206", result))
        assertEquals(UpdateCheckResult.UpToDate, evaluateUpdate(UpdateChannel.TEST, "261207", result))
    }

    @Test fun standardAcceptsSemverBetasButNeverDateCodeTest() {
        val result = com.tokimusic.desktop.update.pickLatestStandardRelease(
            """[
                {"tag_name":"test-261209","prerelease":true,"assets":[{"name":"TokiMusicTest-261209.exe","state":"uploaded","size":1024,"browser_download_url":"https://github.com/ichiyotsu/tokimusic/releases/download/test-261209/TokiMusicTest-261209.exe"}]},
                {"tag_name":"v0.1.31","assets":[]},
                {"tag_name":"v0.1.30-beta1","prerelease":true,"assets":[{"name":"TokiMusic-0.1.30-beta1.exe","state":"uploaded","size":1024,"browser_download_url":"https://github.com/ichiyotsu/tokimusic/releases/download/v0.1.30-beta1/TokiMusic-0.1.30-beta1.exe"}]},
                {"tag_name":"v0.1.29","assets":[{"name":"TokiMusic-0.1.29.exe","state":"uploaded","size":1024,"browser_download_url":"https://github.com/ichiyotsu/tokimusic/releases/download/v0.1.29/TokiMusic-0.1.29.exe"}]}
            ]""",
        )!!
        assertEquals("0.1.30-beta1", result.version)
        assertTrue(evaluateUpdate(UpdateChannel.STANDARD, "0.1.29", result) is UpdateCheckResult.UpdateAvailable)
        assertEquals(UpdateCheckResult.UpToDate, evaluateUpdate(UpdateChannel.STANDARD, "0.1.30", result))
    }

    @Test fun newerWindowsInstallerCanBeOnSecondPage() {
        fun page(version: String, state: String = "uploaded") = """
            [{"tag_name":"$version","assets":[{"name":"TokiMusic-$version.exe",
              "state":"$state","size":1024,"browser_download_url":
              "https://github.com/ichiyotsu/tokimusic/releases/download/$version/TokiMusic-$version.exe"}]}]
        """.trimIndent()
        val result = com.tokimusic.desktop.update.checkReleasePages(UpdateChannel.STANDARD, "0.1.29") { number ->
            when (number) {
                1 -> com.tokimusic.desktop.update.ReleasePage(page("0.1.28"), true)
                2 -> com.tokimusic.desktop.update.ReleasePage(page("0.2.1", "starter"), true)
                else -> com.tokimusic.desktop.update.ReleasePage(page("0.2.0"), false)
            }
        }
        assertEquals("0.2.0", (result as UpdateCheckResult.UpdateAvailable).release.version)
    }

    @Test fun buildMetadataIsInRuntimeResources() {
        val source = java.util.Properties()
        UpdateChannel::class.java.getResourceAsStream("/tokimusic-build.properties")!!.use { source.load(it) }
        assertEquals(source.getProperty("version"), com.tokimusic.desktop.update.APP_VERSION)
        assertTrue(!com.tokimusic.desktop.update.APP_VERSION.contains("$"))
        assertTrue(com.tokimusic.desktop.update.APP_VERSION.isNotBlank())
    }

    @Test fun sequentialTestSortsNumericallyWithoutMaskingWindowsOrStable() {
        fun release(tag: String, file: String, state: String = "uploaded", prerelease: Boolean = true, draft: Boolean = false) =
            """{"tag_name":"$tag","prerelease":$prerelease,"draft":$draft,"assets":[{"name":"$file","state":"$state","size":1024,"browser_download_url":"https://github.com/ichiyotsu/tokimusic/releases/download/$tag/$file"}]}"""
        val list = listOf(
            release("test-261219", "TokiMusicTest-261219.exe"),
            release("Test.2", "TokiMusicTest-Test.2.exe"),
            release("Test.10", "TokiMusicTest-Test.10.exe"),
            release("Test.11", "TokiMusicTest-Test.11.apk"),
            release("Test.12", "TokiMusicTest-Test.12.exe", state = "new"),
            release("Test.13", "TokiMusicTest-Test.13.exe", draft = true),
            release("Test.14", "TokiMusicTest-Test.14.exe", prerelease = false),
        ).joinToString(",", "[", "]")
        val result = pickLatestTestRelease(list)!!
        assertEquals("Test.10", result.version)
        assertTrue(evaluateUpdate(UpdateChannel.TEST, "261219", result) is UpdateCheckResult.UpdateAvailable)
        assertTrue(evaluateUpdate(UpdateChannel.TEST, "Test.2", result) is UpdateCheckResult.UpdateAvailable)
        assertEquals(UpdateCheckResult.UpToDate, evaluateUpdate(UpdateChannel.TEST, "Test.10", result))
        assertEquals(UpdateCheckResult.UpToDate, evaluateUpdate(UpdateChannel.TEST, "Test.11", result))
        assertEquals(null, com.tokimusic.desktop.update.pickLatestStandardRelease(list))
    }

}
