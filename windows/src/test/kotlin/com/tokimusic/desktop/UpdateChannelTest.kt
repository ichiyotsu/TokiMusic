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
           "assets": [{"name": "TokiMusic-0.1.29.exe", "browser_download_url": "https://example.com/std.exe"}]},
          {"tag_name": "test-261201", "prerelease": true,
           "assets": [{"name": "TokiMusicTest-261201.exe", "browser_download_url": "https://example.com/261201.exe"}]},
          {"tag_name": "test-261203", "prerelease": true,
           "assets": [
             {"name": "TokiMusicTest-261203.apk", "browser_download_url": "https://example.com/261203.apk"},
             {"name": "TokiMusicTest-261203.exe", "browser_download_url": "https://example.com/261203.exe"}
           ]},
          {"tag_name": "test-261299", "prerelease": false,
           "assets": [{"name": "TokiMusicTest-261299.exe", "browser_download_url": "https://example.com/261299.exe"}]}
        ]
    """.trimIndent()

    @Test fun pickLatestTestReleaseFiltersAndPicksMaxCode() {
        val release = pickLatestTestRelease(releasesListJson())!!
        assertEquals("261203", release.version)
        assertEquals("https://example.com/261203.exe", release.exeUrl)
    }

    @Test fun pickLatestTestReleaseNoneWhenNoTestRelease() {
        assertNull(pickLatestTestRelease("""[{"tag_name": "v0.1.29", "prerelease": false, "assets": []}]"""))
        assertNull(pickLatestTestRelease("[]"))
    }

    @Test fun parseLatestReleaseStandard() {
        val release = parseLatestRelease(
            """{"tag_name": "v0.1.29", "assets": [
                {"name": "TokiMusic-0.1.29.exe", "browser_download_url": "https://example.com/std.exe"}
            ]}""",
        )!!
        assertEquals("0.1.29", release.version)
        assertEquals("https://example.com/std.exe", release.exeUrl)
    }

    @Test fun evaluateTestChannel() {
        val newer = evaluateUpdate(UpdateChannel.TEST, "261202", ChannelRelease("261203", null))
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
            evaluateUpdate(UpdateChannel.STANDARD, "0.1.28", ChannelRelease("0.1.29", null))
                is UpdateCheckResult.UpdateAvailable,
        )
        assertEquals(
            UpdateCheckResult.UpToDate,
            evaluateUpdate(UpdateChannel.STANDARD, "0.1.29", ChannelRelease("0.1.29", null)),
        )
    }
}
