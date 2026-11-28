package suwayomi.tachidesk.server

import gg.jte.ContentType
import gg.jte.TemplateEngine
import io.javalin.Javalin
import io.javalin.rendering.template.JavalinJte
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import suwayomi.tachidesk.server.JavalinSetup.defineCore
import suwayomi.tachidesk.test.ApplicationTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LoginPageTest : ApplicationTest() {
    private lateinit var app: Javalin
    private val client = OkHttpClient.Builder().followRedirects(false).build()

    @BeforeEach
    fun startServer() {
        serverConfig.authUsername.value = "user"
        serverConfig.authPassword.value = "secret"
        app =
            Javalin
                .create { config ->
                    config.fileRenderer(JavalinJte(TemplateEngine.createPrecompiled(ContentType.Html)))
                    config.routes.defineCore()
                }.start("127.0.0.1", 0)
    }

    @AfterEach
    fun stopServer() {
        app.stop()
        serverConfig.authUsername.value = ""
        serverConfig.authPassword.value = ""
    }

    @Test
    fun theLoginPageIsNotCached() {
        loginPage().use { assertEquals("no-store", it.header("Cache-Control")) }
    }

    @Test
    fun loginRedirectsToAPathOnThisServer() {
        login("/library?tab=1").use {
            assertEquals(303, it.code)
            assertEquals("/library?tab=1", it.header("Location"))
        }
    }

    @Test
    fun loginRefusesToRedirectToAnotherWebsite() {
        listOf("https://evil.example", "//evil.example", "///evil.example", "////evil.example", "/\\evil.example", "evil")
            .forEach { redirect ->
                login(redirect).use { assertEquals(400, it.code, redirect) }
            }
    }

    @Test
    fun aWrongPasswordDoesNotLogIn() {
        login("/", password = "wrong").use { assertEquals(200, it.code) }
    }

    private fun url(redirect: String? = null) =
        "http://127.0.0.1:${app.port()}/login.html" +
            redirect?.let { "?redirect=" + java.net.URLEncoder.encode(it, Charsets.UTF_8) }.orEmpty()

    private fun loginPage(): Response = client.newCall(Request.Builder().url(url()).build()).execute()

    private fun login(
        redirect: String,
        password: String = "secret",
    ): Response {
        val (cookie, token) =
            loginPage().use { page ->
                val token = Regex("name=\"csrf-token\" value=\"([^\"]+)\"").find(page.body.string())!!.groupValues[1]
                page.header("Set-Cookie")!!.substringBefore(';') to token
            }
        val form =
            FormBody
                .Builder()
                .add("user", "user")
                .add("pass", password)
                .add("csrf-token", token)
                .build()
        return client
            .newCall(
                Request
                    .Builder()
                    .url(url(redirect))
                    .header("Cookie", cookie)
                    .post(form)
                    .build(),
            ).execute()
    }
}
