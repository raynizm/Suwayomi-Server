package suwayomi.tachidesk.global

import suwayomi.tachidesk.global.impl.WebView
import suwayomi.tachidesk.server.user.ForbiddenException
import suwayomi.tachidesk.server.user.UnauthorizedException
import suwayomi.tachidesk.server.user.UserPermission
import suwayomi.tachidesk.server.user.UserType
import suwayomi.tachidesk.server.user.requireAdmin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class WebViewAccessTest {
    @Test
    fun onlyAdminsMayUseTheWebView() {
        UserType.Admin(1).requireAdmin()
        assertFailsWith<ForbiddenException> { UserType.User(2, UserPermission.entries).requireAdmin() }
        assertFailsWith<UnauthorizedException> { UserType.Visitor.requireAdmin() }
    }

    @Test
    fun onlyWebUrlsMayBeLoaded() {
        assertEquals("https://example.com/a?b=c d", WebView.toWebUrl(" https://example.com/a?b=c d "))
        assertEquals("HTTP://example.com", WebView.toWebUrl("HTTP://example.com"))
        // typed without a scheme in the address bar
        assertEquals("http://example.com", WebView.toWebUrl("example.com"))
        assertEquals("http://localhost:8080/x", WebView.toWebUrl("localhost:8080/x"))
        listOf(
            "file:///etc/passwd",
            " file:///etc/passwd",
            "chrome://settings",
            "view-source:file:///",
            "javascript:alert(1)",
            "data:,x",
            "",
        ).forEach { assertNull(WebView.toWebUrl(it), it) }
    }
}
