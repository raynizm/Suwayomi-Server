package suwayomi.tachidesk.server

import io.javalin.Javalin
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.io.TempDir
import suwayomi.tachidesk.server.util.WebInterfaceManager.addStaticFiles
import suwayomi.tachidesk.test.ApplicationTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class WebUIStaticFilesTest : ApplicationTest() {
    @TempDir
    lateinit var root: File

    private lateinit var app: Javalin
    private lateinit var directory: File

    @BeforeEach
    fun startServer() {
        directory = File(root, "webUI").apply { mkdirs() }
        app = Javalin.create { config -> addStaticFiles(config, directory.path) }.start("127.0.0.1", 0)
        writeWebUI("first")
    }

    @AfterEach
    fun stopServer() {
        app.stop()
    }

    @Test
    fun hashedAssetsAreCachedForeverAndOtherFilesAreRevalidated() {
        assertEquals("public, max-age=31536000, immutable" to "first", get("/assets/index-abc.js"))
        assertEquals("max-age=0" to "first", get("/index.html"))
    }

    @Test
    fun filesAreServedAfterTheDirectoryGotRecreated() {
        directory.deleteRecursively()
        writeWebUI("second")

        assertEquals("public, max-age=31536000, immutable" to "second", get("/assets/index-abc.js"))
    }

    private fun writeWebUI(content: String) {
        File(directory, "assets").mkdirs()
        File(directory, "assets/index-abc.js").writeText(content)
        File(directory, "index.html").writeText(content)
    }

    private fun get(path: String): Pair<String?, String> =
        OkHttpClient()
            .newCall(Request.Builder().url("http://127.0.0.1:${app.port()}$path").build())
            .execute()
            .use { it.header("Cache-Control") to it.body.string() }
}
