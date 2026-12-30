package id.eelmoo.app.portal

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiamikAutofillScriptTest {
    @Test
    fun jsonEscapesQuotesAndScriptTerminators() {
        val script = SiamikAutofillScript.build(
            npm = "npm\"quote",
            password = "pass</script>word",
            nonce = "nonce-1",
        )

        assertTrue(script.contains("\\\"quote"))
        assertFalse(script.contains("</script>"))
        assertTrue(script.contains("\\u003c/script"))
    }

    @Test
    fun setsValuesDispatchesEventsFocusesCaptchaAndNeverSubmits() {
        val script = SiamikAutofillScript.build("21083010001", "rahasia", "nonce-2")

        assertTrue(script.contains(SiamikAutofillSelectors.NPM))
        assertTrue(script.contains(SiamikAutofillSelectors.PASSWORD))
        assertTrue(script.contains(SiamikAutofillSelectors.CAPTCHA))
        assertTrue(script.contains("dispatchEvent(new Event('input'"))
        assertTrue(script.contains("dispatchEvent(new Event('change'"))
        assertTrue(script.contains(".focus()"))
        assertFalse(script.contains("form.submit"))
        assertFalse(script.contains("requestSubmit"))
    }

    @Test
    fun nonceGuardPreventsReplayOverwrite() {
        val script = SiamikAutofillScript.build("21083010001", "rahasia", "nonce-3")

        assertTrue(script.contains("data-eelmoo-autofill-nonce"))
        assertTrue(script.contains("=== nonce"))
        assertTrue(script.contains("setAttribute"))
    }
}
