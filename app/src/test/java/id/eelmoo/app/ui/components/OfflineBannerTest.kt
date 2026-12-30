package id.eelmoo.app.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflineBannerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun offlineBannerShowsExactIndonesianCopyWhenOffline() {
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                OfflineBanner(visible = true)
            }
        }

        composeRule.onNodeWithText("Mode Offline — menampilkan data tersimpan").assertIsDisplayed()
    }

    @Test
    fun offlineBannerIsHiddenWhenOnline() {
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                OfflineBanner(visible = false)
            }
        }

        composeRule.onNodeWithText("Mode Offline — menampilkan data tersimpan").assertDoesNotExist()
    }
}
