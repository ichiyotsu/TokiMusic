package com.tokimusic.desktop.data.api

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList

class ListenTogetherClientTest {
    @TempDir lateinit var temp: File

    @Test fun roomActionsNeverRegisterOrSendAnonymousRequests() = runBlocking {
        val requests = CopyOnWriteArrayList<String>()
        withServer(requests, "") { client ->
            val error = runCatching { client.listenTogetherCreate() }.exceptionOrNull()
            assertEquals(ApiErrorKind.NotLoggedIn, (error as? ApiException)?.kind)
            assertEquals(emptyList<String>(), requests.toList())
        }
    }

    @Test fun createAndStatusReuseExistingLoginWithCorrectRoutes() = runBlocking {
        val requests = CopyOnWriteArrayList<String>()
        withServer(requests, "MUSIC_U=fixture-credential") { client ->
            assertEquals("42", client.listenTogetherCreate())
            assertFalse(client.listenTogetherStatus().inRoom)
            assertEquals(listOf("/eapi/listen/together/room/create", "/weapi/listen/together/status/get"), requests.toList())
        }
    }

    private suspend fun withServer(
        requests: MutableList<String>,
        cookie: String,
        action: suspend (NeteaseClient) -> Unit,
    ) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            requests += exchange.requestURI.path
            val body = if (exchange.requestURI.path.endsWith("/create"))
                """{"code":200,"data":{"roomInfo":{"roomId":42}}}"""
            else """{"code":200,"data":{"inRoom":false}}"""
            val bytes = body.toByteArray()
            exchange.requestBody.close()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val url = "http://127.0.0.1:${server.address.port}"
            val settings = DesktopApiSettings(File(temp, "settings.properties")).apply { this.cookie = cookie }
            action(NeteaseClient(settings, NeteaseHosts(url, url)))
        } finally {
            server.stop(0)
        }
    }
}
