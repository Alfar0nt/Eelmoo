package id.eelmoo.app.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.components.LoadingState
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Assert.assertTrue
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

    @Test
    fun setupChecklistCardSitsAboveAnnouncementsAndRoutesByItem() {
        var openedPortal = false
        var openedJadwal = false
        setBeranda(
            openDeadlineCount = 1,
            setup = listOf(
                setupItem(SetupChecklist.SIAMIK_LOGIN_SYNC),
                setupItem(SetupChecklist.SCHEDULE),
            ),
            onOpenPortal = { openedPortal = true },
            onOpenJadwal = { openedJadwal = true },
        )

        composeRule.onNodeWithText("Mulai dari sini").assertIsDisplayed()
        composeRule.onNodeWithText(SetupChecklist.SCHEDULE_HINT).assertIsDisplayed()

        composeRule.onNodeWithText("Login & sinkron SIAMIK").performClick()
        assertTrue(openedPortal)
        composeRule.onNodeWithText("Atur jadwal kuliah").performClick()
        assertTrue(openedJadwal)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w390dp-h1600dp")
    fun setupChecklistCardRendersAboveAnnouncementsSection() {
        setBeranda(openDeadlineCount = 1, setup = listOf(setupItem(SetupChecklist.SCHEDULE)))

        val cardTop = composeRule.onNodeWithText("Mulai dari sini").getUnclippedBoundsInRoot().top
        val announcementsTop = composeRule.onNodeWithText("Pengumuman").getUnclippedBoundsInRoot().top
        assertTrue(cardTop < announcementsTop)
    }

    @Test
    fun setupChecklistCardHiddenWhenComplete() {
        setBeranda(openDeadlineCount = 1, setup = emptyList())

        composeRule.onNodeWithText("Mulai dari sini").assertDoesNotExist()
    }

    private fun setupItem(key: String) = when (key) {
        SetupChecklist.SIAMIK_LOGIN_SYNC ->
            SetupItem(key, "Login & sinkron SIAMIK", done = false)
        else ->
            SetupItem(key, "Atur jadwal kuliah", done = false, hint = SetupChecklist.SCHEDULE_HINT)
    }

    private fun setBeranda(
        openDeadlineCount: Int,
        setup: List<SetupItem> = emptyList(),
        onOpenPortal: () -> Unit = {},
        onOpenJadwal: () -> Unit = {},
    ) {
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
                        setup = setup,
                        loading = LoadingState(isInitialLoading = false),
                    ),
                    onRefresh = {},
                    onOpenSettings = {},
                    onOpenJadwal = onOpenJadwal,
                    onOpenAkademik = {},
                    onOpenPortal = onOpenPortal,
                )
            }
        }
    }
}
