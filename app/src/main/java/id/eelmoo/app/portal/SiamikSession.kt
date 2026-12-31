package id.eelmoo.app.portal

object SiamikSession {
    const val SIAMIK_LOGIN_URL = "https://siamik.upnjatim.ac.id/html/siamik/login2023.asp"
    fun hasCookie(cookieHeader: String?): Boolean =
        cookieHeader.orEmpty()
            .split(';')
            .any { part ->
                val trimmed = part.trim()
                val separator = trimmed.indexOf('=')
                if (separator <= 0) return@any false
                val name = trimmed.substring(0, separator).trim()
                val value = trimmed.substring(separator + 1).trim()
                value.isNotBlank() &&
                    !name.startsWith("ASPSESSIONID", ignoreCase = true)
            }

    fun startUrl(cookieHeader: String?, requestedUrl: String): String =
        if (hasCookie(cookieHeader)) requestedUrl else SIAMIK_LOGIN_URL
}