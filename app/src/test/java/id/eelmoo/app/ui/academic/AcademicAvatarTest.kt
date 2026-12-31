package id.eelmoo.app.ui.academic

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.data.entity.ProfileEntity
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
class AcademicAvatarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun avatarReplacesProfileCardAndOpensProfile() {
        var openedProfile = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                AcademicScreen(
                    state = AcademicUiState(
                        profile = ProfileEntity(
                            nama = "Sari Uji",
                            npm = "21083010001",
                            prodi = "Informatika",
                            updatedAt = 0,
                        ),
                    ),
                    onOpenProfile = { openedProfile = true },
                    onOpenRoadmap = {},
                    onStartNewSemester = {},
                    onOpenArchive = {},
                    onImportKrs = {},
                    onOpenSettings = {},
                    onOpenHistory = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Buka profil Sari Uji").assertIsDisplayed().performClick()
        assertTrue(openedProfile)
        composeRule.onNodeWithText("Ubah profil").assertDoesNotExist()
        composeRule.onNodeWithText("Profil").assertDoesNotExist()
    }
}
