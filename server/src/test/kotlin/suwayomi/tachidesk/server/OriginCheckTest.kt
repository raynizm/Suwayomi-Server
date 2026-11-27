package suwayomi.tachidesk.server

import io.javalin.Javalin
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import suwayomi.tachidesk.graphql.types.AuthMode
import suwayomi.tachidesk.server.JavalinSetup.defineOriginCheck
import suwayomi.tachidesk.test.ApplicationTest
import kotlin.test.Test
import kotlin.test.assertEquals

class OriginCheckTest : ApplicationTest() {
    private lateinit var app: Javalin

    @BeforeEach
    fun startServer() {
        app =
            Javalin
                .create { config ->
                    config.routes.defineOriginCheck()
                    config.routes.post("/api") { it.result("ok") }
                    config.routes.ws("/ws") {}
                }.start("127.0.0.1", 0)
    }

    @AfterEach
    fun stopServer() {
        app.stop()
        serverConfig.authMode.value = AuthMode.NONE
        serverConfig.corsAllowedOrigins.value = emptyList()
    }

    @Test
    fun requestsWithoutAnOriginOrFromTheServerItselfPass() {
        assertEquals(200, post(null))
        assertEquals(200, post("http://127.0.0.1:${app.port()}"))
        assertEquals(101, upgrade(null))
    }

    @Test
    fun anotherWebsiteIsRejectedWithoutLogin() {
        assertEquals(403, post("https://evil.example"))
        assertEquals(403, post("null"))
        assertEquals(403, post("http://127.0.0.1:1"))
        assertEquals(403, upgrade("https://evil.example"))
    }

    @Test
    fun aConfiguredOriginPasses() {
        serverConfig.corsAllowedOrigins.value = listOf("https://client.example/")

        assertEquals(200, post("https://client.example"))
        assertEquals(101, upgrade("https://client.example"))
    }

    @Test
    fun otherAuthModesAreNotRestricted() {
        serverConfig.authMode.value = AuthMode.UI_LOGIN

        assertEquals(200, post("https://client.example"))
    }

    private fun post(origin: String?): Int =
        status(Request.Builder().url("http://127.0.0.1:${app.port()}/api").post(okhttp3.RequestBody.EMPTY), origin)

    private fun upgrade(origin: String?): Int =
        status(
            Request
                .Builder()
                .url("http://127.0.0.1:${app.port()}/ws")
                .header("Connection", "Upgrade")
                .header("Upgrade", "websocket")
                .header("Sec-WebSocket-Version", "13")
                .header("Sec-WebSocket-Key", "dGhlIHNhbXBsZSBub25jZQ=="),
            origin,
        )

    private fun status(
        request: Request.Builder,
        origin: String?,
    ): Int {
        origin?.let { request.header("Origin", it) }
        return OkHttpClient().newCall(request.build()).execute().use { it.code }
    }
}
