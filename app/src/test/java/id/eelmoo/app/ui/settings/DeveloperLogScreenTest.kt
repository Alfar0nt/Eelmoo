package id.eelmoo.app.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.core.debug.DebugLog
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class DeveloperLogScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() = DebugLog.clear()

    @After
    fun tearDown() = DebugLog.clear()

    @Test
    fun entryIsRedactedAndClearActionEmptiesLog() {
        DebugLog.record("PORTAL", "page-start url=https://user:pass@example.com/path?token=secret")
        composeRule.setContent {
            EelmooTheme(style = VisualStyle.NEO_BRUTALISM, mode = ThemeMode.DARK, dynamicColor = false) {
                DeveloperLogScreen(onBack = {})
            }
        }

        composeRule.onNodeWithText("page-start url=https://example.com/path").assertIsDisplayed()
        composeRule.onNodeWithText("PORTAL").assertIsDisplayed()
        composeRule.onNodeWithText("BERSIHKAN").performClick()
        composeRule.waitForIdle()

        assertTrue(DebugLog.entries.value.isEmpty())
        composeRule.onNodeWithText("Belum ada log").assertIsDisplayed()
    }
}
