package id.eelmoo.app.ui.schedule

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
class ScheduleAvatarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun avatarAppearsInHeaderAndOpensProfile() {
        var openedProfile = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                ScheduleScreen(
                    state = ScheduleUiState(profileName = "Sari Uji"),
                    onSelectSemester = {},
                    onOpenEditor = {},
                    onImportKrs = {},
                    onOpenProfile = { openedProfile = true },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Buka profil Sari Uji").assertIsDisplayed().performClick()
        assertTrue(openedProfile)
    }
}
