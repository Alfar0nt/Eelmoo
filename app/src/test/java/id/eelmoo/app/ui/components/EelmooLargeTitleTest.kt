package id.eelmoo.app.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EelmooLargeTitleTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun neoUppercasesEyebrowAndTitle() {
        composeRule.setContent {
            EelmooTheme(
                style = VisualStyle.NEO_BRUTALISM,
                mode = ThemeMode.LIGHT,
                dynamicColor = false,
            ) {
                EelmooLargeTitle(title = "Beranda", eyebrow = "Ringkasan hari ini")
            }
        }

        composeRule.onNodeWithText("RINGKASAN HARI INI").assertIsDisplayed()
        composeRule.onNodeWithText("BERANDA").assertIsDisplayed()
    }

    @Test
    fun appleKeepsTitleCase() {
        composeRule.setContent {
            EelmooTheme(
                style = VisualStyle.APPLE_LIKE,
                mode = ThemeMode.DARK,
                dynamicColor = false,
            ) {
                EelmooLargeTitle(title = "Beranda", eyebrow = "Ringkasan hari ini")
            }
        }

        composeRule.onNodeWithText("Ringkasan hari ini").assertIsDisplayed()
        composeRule.onNodeWithText("Beranda").assertIsDisplayed()
    }
}
