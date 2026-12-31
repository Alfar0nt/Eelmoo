package id.eelmoo.app.ui.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class OnboardingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setOnboarding(
        onFinish: () -> Unit,
        onOpenRepo: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            EelmooTheme(
                style = VisualStyle.APPLE_LIKE,
                mode = ThemeMode.LIGHT,
                dynamicColor = false,
            ) {
                OnboardingScreen(onFinish = onFinish, onOpenRepo = onOpenRepo)
            }
        }
    }

    @Test
    fun skipFinishesOnFirstPage() {
        var finished = false
        setOnboarding(onFinish = { finished = true })

        composeRule.onNodeWithText("Selamat datang di Eelmoo").assertIsDisplayed()
        composeRule.onNodeWithText("Lewati").performClick()

        assertTrue(finished)
    }

    @Test
    fun pagesAdvanceShowCreatorRepoAndFinishWithMulai() {
        var finished = false
        var openedUrl: String? = null
        setOnboarding(
            onFinish = { finished = true },
            onOpenRepo = { openedUrl = it },
        )

        composeRule.onNodeWithText("Lanjut").performClick()
        composeRule.onNodeWithText("Semua kuliah dalam satu tempat").assertIsDisplayed()

        composeRule.onNodeWithText("Lanjut").performClick()
        composeRule.onNodeWithText("Dibuat oleh Dhiar Harianto · SIFO 25").assertIsDisplayed()
        composeRule.onNodeWithText("Buka repositori GitHub").performClick()
        assertEquals(EELMOO_REPO_URL, openedUrl)

        composeRule.onNodeWithText("Lanjut").performClick()
        composeRule.onNodeWithText("Catatan penting").assertIsDisplayed()
        assertFalse(finished)
        composeRule.onNodeWithText("Mulai").performClick()

        assertTrue(finished)
    }
}
