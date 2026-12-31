package id.eelmoo.app.portal

import id.eelmoo.app.ui.portal.PortalUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiamikSessionTest {
    @Test
    fun noCookieOpensLoginPage() {
        assertEquals(PortalUrls.SIAMIK_LOGIN, SiamikSession.startUrl(null, PortalUrls.SIAMIK_HOME))
        assertEquals(PortalUrls.SIAMIK_LOGIN, SiamikSession.startUrl("", PortalUrls.SIAMIK_KRS))
        assertEquals(PortalUrls.SIAMIK_LOGIN, SiamikSession.startUrl("  ", PortalUrls.SIAMIK_HOME))
    }

    @Test
    fun existingSessionCookieOpensRequestedPage() {
        val cookie = "SIAMIK_SESSION=session-value"

        assertTrue(SiamikSession.hasCookie(cookie))
        assertEquals(PortalUrls.SIAMIK_HOME, SiamikSession.startUrl(cookie, PortalUrls.SIAMIK_HOME))
        assertEquals(PortalUrls.SIAMIK_KRS, SiamikSession.startUrl(cookie, PortalUrls.SIAMIK_KRS))
    }

    @Test
    fun anonymousAspSessionCookieDoesNotCountAsAuthenticated() {
        val cookie = "ASPSESSIONIDQGCDDADB=anonymous-session"

        assertFalse(SiamikSession.hasCookie(cookie))
        assertEquals(PortalUrls.SIAMIK_LOGIN, SiamikSession.startUrl(cookie, PortalUrls.SIAMIK_HOME))
    }

    @Test
    fun cookieWithoutValueIsNotSession() {
        assertFalse(SiamikSession.hasCookie("ASPSESSIONIDABC="))
        assertFalse(SiamikSession.hasCookie(";"))
        assertEquals(PortalUrls.SIAMIK_LOGIN, SiamikSession.startUrl("ASPSESSIONIDABC=", PortalUrls.SIAMIK_HOME))
    }

    @Test
    fun loginPageIsDirectSIAMIKLoginUrl() {
        assertEquals(
            "https://siamik.upnjatim.ac.id/html/siamik/login2023.asp",
            PortalUrls.SIAMIK_LOGIN,
        )
    }
}