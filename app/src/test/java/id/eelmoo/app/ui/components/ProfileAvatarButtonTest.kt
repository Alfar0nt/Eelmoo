package id.eelmoo.app.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileAvatarButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun initialsUseFirstLettersOfFirstTwoWords() {
        assertEquals("SU", profileInitials("Sari Uji"))
        assertEquals("B", profileInitials("Budi"))
        assertEquals("SN", profileInitials("  siti   nur  aini "))
        assertEquals("?", profileInitials("   "))
    }

    @Test
    fun avatarShowsInitialsIndonesianDescriptionAndOpensProfile() {
        var clicked = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                ProfileAvatarButton(name = "Sari Uji", onClick = { clicked = true })
            }
        }

        composeRule.onNodeWithText("SU").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Buka profil Sari Uji").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    fun emptyProfileUsesFallbackInitialsAndGenericDescription() {
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                ProfileAvatarButton(name = "", onClick = {})
            }
        }

        composeRule.onNodeWithText("?").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Buka profil").assertIsDisplayed()
    }
}
