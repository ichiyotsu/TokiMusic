package com.tokimusic.app.lx

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** Synthetic contracts only: no real source, no credentials, no audio, no network. */
class LxSyntheticFlowTest {
    private val raw = "/**\n * @name Synthetic source\n */\nlx.send(lx.EVENT_NAMES.inited, {sources:{}});"
    private val url = "https://api.example.invalid/fixture"
    private fun entry(options: JSONObject = JSONObject(), uri: String = url) =
        JSONObject().put("url", uri).put("options", options)

    @Test fun importAndPersistEnabledDisabledSource() {
        val script = LxScript.parse(raw, "synthetic.js")
        val active = LxInstalled(script, true, mapOf("wy" to listOf("128k"), "tx" to listOf("320k")))
        val reopened = decodeLxInstalled(JSONObject(encodeLxInstalled(active).toString()))
        assertEquals(active, reopened)
        val disabled = reopened.copy(enabled = false)
        assertEquals(disabled, decodeLxInstalled(JSONObject(encodeLxInstalled(disabled).toString())))
        assertFalse(decodeLxInstalled(encodeLxInstalled(disabled)).enabled)
        assertThrows(IllegalArgumentException::class.java) { LxScript.parse("", "blank.js") }
        assertThrows(IllegalArgumentException::class.java) { LxScript.parse("x".repeat(128 * 1024 + 1), "large.js") }
    }

    @Test fun outgoingRequestIsBoundedAndStripsSensitiveHeaders() {
        val request = buildLxRequest(entry(JSONObject()
            .put("method", "POST")
            .put("headers", JSONObject().put("Accept", "application/json")
                .put("Authorization", "never-sent").put("Cookie", "never-sent"))
            .put("body", JSONObject().put("fixture", "dummy"))))!!
        assertEquals("POST", request.method)
        assertEquals("application/json", request.header("Accept"))
        assertNull(request.header("Authorization"))
        assertNull(request.header("Cookie"))
        val bytes = Buffer(); request.body!!.writeTo(bytes)
        assertEquals("dummy", JSONObject(bytes.readUtf8()).getString("fixture"))
        assertNull(buildLxRequest(entry(JSONObject().put("method", "PUT"))))
        assertNull(buildLxRequest(entry(JSONObject().put("method", "GET").put("body", "not-allowed"))))
        assertNull(buildLxRequest(entry(JSONObject().put("method", "POST").put("body", "x".repeat(8193)))))
        assertNull(buildLxRequest(entry(uri = "http://api.example.invalid/fixture")))
        assertNull(buildLxRequest(entry(uri = "https://127.0.0.1/fixture")))
    }

    private fun mockResponse(body: String, code: Int = 200, type: String = "application/json"): Response =
        Response.Builder().request(buildLxRequest(entry())!!).protocol(Protocol.HTTP_1_1)
            .code(code).message("Synthetic response")
            .header("Content-Type", type).header("Set-Cookie", "not-forwarded")
            .apply { if (code == 302) header("Location", "https://other.example.invalid/fixture") }
            .body(body.toResponseBody(type.toMediaType())).build()

    @Test fun boundedMockResponseAndNoManifest() {
        val response = decodeLxResponse(mockResponse("{\"fixture\":\"dummy\"}"))!!
        assertEquals(200, response.getInt("statusCode"))
        assertEquals("dummy", response.getJSONObject("body").getString("fixture"))
        assertFalse(response.getJSONObject("headers").has("Set-Cookie"))
        assertEquals(503, decodeLxResponse(mockResponse("unavailable", 503, "text/plain"))!!.getInt("statusCode"))
        assertNull(decodeLxResponse(mockResponse("", 302)))
        assertNull(decodeLxResponse(mockResponse("x".repeat(65537), type = "text/plain")))
        assertNull(directUrl("https://api.example.invalid/fixture.m3u8"))
        assertNull(directUrl("https://api.example.invalid/fixture.mpd"))
        assertNull(directUrl("https://127.0.0.1/fixture"))
    }
}
