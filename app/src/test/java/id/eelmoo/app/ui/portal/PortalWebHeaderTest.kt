package id.eelmoo.app.ui.portal

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.portal.PortalTab
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PortalWebHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun headerShowsBackReloadAndSyncWithLabels() {
        var back = 0
        var reload = 0
        var sync = 0
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                PortalWebHeader(
                    tab = PortalTab.SIAMIK,
                    syncing = false,
                    onBack = { back++ },
                    onReload = { reload++ },
                    onSync = { sync++ },
                )
            }
        }

        composeRule.onNodeWithText("SIAMIK").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Kembali ke Portal").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("Muat ulang halaman").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("Sinkronkan data").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Reload").assertIsDisplayed()
        assertEquals(1, back)
        assertEquals(1, reload)
        assertEquals(1, sync)
    }

    @Test
    fun syncingDisablesSyncButtonAndChangesLabel() {
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.LIGHT, dynamicColor = false) {
                PortalWebHeader(
                    tab = PortalTab.ILMU2,
                    syncing = true,
                    onBack = {},
                    onReload = {},
                    onSync = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Sinkronkan data").assertIsNotEnabled()
        composeRule.onNodeWithText("Sinkron…").assertIsDisplayed()
    }
}
