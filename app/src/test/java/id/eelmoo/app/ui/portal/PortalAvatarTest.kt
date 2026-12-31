package id.eelmoo.app.ui.portal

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
class PortalAvatarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun avatarAppearsInHeaderAndOpensProfile() {
        var openedProfile = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                PortalScreen(
                    state = PortalUiState(profileName = "Sari Uji"),
                    onSelectTab = {},
                    onRefresh = {},
                    onSyncIlmu2 = {},
                    onRequestKrs = {},
                    onRequestProfile = {},
                    onDismissError = {},
                    onDismissHint = {},
                    onRememberClick = {},
                    onOpenSettings = {},
                    onOpenWizard = {},
                    onOpenProfile = { openedProfile = true },
                    onConsentAccept = {},
                    onConsentDismiss = {},
                    onSaveCredentials = { _, _ -> },
                    onDismissCredentialDialog = {},
                    onPayload = {},
                    onPageVisited = {},
                    onWebError = {},
                    autofillScriptFor = { _, _ -> null },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Buka profil Sari Uji").assertIsDisplayed().performClick()
        assertTrue(openedProfile)
    }
}
