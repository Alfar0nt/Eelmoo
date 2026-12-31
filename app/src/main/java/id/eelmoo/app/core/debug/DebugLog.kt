package id.eelmoo.app.core.debug

import java.util.ArrayDeque
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DebugLogEntry(
    val timestamp: Long,
    val category: String,
    val message: String,
)

/**
 * In-memory developer log. Always records while the process is alive; Developer mode
 * only gates visibility in Settings. Never persists, never writes Logcat, never uploads.
 */
object DebugLog {
    const val MAX_ENTRIES = 200
    const val MAX_MESSAGE_LENGTH = 500
    const val MAX_CATEGORY_LENGTH = 64

    private val lock = Any()
    private val buffer = ArrayDeque<DebugLogEntry>()
    private val _entries = MutableStateFlow<List<DebugLogEntry>>(emptyList())
    val entries: StateFlow<List<DebugLogEntry>> = _entries.asStateFlow()

    fun record(category: String, message: String) {
        val entry = DebugLogEntry(
            timestamp = System.currentTimeMillis(),
            category = category.trim().take(MAX_CATEGORY_LENGTH).ifEmpty { "APP" },
            message = DebugLogRedactor.redact(message),
        )
        synchronized(lock) {
            if (buffer.size >= MAX_ENTRIES) buffer.removeFirst()
            buffer.addLast(entry)
            _entries.value = buffer.toList()
        }
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            _entries.value = emptyList()
        }
    }
}

object DebugLogRedactor {
    private val URL = Regex("""https?://[^\s<>"']+""")
    private val SECRET = Regex(
        """(?i)["']?\b(password|pass|pwd|npm|token|access_token|refresh_token|id_token|authorization|cookie|set-cookie|captcha|cap|secret|api[_-]?key)\b["']?\s*[:=]\s*("[^"]*"|'[^']*'|[^\s,;]+)""",
    )
    private val BEARER = Regex("""(?i)\bBearer\s+[A-Za-z0-9._~+/=-]+""")
    private val HTML = Regex("""(?s)<[^>]+>""")

    fun redact(message: String): String {
        if (HTML.containsMatchIn(message)) return "[redacted-html]"
        var safe = message
        safe = safe.replace(URL) { redactUrl(it.value) }
        safe = safe.replace(BEARER, "Bearer [redacted]")
        safe = safe.replace(SECRET) { match ->
            val key = match.groupValues[1]
            "$key=[redacted]"
        }
        if (safe.length > DebugLog.MAX_MESSAGE_LENGTH) {
            safe = safe.take(DebugLog.MAX_MESSAGE_LENGTH) + "…"
        }
        return safe
    }

    private fun redactUrl(raw: String): String {
        val withoutQuery = raw.substringBefore('#').substringBefore('?')
        val schemeEnd = withoutQuery.indexOf("://").let { if (it < 0) return raw else it + 3 }
        val scheme = withoutQuery.substring(0, schemeEnd)
        val rest = withoutQuery.substring(schemeEnd)
        val slash = rest.indexOf('/')
        val authority = if (slash >= 0) rest.substring(0, slash) else rest
        val path = if (slash >= 0) rest.substring(slash) else ""
        val host = authority.substringAfterLast('@')
        return scheme + host + path
    }
}
