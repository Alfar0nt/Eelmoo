package id.eelmoo.app.portal

object SiamikSession {
    const val SIAMIK_LOGIN_URL = "https://siamik.upnjatim.ac.id/html/siamik/login2023.asp"
    fun hasCookie(cookieHeader: String?): Boolean =
        cookieHeader.orEmpty()
            .split(';')
            .any { part ->
                val trimmed = part.trim()
                val separator = trimmed.indexOf('=')
                separator > 0 && trimmed.substring(separator + 1).isNotBlank()
            }

    fun startUrl(cookieHeader: String?, requestedUrl: String): String =
        if (hasCookie(cookieHeader)) requestedUrl else SIAMIK_LOGIN_URL
}