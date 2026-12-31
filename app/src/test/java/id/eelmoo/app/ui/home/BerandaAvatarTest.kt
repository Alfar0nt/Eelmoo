package id.eelmoo.app.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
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
class BerandaAvatarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun avatarAppearsTopRightAndOpensProfileAlongsideSettings() {
        var openedProfile = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                BerandaScreen(
                    state = BerandaUiState(profileName = "Sari Uji"),
                    onMarkDone = { _, _ -> },
                    onRefresh = {},
                    onOpenSettings = {},
                    onOpenJadwal = {},
                    onOpenAkademik = {},
                    onOpenProfile = { openedProfile = true },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Buka profil Sari Uji").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Buka pengaturan").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Buka profil Sari Uji").performClick()
        assertTrue(openedProfile)
    }
}
