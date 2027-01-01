package id.eelmoo.app.ui.onboarding

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.legal.LegalDocument
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        onOpenLegal: (LegalDocument) -> Unit = {},
        startAtLegal: Boolean = false,
    ) {
        composeRule.setContent {
            EelmooTheme(
                style = VisualStyle.APPLE_LIKE,
                mode = ThemeMode.LIGHT,
                dynamicColor = false,
            ) {
                OnboardingScreen(
                    onFinish = onFinish,
                    onOpenRepo = onOpenRepo,
                    onOpenLegal = onOpenLegal,
                    startAtLegal = startAtLegal,
                )
            }
        }
    }

    private fun advanceToLegalPage() {
        repeat(4) { composeRule.onNodeWithText("Lanjut").performClick() }
    }

    @Test
    fun wordmarkRemovedSoNoDuplicateEelmooOnPageOne() {
        setOnboarding(onFinish = {})

        composeRule.onNodeWithText("Selamat datang di Eelmoo").assertIsDisplayed()
        composeRule.onAllNodesWithText("EELMOO").assertCountEquals(0)
    }

    @Test
    fun skipJumpsToLegalPageInsteadOfFinishing() {
        var finished = false
        setOnboarding(onFinish = { finished = true })

        composeRule.onNodeWithText("Selamat datang di Eelmoo").assertIsDisplayed()
        composeRule.onNodeWithText("Lewati").performClick()

        assertFalse(finished)
        composeRule.onNodeWithText("Kebijakan Privasi", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Mulai").assertIsNotEnabled()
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
        composeRule.onNodeWithText("Lanjut").performClick()
        composeRule.onNodeWithText("Mulai").assertIsNotEnabled()

        composeRule.onAllNodes(isToggleable())[0].performClick()
        composeRule.onAllNodes(isToggleable())[1].performClick()
        composeRule.onNodeWithText("Mulai").assertIsEnabled()
        composeRule.onNodeWithText("Mulai").performClick()

        assertTrue(finished)
    }

    @Test
    fun mulaiDisabledUntilBothChecked() {
        var finished = false
        var openedLegal: LegalDocument? = null
        setOnboarding(
            onFinish = { finished = true },
            onOpenLegal = { openedLegal = it },
        )
        advanceToLegalPage()

        composeRule.onNodeWithText("Mulai").assertIsNotEnabled()
        composeRule.onNodeWithText("Mulai").performClick()
        assertFalse(finished)

        composeRule.onAllNodes(isToggleable())[0].performClick()
        composeRule.onNodeWithText("Mulai").assertIsNotEnabled()
        composeRule.onNodeWithText("Mulai").performClick()
        assertFalse(finished)

        composeRule.onAllNodes(isToggleable())[1].performClick()
        composeRule.onNodeWithText("Mulai").assertIsEnabled()
        composeRule.onNodeWithText("Mulai").performClick()

        assertTrue(finished)
        assertNull(openedLegal)
    }

    @Test
    fun existingUserWithoutLegalAcceptanceSeesLegalPageDirectly() {
        var finished = false
        setOnboarding(onFinish = { finished = true }, startAtLegal = true)

        composeRule.onNodeWithText("Kebijakan Privasi", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Mulai").assertIsNotEnabled()
        composeRule.onAllNodes(isToggleable())[0].performClick()
        composeRule.onAllNodes(isToggleable())[1].performClick()
        composeRule.onNodeWithText("Mulai").performClick()
        assertTrue(finished)
    }
}
