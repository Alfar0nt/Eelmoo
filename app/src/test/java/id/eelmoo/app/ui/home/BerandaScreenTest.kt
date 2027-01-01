package id.eelmoo.app.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.components.LoadingState
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h844dp")
class BerandaScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun deadlineCardHasNoMarkDoneButton() {
        setBeranda(openDeadlineCount = 1)

        composeRule.onNodeWithText("TANDAI SELESAI").assertDoesNotExist()
        composeRule.onNodeWithText("Laporan Praktikum").assertIsDisplayed()
        composeRule.onNodeWithText("Basis Data").assertIsDisplayed()
    }

    @Test
    fun announcementsHeaderVisibleWithoutScrollWithTwoDeadlines() {
        setBeranda(openDeadlineCount = 2)

        composeRule.onNodeWithText("Pengumuman").assertIsDisplayed()
    }

    private fun setBeranda(openDeadlineCount: Int) {
        composeRule.setContent {
            EelmooTheme(
                style = VisualStyle.APPLE_LIKE,
                mode = ThemeMode.LIGHT,
                dynamicColor = false,
            ) {
                BerandaScreen(
                    state = BerandaUiState(
                        todayClasses = emptyList(),
                        nearestDeadline = DeadlineUi(
                            id = 42,
                            title = "Laporan Praktikum",
                            courseName = "Basis Data",
                            dueLabel = "2 Jan, 23.59",
                            timeLabel = "23.59",
                            url = null,
                            overdue = false,
                        ),
                        openDeadlineCount = openDeadlineCount,
                        announcements = listOf(
                            AnnouncementUi(
                                id = "a1",
                                title = "Pengumuman Akademik",
                                body = "Isi pengumuman",
                                publishedAt = 0,
                            ),
                        ),
                        profileName = "Sari Uji",
                        profilePrompt = false,
                        loading = LoadingState(isInitialLoading = false),
                    ),
                    onRefresh = {},
                    onOpenSettings = {},
                    onOpenJadwal = {},
                    onOpenAkademik = {},
                )
            }
        }
    }
}
