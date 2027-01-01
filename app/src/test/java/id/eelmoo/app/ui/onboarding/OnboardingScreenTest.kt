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
        repeat(ONBOARDING_PAGE_COUNT - 1) { composeRule.onNodeWithText("Lanjut").performClick() }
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
    fun pageCounterCountsFourPages() {
        setOnboarding(onFinish = {})

        composeRule.onNodeWithText("01 / 04").assertIsDisplayed()
        composeRule.onNodeWithText("Lanjut").performClick()
        composeRule.onNodeWithText("02 / 04").assertIsDisplayed()
    }

    @Test
    fun skipAndNextOnlyOnFirstPageWhileBackAppearsFromSecondPage() {
        setOnboarding(onFinish = {})

        composeRule.onNodeWithText("Lewati").assertIsDisplayed()
        composeRule.onNodeWithText("Kembali").assertDoesNotExist()

        composeRule.onNodeWithText("Lanjut").performClick()
        composeRule.onNodeWithText("Semua kuliah dalam satu tempat").assertIsDisplayed()
        composeRule.onNodeWithText("Lewati").assertDoesNotExist()
        composeRule.onNodeWithText("Kembali").assertIsDisplayed()

        composeRule.onNodeWithText("Kembali").performClick()
        composeRule.onNodeWithText("Selamat datang di Eelmoo").assertIsDisplayed()
    }

    @Test
    fun creatorDisclaimerAndLinksShareOnePage() {
        var openedUrl: String? = null
        setOnboarding(onFinish = {}, onOpenRepo = { openedUrl = it })

        repeat(2) { composeRule.onNodeWithText("Lanjut").performClick() }

        composeRule.onNodeWithText("03 / 04").assertIsDisplayed()
        composeRule.onNodeWithText("Dibuat oleh Dhiar Harianto · SIFO 25").assertIsDisplayed()
        composeRule.onNodeWithText("Notice", ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithText("Buka repositori GitHub").performClick()
        assertEquals(EELMOO_REPO_URL, openedUrl)
        composeRule.onNodeWithText("Kembali").assertIsDisplayed()
    }

    @Test
    fun pagesAdvanceAndFinishWithMulaiOnLegalPage() {
        var finished = false
        setOnboarding(onFinish = { finished = true })

        advanceToLegalPage()
        composeRule.onNodeWithText("04 / 04").assertIsDisplayed()
        composeRule.onNodeWithText("Kembali").assertIsDisplayed()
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
