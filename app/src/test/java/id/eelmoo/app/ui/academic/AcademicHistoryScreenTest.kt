package id.eelmoo.app.ui.academic

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.eelmoo.app.data.entity.SiamikPresensiEntity
import id.eelmoo.app.data.entity.SiamikTranscriptEntity
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.ui.theme.EelmooTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class AcademicHistoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyStateShowsSyncShortcutAndBackWorks() {
        var synced = false
        var backed = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                AcademicHistoryScreen(
                    state = AcademicHistoryUiState(),
                    onBack = { backed = true },
                    onSyncSiamik = { synced = true },
                )
            }
        }

        composeRule.onNodeWithText("Belum ada data SIAMIK").assertIsDisplayed()
        composeRule.onNodeWithText("Sinkronkan SIAMIK").performClick()
        composeRule.onNodeWithContentDescription("Kembali ke akademik").performClick()
        assertTrue(synced)
        assertTrue(backed)
    }

    @Test
    fun populatedHistoryShowsSummaryTabsAndReadOnlyRows() {
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                AcademicHistoryScreen(
                    state = populatedState(),
                    onBack = {},
                    onSyncSiamik = {},
                )
            }
        }

        composeRule.onNodeWithText("Riwayat Akademik").assertIsDisplayed()
        composeRule.onNodeWithText("3,30").assertIsDisplayed()
        composeRule.onNodeWithText("10").assertIsDisplayed()
        composeRule.onNodeWithText("80%").assertIsDisplayed()
        composeRule.onNodeWithText("Semester 1").assertIsDisplayed()
        composeRule.onNodeWithText("IPS 3,50").assertIsDisplayed()
        composeRule.onNodeWithText("Algoritma").assertIsDisplayed()

        composeRule.onNode(hasText("Transkrip") and hasClickAction()).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Catatan: Ujian ulang").assertIsDisplayed()
        composeRule.onNodeWithText("Kredit 4 · N×K 12").assertIsDisplayed()

        composeRule.onNode(hasText("Presensi") and hasClickAction()).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Basis Data").assertIsDisplayed()
        composeRule.onNodeWithText("Kelas A · Kehadiran 80%").assertIsDisplayed()
    }

    @Test
    fun academicScreenShowsSummaryAndOpensHistoryEntry() {
        var opened = false
        composeRule.setContent {
            EelmooTheme(mode = ThemeMode.DARK, dynamicColor = false) {
                AcademicScreen(
                    state = AcademicUiState(siamikHistory = populatedState()),
                    onOpenProfile = {},
                    onOpenRoadmap = {},
                    onStartNewSemester = {},
                    onOpenArchive = {},
                    onImportKrs = {},
                    onOpenSettings = {},
                    onOpenHistory = { opened = true },
                )
            }
        }

        composeRule.onNodeWithText("Ringkasan Akademik").assertIsDisplayed()
        composeRule.onNodeWithText("3,30").assertIsDisplayed()
        composeRule.onNodeWithText("Buka Riwayat Akademik").performClick()
        assertTrue(opened)
    }

    private fun populatedState(): AcademicHistoryUiState = buildAcademicHistoryUiState(
        transcript = listOf(
            SiamikTranscriptEntity(
                key = "1-SI101", semester = "1", code = "SI101", courseName = "Algoritma",
                sks = 3.0, grade = "A", credit = 4.0, weighted = 12.0,
                note = "Ujian ulang", syncedAt = 1L,
            ),
            SiamikTranscriptEntity(
                key = "1-SI102", semester = "1", code = "SI102", courseName = "Basis Data",
                sks = 3.0, grade = "B", credit = 3.0, weighted = 9.0, note = null, syncedAt = 1L,
            ),
            SiamikTranscriptEntity(
                key = "2-SI201", semester = "2", code = "SI201", courseName = "Jaringan",
                sks = 4.0, grade = "B", credit = 3.0, weighted = 12.0, note = null, syncedAt = 1L,
            ),
        ),
        presensi = listOf(
            SiamikPresensiEntity(
                key = "SI102", code = "SI102", courseName = "Basis Data", sks = 3.0,
                className = "A", attendanceText = "80%", attendancePercent = 80.0, syncedAt = 1L,
            ),
        ),
    )
}
