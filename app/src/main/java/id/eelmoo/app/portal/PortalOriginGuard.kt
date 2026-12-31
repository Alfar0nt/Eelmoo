package id.eelmoo.app.portal

import java.net.URI

enum class PortalTab { ILMU2, SIAMIK }

enum class InjectionKind {
    ILMU2_THEME,
    ILMU2_EXTRACT,
    SIAMIK_THEME,
    SIAMIK_EXTRACT,
    SIAMIK_AUTOFILL,
}

object PortalOriginGuard {
    private const val ILMU2_HOST = "ilmu2.upnjatim.ac.id"
    private const val SIAMIK_HOST = "siamik.upnjatim.ac.id"
    private const val SSO_HOST = "sso.upnjatim.ac.id"
    private const val GOOGLE_HOST = "accounts.google.com"
    private const val GOOGLE_ACCOUNTS_HOST_ID = "accounts.google.co.id"
    private const val GOOGLE_YOUTUBE_HOST = "accounts.youtube.com"
    private const val SIAMIK_LOGIN_PATH = "/html/siamik/login2023.asp"
    const val SIAMIK_KRS_PATH = "/html/siamik/cetakKRS.asp"
    const val SIAMIK_PROFILE_PATH = "/html/siamik/main2.asp"
    const val SIAMIK_INDEX_PATH = "/html/siamik/index.asp"

    fun isAllowed(url: String?): Boolean {
        val uri = parse(url) ?: return false
        val host = uri.host?.lowercase() ?: return false
        return isSecure(uri) && host == ILMU2_HOST || isSecure(uri) && host == SIAMIK_HOST
    }

    fun isIlmu2(url: String?): Boolean {
        val uri = parse(url) ?: return false
        return isSecure(uri) && uri.host?.lowercase() == ILMU2_HOST
    }

    fun isSiamik(url: String?): Boolean {
        val uri = parse(url) ?: return false
        return isSecure(uri) && uri.host?.lowercase() == SIAMIK_HOST
    }

    fun isSiamikLogin(url: String?): Boolean {
        val uri = parse(url) ?: return false
        val host = uri.host?.lowercase() ?: return false
        return isSecure(uri) &&
            host == SIAMIK_HOST &&
            uri.path == SIAMIK_LOGIN_PATH &&
            uri.rawQuery == null &&
            uri.fragment == null
    }

    fun isNavigationAllowed(url: String?, tab: PortalTab): Boolean {
        val uri = parse(url) ?: return false
        if (!isSecureForNavigation(uri)) return false
        val host = uri.host?.lowercase() ?: return false
        return when (tab) {
            PortalTab.ILMU2 -> host == ILMU2_HOST ||
                host == SSO_HOST ||
                host == GOOGLE_HOST ||
                host == GOOGLE_ACCOUNTS_HOST_ID ||
                host == GOOGLE_YOUTUBE_HOST
            PortalTab.SIAMIK -> host == SIAMIK_HOST
        }
    }

    fun injectionKind(url: String?): InjectionKind? = when {
        isIlmu2(url) -> InjectionKind.ILMU2_EXTRACT
        isSiamikLogin(url) -> InjectionKind.SIAMIK_AUTOFILL
        isSiamik(url) -> InjectionKind.SIAMIK_EXTRACT
        else -> null
    }

    fun isSiamikPath(url: String?, path: String): Boolean {
        val uri = parse(url) ?: return false
        val host = uri.host?.lowercase() ?: return false
        return isSecure(uri) &&
            host == SIAMIK_HOST &&
            uri.path == path &&
            uri.rawQuery == null &&
            uri.fragment == null
    }

    private fun isSecure(uri: URI): Boolean =
        isSecureForNavigation(uri) && uri.fragment == null

    private fun isSecureForNavigation(uri: URI): Boolean =
        uri.scheme?.equals("https", ignoreCase = true) == true &&
            uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443)

    private fun parse(url: String?): URI? {
        if (url.isNullOrBlank()) return null
        return runCatching { URI(url) }.getOrNull()
    }
}
