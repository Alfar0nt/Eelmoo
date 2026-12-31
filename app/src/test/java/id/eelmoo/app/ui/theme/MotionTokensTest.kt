package id.eelmoo.app.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTokensTest {
    @Test
    fun durationsAreOrdered() {
        assertTrue(MotionTokens.FAST_MS > 0)
        assertTrue(MotionTokens.STANDARD_MS > MotionTokens.FAST_MS)
        assertTrue(MotionTokens.SLOW_MS > MotionTokens.STANDARD_MS)
    }
}
