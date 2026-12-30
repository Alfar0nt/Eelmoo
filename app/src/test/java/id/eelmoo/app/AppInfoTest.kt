package id.eelmoo.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppInfoTest {
    @Test
    fun applicationIdIsLocked() {
        assertEquals("id.eelmoo.app", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun versionCodeStartsAtOne() {
        assertEquals(1, BuildConfig.VERSION_CODE)
    }
}
