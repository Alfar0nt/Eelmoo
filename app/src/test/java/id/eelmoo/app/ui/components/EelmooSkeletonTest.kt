package id.eelmoo.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EelmooSkeletonTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun skeletonListExposesOneLabelAndPerItemSlots() {
        composeRule.setContent {
            EelmooTheme(style = VisualStyle.NEO_BRUTALISM, mode = ThemeMode.DARK, dynamicColor = false) {
                EelmooSkeletonList(
                    modifier = Modifier,
                    label = "Memuat beranda",
                    itemCount = 3,
                ) { index ->
                    EelmooSkeleton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (index == 0) 24.dp else 64.dp),
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Memuat beranda").assertIsDisplayed()
    }

    @Test
    fun hiddenWebViewSkeletonAddsNoSemantics() {
        composeRule.setContent {
            EelmooTheme(style = VisualStyle.NEO_BRUTALISM, mode = ThemeMode.LIGHT, dynamicColor = false) {
                EelmooWebViewSkeleton(visible = false)
            }
        }

        composeRule.onNodeWithContentDescription("Memuat halaman").assertDoesNotExist()
    }
}
