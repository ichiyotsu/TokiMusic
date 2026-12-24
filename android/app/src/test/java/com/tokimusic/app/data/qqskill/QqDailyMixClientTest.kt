package com.tokimusic.app.data.qqskill

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

class QqDailyMixClientTest {
    private val syntheticKey = "qmk-synthetic_test_only"
    private val syntheticResult = """{"ret":0,"sub_ret":0,"songlist":[{"songMid":"Synth001","songName":"Synthetic track","singerName":"Synthetic artist","songH5Url":"https://y.qq.com/n/ryqq/songDetail/Synth001"}]}"""

    @Test fun documentedPayloadAndOnlyMetadata() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse().setBody(syntheticResult))
            val client = QqDailyMixClient({ true }, server.url("/discover/daily-mix"))
            val result = client.daily(syntheticKey) as QqDailyResult.Ready
            assertEquals(listOf(QqDailyTrack("Synth001", "Synthetic track", "Synthetic artist",
                "https://y.qq.com/n/ryqq/songDetail/Synth001")), result.tracks)
            val request = server.takeRequest(2, TimeUnit.SECONDS)!!
            assertEquals("POST", request.method)
            assertEquals("/discover/daily-mix", request.path)
            assertEquals("Bearer $syntheticKey", request.getHeader("Authorization"))
            val json = JSONObject(request.body.readUtf8())
            assertEquals(0, json.getJSONObject("params").length())
            assertEquals("0.0.5", json.getJSONObject("comm").getString("skill_version"))
            assertEquals(2, json.length())
        }
    }

    @Test fun failureAndNoHiddenRetries() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val client = QqDailyMixClient({ true }, server.url("/discover/daily-mix"))
            server.enqueue(MockResponse().setResponseCode(401))
            assertEquals(QqDailyResult.Failed(QqDailyProblem.Credential), client.daily(syntheticKey))
            server.enqueue(MockResponse().setResponseCode(429))
            assertEquals(QqDailyResult.Failed(QqDailyProblem.RateLimited), client.daily(syntheticKey))
            server.enqueue(MockResponse().setBody("""{"sub_ret":1,"songlist":[]}"""))
            assertEquals(QqDailyResult.Failed(QqDailyProblem.Provider), client.daily(syntheticKey))
            server.enqueue(MockResponse().setBody("""{"songlist":[]}"""))
            assertEquals(QqDailyResult.Failed(QqDailyProblem.Empty), client.daily(syntheticKey))
            server.enqueue(MockResponse().setBody("""{"songlist":"invalid"}"""))
            assertEquals(QqDailyResult.Failed(QqDailyProblem.Response), client.daily(syntheticKey))
            server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", server.url("/unexpected")))
            assertEquals(QqDailyResult.Failed(QqDailyProblem.Provider), client.daily(syntheticKey))
            assertEquals(6, server.requestCount)
        }
    }

    @Test fun sourceDisabledAndInvalidCredentialDoNotCall() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            var allowed = false
            val client = QqDailyMixClient({ allowed }, server.url("/discover/daily-mix"))
            assertEquals(QqDailyResult.Failed(QqDailyProblem.Network), client.daily(syntheticKey))
            allowed = true
            assertEquals(QqDailyResult.Failed(QqDailyProblem.Credential), client.daily("qmk-\ninvalid"))
            assertEquals(0, server.requestCount)
        }
    }

    @Test fun cancellationDoesNotWaitForTimeout() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
            val client = QqDailyMixClient({ true }, server.url("/discover/daily-mix"))
            val job = launch { client.daily(syntheticKey) }
            // Let the child submit the request on the test event loop.
            kotlinx.coroutines.yield()
            assertNotNull(server.takeRequest(3, TimeUnit.SECONDS))
            withTimeout(2_000) { job.cancelAndJoin() }
            assertTrue(job.isCancelled)
        }
    }

    @Test fun linksAreConstrainedAndMalformedRowsAreNotInvented() {
        assertEquals("https://i2.y.qq.com/a/song/Synth001", qqOfficialDetailUrl("Synth001", "https://evil.invalid/music.mp3"))
        assertEquals("https://i2.y.qq.com/a/song/Synth001", qqOfficialDetailUrl("Synth001", "https://y.qq.com@evil.invalid/n/ryqq/songDetail/Synth001"))
        assertNull(qqOfficialDetailUrl("../escape", null))
        assertEquals("https://y.qq.com/n/ryqq/songDetail/Synth001",
            qqOfficialDetailUrl("Synth001", "https://y.qq.com/n/ryqq/songDetail/Synth001?secret=removed"))
        val repeated = """{"songlist":[{"songMid":"Synth001","songName":"A","singerName":"B"},{"songMid":"Synth001","songName":"A","singerName":"B"},{"songMid":"Synth002","singerName":"No title"}]}"""
        assertEquals(1, (parseQqDailyMix(repeated) as QqDailyResult.Ready).tracks.size)
        assertEquals(QqDailyResult.Failed(QqDailyProblem.Response), parseQqDailyMix("""{"songlist":[{}]}"""))
    }
}
