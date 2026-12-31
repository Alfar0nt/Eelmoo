package id.eelmoo.app.ui.krs

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
class KrsImportPriorityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun siamikCtaIsPrimaryAndBeforeUploadAndManual() {
        var openedSiamik = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                KrsImportScreen(
                    state = KrsImportUiState(),
                    onBack = {},
                    onOpenSiamik = { openedSiamik = true },
                    onImport = {},
                    onUpdateRow = { _, _ -> },
                    onAddRow = {},
                    onRemoveRow = {},
                    onSave = {},
                    onConfirmPairing = {},
                    onDismissPairing = {},
                    onClearError = {},
                )
            }
        }

        val siamik = composeRule.onNodeWithText("Tarik KRS dari SIAMIK")
        val pdf = composeRule.onNodeWithText("Pilih PDF KRS")
        val image = composeRule.onNodeWithText("Pilih gambar KRS")
        val manual = composeRule.onNodeWithText("Tambah baris manual")

        siamik.assertIsDisplayed()
        pdf.assertIsDisplayed()
        image.assertIsDisplayed()
        manual.assertIsDisplayed()
        assertTrue(
            siamik.fetchSemanticsNode().boundsInRoot.top <
                pdf.fetchSemanticsNode().boundsInRoot.top,
        )
        assertTrue(
            image.fetchSemanticsNode().boundsInRoot.top <
                manual.fetchSemanticsNode().boundsInRoot.top,
        )

        siamik.performClick()
        composeRule.waitForIdle()
        assertTrue(openedSiamik)
    }
}