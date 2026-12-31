package id.eelmoo.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FeedbackHostTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun hostShowsSuccessMessageFromBus() {
        val bus = FeedbackBus()
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                Box {
                    FeedbackHost(bus = bus)
                }
            }
        }

        composeRule.runOnIdle { bus.success("Profil tersimpan") }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Profil tersimpan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Profil tersimpan").assertIsDisplayed()
    }

    @Test
    fun errorActionInvokesRetryCallback() {
        val bus = FeedbackBus()
        var retried = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.LIGHT, dynamicColor = false) {
                Box {
                    FeedbackHost(bus = bus)
                }
            }
        }

        composeRule.runOnIdle {
            bus.error("Gagal menyimpan", retryLabel = "Coba lagi", onRetry = { retried = true })
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Gagal menyimpan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Gagal menyimpan").assertIsDisplayed()
        composeRule.onNodeWithText("Coba lagi").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(retried)
    }
}
