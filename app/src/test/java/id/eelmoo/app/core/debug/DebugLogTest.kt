package id.eelmoo.app.core.debug

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DebugLogTest {
    @Before
    fun setUp() = DebugLog.clear()

    @After
    fun tearDown() = DebugLog.clear()

    @Test
    fun ringKeepsNewestTwoHundredInOrder() {
        repeat(205) { index -> DebugLog.record("TEST", "m$index") }

        val entries = DebugLog.entries.value
        assertEquals(DebugLog.MAX_ENTRIES, entries.size)
        assertEquals("m5", entries.first().message)
        assertEquals("m204", entries.last().message)
    }

    @Test
    fun clearRemovesAllEntries() {
        DebugLog.record("TEST", "one")
        DebugLog.record("TEST", "two")

        DebugLog.clear()

        assertTrue(DebugLog.entries.value.isEmpty())
    }

    @Test
    fun urlQueryFragmentAndUserInfoAreRemoved() {
        DebugLog.record(
            "NET",
            "page-start url=https://user:pass@example.com/path?token=abc#frag",
        )

        val message = DebugLog.entries.value.single().message
        assertEquals("page-start url=https://example.com/path", message)
        assertFalse(message.contains("user"))
        assertFalse(message.contains("pass"))
        assertFalse(message.contains("token"))
        assertFalse(message.contains("frag"))
    }

    @Test
    fun credentialsCaptchaAndBearerTokensAreRedacted() {
        DebugLog.record(
            "AUTH",
            "password=hunter2 npm=21083010001 captcha=AB12 Authorization: Bearer abc.def",
        )

        val message = DebugLog.entries.value.single().message
        assertFalse(message.contains("hunter2"))
        assertFalse(message.contains("21083010001"))
        assertFalse(message.contains("AB12"))
        assertFalse(message.contains("abc.def"))
        assertTrue(message.contains("[redacted]"))
    }

    @Test
    fun htmlPayloadIsFullyRedacted() {
        DebugLog.record("PAGE", "<html><body>secret</body></html>")

        assertEquals("[redacted-html]", DebugLog.entries.value.single().message)
    }

    @Test
    fun longMessagesAreTruncated() {
        DebugLog.record("TEST", "a".repeat(DebugLog.MAX_MESSAGE_LENGTH + 100))

        val message = DebugLog.entries.value.single().message
        assertEquals(DebugLog.MAX_MESSAGE_LENGTH + 1, message.length)
        assertTrue(message.endsWith("…"))
    }
}
