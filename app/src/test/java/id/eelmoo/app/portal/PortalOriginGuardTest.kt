package id.eelmoo.app.portal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortalOriginGuardTest {
    @Test
    fun rejectsHttpAndSuffixTricks() {
        assertFalse(PortalOriginGuard.isAllowed("http://ilmu2.upnjatim.ac.id/login/index.php"))
        assertFalse(PortalOriginGuard.isAllowed("https://evil.com/"))
        assertFalse(PortalOriginGuard.isAllowed("https://ilmu2.upnjatim.ac.id.evil.com/"))
        assertFalse(PortalOriginGuard.isAllowed("https://evil-ilmu2.upnjatim.ac.id/"))
        assertFalse(PortalOriginGuard.isAllowed("https://user:pass@ilmu2.upnjatim.ac.id/"))
        assertFalse(PortalOriginGuard.isAllowed(null))
    }

    @Test
    fun allowsOnlyExactCampusHostsOverHttps() {
        assertTrue(PortalOriginGuard.isAllowed("https://ilmu2.upnjatim.ac.id/my/courses.php"))
        assertTrue(PortalOriginGuard.isAllowed("https://siamik.upnjatim.ac.id/html/siamik/main2.asp"))
        assertFalse(PortalOriginGuard.isAllowed("https://sso.upnjatim.ac.id/cas/login"))
        assertFalse(PortalOriginGuard.isAllowed("https://accounts.google.com/"))
        assertFalse(PortalOriginGuard.isAllowed("https://ilmu2.upnjatim.ac.id/path#frag"))
    }

    @Test
    fun siamikAutofillOnlyOnExactLoginPath() {
        assertTrue(PortalOriginGuard.isSiamikLogin("https://siamik.upnjatim.ac.id/html/siamik/login2023.asp"))
        assertFalse(PortalOriginGuard.isSiamikLogin("https://siamik.upnjatim.ac.id/html/siamik/login2023.asp/extra"))
        assertFalse(PortalOriginGuard.isSiamikLogin("https://siamik.upnjatim.ac.id/html/siamik/login2023.asp?x=1"))
        assertFalse(PortalOriginGuard.isSiamikLogin("https://siamik.upnjatim.ac.id/html/siamik/login2023.asp#x"))
        assertFalse(PortalOriginGuard.isSiamikLogin("https://siamik.upnjatim.ac.id/html/siamik/main2.asp"))
    }

    @Test
    fun navigationAllowlistSeparatesPortalTabs() {
        assertTrue(
            PortalOriginGuard.isNavigationAllowed(
                "https://ilmu2.upnjatim.ac.id/login/index.php",
                PortalTab.ILMU2,
            ),
        )
        assertTrue(
            PortalOriginGuard.isNavigationAllowed(
                "https://sso.upnjatim.ac.id/cas/login",
                PortalTab.ILMU2,
            ),
        )
        assertTrue(
            PortalOriginGuard.isNavigationAllowed(
                "https://accounts.google.com/o/oauth2/auth",
                PortalTab.ILMU2,
            ),
        )
        assertTrue(
            PortalOriginGuard.isNavigationAllowed(
                "https://accounts.youtube.com/accounts/SetSID?ssdc=1&continue=https%3A%2F%2Faccounts.google.com%2F",
                PortalTab.ILMU2,
            ),
        )
        assertTrue(
            PortalOriginGuard.isNavigationAllowed(
                "https://accounts.google.com/o/oauth2/auth#fragment",
                PortalTab.ILMU2,
            ),
        )
        assertFalse(
            PortalOriginGuard.isNavigationAllowed(
                "https://sso.upnjatim.ac.id/cas/login",
                PortalTab.SIAMIK,
            ),
        )
        assertFalse(
            PortalOriginGuard.isNavigationAllowed(
                "https://accounts.google.com/o/oauth2/auth",
                PortalTab.SIAMIK,
            ),
        )
        assertFalse(
            PortalOriginGuard.isNavigationAllowed(
                "https://example.com/",
                PortalTab.ILMU2,
            ),
        )
        assertFalse(
            PortalOriginGuard.isNavigationAllowed(
                "http://siamik.upnjatim.ac.id/html/siamik/main2.asp",
                PortalTab.SIAMIK,
            ),
        )
    }

    @Test
    fun injectionKindRequiresExactAllowedPages() {
        assertEquals(
            InjectionKind.ILMU2_EXTRACT,
            PortalOriginGuard.injectionKind("https://ilmu2.upnjatim.ac.id/my/courses.php"),
        )
        assertEquals(
            InjectionKind.SIAMIK_EXTRACT,
            PortalOriginGuard.injectionKind("https://siamik.upnjatim.ac.id/html/siamik/main2.asp"),
        )
        assertEquals(
            InjectionKind.SIAMIK_AUTOFILL,
            PortalOriginGuard.injectionKind("https://siamik.upnjatim.ac.id/html/siamik/login2023.asp"),
        )
        assertNull(PortalOriginGuard.injectionKind("https://sso.upnjatim.ac.id/cas/login"))
        assertNull(PortalOriginGuard.injectionKind("https://accounts.google.com/"))
        assertNull(PortalOriginGuard.injectionKind("https://example.com/"))
    }
}
