package id.eelmoo.app.ui.portal

import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.entity.SiamikPresensiEntity
import id.eelmoo.app.data.entity.SiamikTranscriptEntity
import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.Ilmu2SyncRepository
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.data.repository.SiamikAcademicRepository
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import id.eelmoo.app.domain.model.Ilmu2DeadlinePayload
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsImportResult
import id.eelmoo.app.domain.model.RolloverResult
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.ScheduleItem
import id.eelmoo.app.domain.model.SiamikPresensiRow
import id.eelmoo.app.domain.model.SiamikTranscriptRow
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.portal.PortalPayloadValidator
import id.eelmoo.app.portal.PortalTab
import id.eelmoo.app.ui.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PortalSyncViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val mainUrl = "https://siamik.upnjatim.ac.id/html/siamik/main2.asp"

    private val fullPayloadJson = """
        {
          "profile": {"nama":"Mahasiswa Contoh","npm":"21083010001","prodi":"Informatika"},
          "krs": [{"kode":"SI231110","nama":"Sistem Informasi","sks":3,"kelas":"A","ruang":"G215"}],
          "presensi": [{"kode":"SI231110","nama":"Sistem Informasi","sks":3,"kelas":"A","kehadiran":"85%","persentase":85}],
          "transkrip": [{"semester":"1","kode":"SI231110","nama":"Sistem Informasi","sks":3,"nilai":"A","kredit":4,"nTimesK":12,"keterangan":"Lulus"}]
        }
    """.trimIndent()

    @Test
    fun fullSyncStoresDraftsAndHistoryWithoutSilentlySavingProfileOrSchedule() =
        runTest(mainDispatcher.testDispatcher) {
            val profileRepo = FakeProfileRepository()
            val vm = viewModel(initialRequest = PortalRequest.SYNC_SIAMIK, profileRepo = profileRepo)

            vm.onPayload(payload("SIAMIK_SYNC", fullPayloadJson, mainUrl))
            advanceUntilIdle()

            val state = vm.uiState.value
            assertFalse(state.isSyncing)
            assertEquals(0, profileRepo.saves)
            assertEquals("Mahasiswa Contoh", profileRepo.draftStore.profileDraft.draft.value?.nama)
            assertEquals("21083010001", profileRepo.draftStore.profileDraft.draft.value?.npm)
            assertEquals(1, profileRepo.draftStore.krsDraft.draft.value?.rows?.size)
            assertEquals(1, profileRepo.academic.transcript.value.size)
            assertEquals(1, profileRepo.academic.presensi.value.size)
            assertTrue(state.syncResult != null)
            assertEquals(1, state.syncResult?.krsCount)
            assertEquals(1, state.syncResult?.transcriptCount)
            assertFalse(state.krsReady)
            assertFalse(state.profileReady)
        }

    @Test
    fun krsShortcutTriggersFullSyncThenRoutesToConfirmation() = runTest(mainDispatcher.testDispatcher) {
        val profileRepo = FakeProfileRepository()
        val vm = viewModel(initialRequest = PortalRequest.KRS, profileRepo = profileRepo)

        vm.onPayload(payload("SIAMIK_SYNC", fullPayloadJson, mainUrl))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.krsReady)
        assertFalse(state.profileReady)
        assertEquals(1, profileRepo.draftStore.krsDraft.draft.value?.rows?.size)
        assertEquals("Mahasiswa Contoh", profileRepo.draftStore.profileDraft.draft.value?.nama)
        assertEquals(1, profileRepo.academic.transcript.value.size)
    }

    @Test
    fun profileShortcutTriggersFullSyncThenRoutesToProfileConfirmation() =
        runTest(mainDispatcher.testDispatcher) {
            val profileRepo = FakeProfileRepository()
            val vm = viewModel(initialRequest = PortalRequest.PROFILE, profileRepo = profileRepo)

            vm.onPayload(payload("SIAMIK_SYNC", fullPayloadJson, mainUrl))
            advanceUntilIdle()

            val state = vm.uiState.value
            assertTrue(state.profileReady)
            assertFalse(state.krsReady)
            assertEquals("Mahasiswa Contoh", profileRepo.draftStore.profileDraft.draft.value?.nama)
            assertEquals(1, profileRepo.draftStore.krsDraft.draft.value?.rows?.size)
        }

    @Test
    fun authRequiredShowsLoginMessageAndReturnsToLoginWithoutOverwritingData() =
        runTest(mainDispatcher.testDispatcher) {
            val profileRepo = FakeProfileRepository()
            profileRepo.academic.seed()
            val vm = viewModel(initialRequest = PortalRequest.SYNC_SIAMIK, profileRepo = profileRepo)
            vm.syncSiamik()

            vm.onPayload(payload("SIAMIK_AUTH_REQUIRED", "{}", mainUrl))
            advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Silakan login ke SIAMIK terlebih dahulu.", state.error)
            assertEquals(PortalUrls.SIAMIK_LOGIN, state.startUrl)
            assertFalse(state.isSyncing)
            assertEquals(1, profileRepo.academic.transcript.value.size)
            assertEquals(null, profileRepo.draftStore.profileDraft.draft.value)
        }

    @Test
    fun partialSyncPreservesRemainingStoredHistory() = runTest(mainDispatcher.testDispatcher) {
        val profileRepo = FakeProfileRepository()
        profileRepo.academic.seed()
        val vm = viewModel(initialRequest = PortalRequest.SYNC_SIAMIK, profileRepo = profileRepo)

        vm.onPayload(payload("SIAMIK_SYNC", """{"profile":{"nama":"Baru","npm":"1","prodi":"SI"}}""", mainUrl))
        advanceUntilIdle()

        assertEquals("Baru", profileRepo.draftStore.profileDraft.draft.value?.nama)
        assertEquals(1, profileRepo.academic.transcript.value.size)
        assertEquals(1, profileRepo.academic.presensi.value.size)
        assertEquals(0, vm.uiState.value.syncResult?.krsCount)
        assertFalse(vm.uiState.value.syncResult == null)
    }

    @Test
    fun authenticatedSiamikPagesDoNotShowLoginRequiredError() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel(initialRequest = PortalRequest.KRS)

        vm.onPageVisited(PortalUrls.SIAMIK_LOGIN)
        assertEquals(PortalViewModel.SIAMIK_AUTH_MESSAGE, vm.uiState.value.error)

        vm.onPageVisited(mainUrl)
        assertNull(vm.uiState.value.error)

        vm.onPageVisited("https://siamik.upnjatim.ac.id/html/siamik/cetakKRS.asp")
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun matchingSavedProfileDoesNotCreateRepeatedDraftPrompt() = runTest(mainDispatcher.testDispatcher) {
        val saved = ProfileEntity(
            nama = "Mahasiswa Contoh",
            npm = "21083010001",
            prodi = "Informatika",
            updatedAt = 1L,
        )
        val profileRepo = FakeProfileRepository(saved)
        val vm = viewModel(initialRequest = PortalRequest.SYNC_SIAMIK, profileRepo = profileRepo)

        vm.onPayload(payload("SIAMIK_SYNC", fullPayloadJson, mainUrl))
        advanceUntilIdle()

        assertNull(profileRepo.draftStore.profileDraft.draft.value)
        assertEquals(0, profileRepo.saves)
        assertTrue(vm.uiState.value.syncResult != null)
    }

    @Test
    fun matchingSavedProfileIgnoresCaseAndExtraWhitespace() = runTest(mainDispatcher.testDispatcher) {
        val saved = ProfileEntity(
            nama = "  MAHASISWA   CONTOH ",
            npm = "21083010001",
            prodi = "INFORMATIKA",
            updatedAt = 1L,
        )
        val profileRepo = FakeProfileRepository(saved)
        val vm = viewModel(initialRequest = PortalRequest.SYNC_SIAMIK, profileRepo = profileRepo)

        vm.onPayload(payload("SIAMIK_SYNC", fullPayloadJson, mainUrl))
        advanceUntilIdle()

        assertNull(profileRepo.draftStore.profileDraft.draft.value)
    }

    @Test
    fun profileShortcutClearsStaleMatchingDraftButStillRoutes() = runTest(mainDispatcher.testDispatcher) {
        val saved = ProfileEntity(
            nama = "Mahasiswa Contoh",
            npm = "21083010001",
            prodi = "Informatika",
            updatedAt = 1L,
        )
        val profileRepo = FakeProfileRepository(saved)
        profileRepo.draftStore.profileDraft.set(
            id.eelmoo.app.domain.model.SiamikProfilePayload(
                nama = "Mahasiswa Contoh",
                npm = "21083010001",
                prodi = "Informatika",
            ),
        )
        val vm = viewModel(initialRequest = PortalRequest.PROFILE, profileRepo = profileRepo)

        vm.onPayload(payload("SIAMIK_SYNC", fullPayloadJson, mainUrl))
        advanceUntilIdle()

        assertNull(profileRepo.draftStore.profileDraft.draft.value)
        assertTrue(vm.uiState.value.profileReady)
    }

    @Test
    fun ilmu2StatesAreDistinguishedAndNoRolloverSuggestionRemains() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        vm.onPayload(payload("ILMU2_AUTH_REQUIRED", "{}", "https://ilmu2.upnjatim.ac.id/login/index.php"))
        advanceUntilIdle()
        assertEquals(Ilmu2SyncState.AUTH_REQUIRED, vm.uiState.value.ilmu2State)
        assertFalse(vm.uiState.value.zeroIlmu2Hint)

        vm.onPayload(payload("ILMU2_EMPTY", "{}", "https://ilmu2.upnjatim.ac.id/my/courses.php"))
        advanceUntilIdle()
        assertEquals(Ilmu2SyncState.EMPTY, vm.uiState.value.ilmu2State)
        assertFalse(vm.uiState.value.zeroIlmu2Hint)

        vm.onPayload(
            payload(
                "ILMU2_COURSES",
                """{"courses":[{"id":10,"title":"Sistem Informasi"}]}""",
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            ),
        )
        advanceUntilIdle()
        assertEquals(Ilmu2SyncState.SYNCED, vm.uiState.value.ilmu2State)
    }

    @Test
    fun syncBothShowsProfileAndKrsActions() = runTest(mainDispatcher.testDispatcher) {
        val saved = ProfileEntity(
            nama = "Mahasiswa Contoh",
            npm = "21083010001",
            prodi = "Informatika",
            updatedAt = 1L,
        )
        val profileRepo = FakeProfileRepository(saved)
        val vm = viewModel(profileRepo = profileRepo)
        runSyncBoth(vm)

        var state = vm.uiState.value
        val result = state.syncResult
        assertTrue(result != null)
        assertTrue(result!!.hasProfile)
        assertEquals(1, result.krsCount)
        assertNull(profileRepo.draftStore.profileDraft.draft.value)

        vm.checkSyncProfile()
        advanceUntilIdle()
        state = vm.uiState.value
        assertTrue(state.profileReady)
        assertNull(state.syncResult)
        vm.consumeProfileReady()

        val draftRepo = FakeProfileRepository()
        val krsVm = viewModel(profileRepo = draftRepo)
        runSyncBoth(krsVm)
        assertTrue(krsVm.uiState.value.syncResult != null)
        assertEquals(
            1,
            draftRepo.draftStore.krsDraft.draft.value?.rows?.size,
        )

        krsVm.confirmSyncKrs()
        advanceUntilIdle()
        state = krsVm.uiState.value
        assertTrue(state.krsReady)
        assertNull(state.syncResult)
    }

    private suspend fun kotlinx.coroutines.test.TestScope.runSyncBoth(vm: PortalViewModel) {
        vm.syncBoth()
        vm.onPayload(
            payload(
                "ILMU2_COURSES",
                """{"courses":[{"id":10,"title":"Sistem Informasi"}]}""",
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            ),
        )
        vm.onPayload(
            payload(
                "ILMU2_DEADLINES",
                """{"deadlines":[]}""",
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            ),
        )
        advanceUntilIdle()
        assertEquals(PortalRequest.SYNC_SIAMIK, vm.uiState.value.request)
        vm.onPayload(payload("SIAMIK_SYNC", fullPayloadJson, mainUrl))
        advanceUntilIdle()
    }

    @Test
    fun confirmLoginPromptStopsProgressAndResumesAfterLogin() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        vm.syncBoth()
        vm.onPayload(
            payload(
                "ILMU2_AUTH_REQUIRED",
                "{}",
                "https://ilmu2.upnjatim.ac.id/login/index.php",
            ),
        )
        advanceUntilIdle()
        var state = vm.uiState.value
        assertTrue(state.showLoginPrompt)
        assertFalse(state.isSyncing)

        vm.confirmLoginPrompt()
        state = vm.uiState.value
        assertTrue(state.showWebView)
        assertFalse(state.showLoginPrompt)
        assertFalse(state.isSyncing)
        assertEquals(PortalTab.ILMU2, state.pendingSyncTab)

        vm.onPageVisited("https://accounts.google.com/signin")
        assertFalse(vm.uiState.value.isSyncing)
        vm.onPageVisited("https://ilmu2.upnjatim.ac.id/login/index.php")
        assertFalse(vm.uiState.value.isSyncing)

        vm.onPageVisited("https://ilmu2.upnjatim.ac.id/my/courses.php")
        state = vm.uiState.value
        assertTrue(state.isSyncing)
        assertFalse(state.showWebView)
        assertNull(state.pendingSyncTab)
        assertEquals(PortalRequest.SYNC, state.request)

        vm.onPayload(
            payload(
                "ILMU2_COURSES",
                """{"courses":[{"id":10,"title":"Sistem Informasi"}]}""",
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            ),
        )
        vm.onPayload(
            payload(
                "ILMU2_DEADLINES",
                """{"deadlines":[]}""",
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            ),
        )
        advanceUntilIdle()
        state = vm.uiState.value
        assertEquals(PortalRequest.SYNC_SIAMIK, state.request)
        assertTrue(state.isSyncing)

        vm.onPayload(payload("SIAMIK_AUTH_REQUIRED", "{}", mainUrl))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showLoginPrompt)
        assertFalse(vm.uiState.value.isSyncing)

        vm.confirmLoginPrompt()
        state = vm.uiState.value
        assertFalse(state.isSyncing)
        assertTrue(state.showWebView)
        assertEquals(PortalTab.SIAMIK, state.pendingSyncTab)

        vm.onPageVisited(PortalUrls.SIAMIK_LOGIN)
        assertFalse(vm.uiState.value.isSyncing)
        vm.onPageVisited(mainUrl)
        state = vm.uiState.value
        assertTrue(state.isSyncing)
        assertFalse(state.showWebView)
        assertNull(state.pendingSyncTab)
        assertEquals(PortalRequest.SYNC_SIAMIK, state.request)

        vm.onPayload(payload("SIAMIK_SYNC", fullPayloadJson, mainUrl))
        advanceUntilIdle()
        state = vm.uiState.value
        assertFalse(state.isSyncing)
        assertTrue(state.syncResult != null)
    }

    @Test
    fun applyBothSavesProfileAndKrsAndSemester() = runTest(mainDispatcher.testDispatcher) {
        val profileRepo = FakeProfileRepository()
        val courseRepo = FakeCourseRepository()
        val semesterRepo = FakeSemesterRepository()
        val vm = viewModel(
            initialRequest = PortalRequest.SYNC_SIAMIK,
            profileRepo = profileRepo,
            courseRepo = courseRepo,
            semesterRepo = semesterRepo,
        )
        val json = """
            {
              "profile": {"nama":"Mahasiswa Contoh","npm":"21083010001","prodi":"Informatika"},
              "krs": [{"kode":"SI231110","nama":"Sistem Informasi","sks":3,"kelas":"A","ruang":"G215"}],
              "transkrip": [
                {"semester":"1","kode":"SI100","nama":"Dasar","sks":3,"nilai":"A"},
                {"semester":"2","kode":"SI200","nama":"Lanjut","sks":3,"nilai":"B"}
              ]
            }
        """.trimIndent()

        vm.onPayload(payload("SIAMIK_SYNC", json, mainUrl))
        advanceUntilIdle()

        val result = vm.uiState.value.syncResult
        assertTrue(result != null)
        assertTrue(result!!.canApplyProfile)
        assertEquals(3, result.detectedSemester)
        assertEquals(1, result.currentSemester)
        assertEquals(0, profileRepo.saves)
        assertEquals(0, courseRepo.imports.size)

        vm.applySiamikSync()
        advanceUntilIdle()

        assertEquals(1, profileRepo.saves)
        assertEquals("Mahasiswa Contoh", profileRepo.saved.single().nama)
        assertEquals("21083010001", profileRepo.saved.single().npm)
        assertEquals("Informatika", profileRepo.saved.single().prodi)
        assertNull(profileRepo.draftStore.profileDraft.draft.value)
        assertEquals(1, courseRepo.imports.size)
        assertEquals(1L, courseRepo.imports.single().first)
        assertEquals(1, courseRepo.imports.single().second.size)
        assertNull(courseRepo.imports.single().second.single().dayOfWeek)
        assertNull(profileRepo.draftStore.krsDraft.draft.value)
        assertEquals(listOf(3), semesterRepo.updates)
        assertNull(vm.uiState.value.syncResult)
    }

    @Test
    fun semesterDetectionFromTranscriptProfileAndInactiveTranscript() =
        runTest(mainDispatcher.testDispatcher) {
            val transcriptVm = viewModel(initialRequest = PortalRequest.SYNC_SIAMIK)
            transcriptVm.onPayload(
                payload(
                    "SIAMIK_SYNC",
                    """{"profile":{"nama":"A","npm":"1","prodi":"SI"},"transkrip":[{"semester":"1","nama":"A"},{"semester":"2","nama":"B"}]}""",
                    mainUrl,
                ),
            )
            advanceUntilIdle()
            assertEquals(3, transcriptVm.uiState.value.syncResult?.detectedSemester)

            val profileVm = viewModel(initialRequest = PortalRequest.SYNC_SIAMIK)
            profileVm.onPayload(
                payload(
                    "SIAMIK_SYNC",
                    """{"profile":{"nama":"A","npm":"1","prodi":"SI","semester":4},"transkrip":[{"semester":"2","nama":"B"}]}""",
                    mainUrl,
                ),
            )
            advanceUntilIdle()
            assertEquals(4, profileVm.uiState.value.syncResult?.detectedSemester)

            val inactiveVm = viewModel(initialRequest = PortalRequest.SYNC_SIAMIK)
            inactiveVm.onPayload(
                payload(
                    "SIAMIK_SYNC",
                    """{"profile":{"nama":"A","npm":"1","prodi":"SI"},"transkrip":[{"semester":"-","nama":"A","nilai":"A"}]}""",
                    mainUrl,
                ),
            )
            advanceUntilIdle()
            assertEquals(0, inactiveVm.uiState.value.syncResult?.krsCount)
            assertNull(inactiveVm.uiState.value.syncResult?.detectedSemester)
        }

    @Test
    fun landingSyncRunsHiddenAndPromptsLoginOnlyWhenNeeded() =
        runTest(mainDispatcher.testDispatcher) {
            val vm = viewModel()

            vm.syncIlmu2()
            var state = vm.uiState.value
            assertFalse(state.showWebView)
            assertTrue(state.isSyncing)
            assertEquals(PortalRequest.SYNC, state.request)

            vm.onPayload(
                payload(
                    "ILMU2_AUTH_REQUIRED",
                    "{}",
                    "https://ilmu2.upnjatim.ac.id/login/index.php",
                ),
            )
            advanceUntilIdle()
            state = vm.uiState.value
            assertTrue(state.showLoginPrompt)
            assertFalse(state.showWebView)
            assertFalse(state.isSyncing)
            assertEquals(PortalTab.ILMU2, state.loginPromptTab)

            vm.confirmLoginPrompt()
            state = vm.uiState.value
            assertTrue(state.showWebView)
            assertFalse(state.showLoginPrompt)
            assertEquals(PortalUrls.ILMU2_LOGIN, state.startUrl)

            vm.onPayload(
                payload(
                    "ILMU2_COURSES",
                    """{"courses":[{"id":10,"title":"Sistem Informasi"}]}""",
                    "https://ilmu2.upnjatim.ac.id/my/courses.php",
                ),
            )
            vm.onPayload(
                payload(
                    "ILMU2_DEADLINES",
                    """{"deadlines":[]}""",
                    "https://ilmu2.upnjatim.ac.id/my/courses.php",
                ),
            )
            advanceUntilIdle()
            state = vm.uiState.value
            assertFalse(state.isSyncing)
            assertFalse(state.showWebView)
            assertEquals(PortalRequest.NONE, state.request)
        }

    private fun payload(type: String, json: String, url: String) =
        runCatching { PortalPayloadValidator.parse(type, json, url)!! }.getOrThrow()

    private fun viewModel(
        initialRequest: PortalRequest = PortalRequest.NONE,
        profileRepo: FakeProfileRepository = FakeProfileRepository(),
        courseRepo: FakeCourseRepository = FakeCourseRepository(),
        semesterRepo: FakeSemesterRepository = FakeSemesterRepository(),
    ): PortalViewModel = PortalViewModel(
        settingsRepository = FakeSettingsRepository(),
        credentialStore = FakeCredentialStore(),
        courseRepository = courseRepo,
        semesterRepository = semesterRepo,
        ilmu2SyncRepository = FakeIlmu2SyncRepository(),
        krsDraftStore = profileRepo.draftStore.krsDraft,
        profileDraftStore = profileRepo.draftStore.draft,
        profileRepository = profileRepo,
        siamikAcademicRepository = profileRepo.academic,
        initialRequest = initialRequest,
        nowProvider = { 1_800_000_000_000L },
    )
}

private class FakeProfileRepository(
    private val stored: ProfileEntity? = null,
) : ProfileRepository {
    var saves = 0
    val saved = mutableListOf<ProfileEntity>()
    val academic = FakeSiamikAcademicRepository()
    val draftStore = DraftStoresBundle()
    override fun observeProfile(): Flow<ProfileEntity?> = flowOf(stored)
    override suspend fun saveProfile(profile: ProfileEntity) {
        saves++
        saved += profile
    }
}

private class DraftStoresBundle {
    val krsDraft = id.eelmoo.app.data.repository.KrsDraftStore()
    val profileDraft = id.eelmoo.app.data.repository.ProfileDraftStore()
    val draft get() = profileDraft
}

private class FakeSiamikAcademicRepository : SiamikAcademicRepository {
    val transcript = MutableStateFlow<List<SiamikTranscriptEntity>>(emptyList())
    val presensi = MutableStateFlow<List<SiamikPresensiEntity>>(emptyList())

    fun seed() {
        transcript.value = listOf(
            SiamikTranscriptEntity(
                key = "seed",
                semester = "1",
                code = "SI100",
                courseName = "Lama",
                sks = 3.0,
                grade = "A",
                credit = 4.0,
                weighted = 12.0,
                note = null,
                syncedAt = 1L,
            ),
        )
        presensi.value = listOf(
            SiamikPresensiEntity(
                key = "seed",
                code = "SI100",
                courseName = "Lama",
                sks = 3.0,
                className = "A",
                attendanceText = "80%",
                attendancePercent = 80.0,
                syncedAt = 1L,
            ),
        )
    }

    override fun observeTranscript(): Flow<List<SiamikTranscriptEntity>> = transcript
    override fun observePresensi(): Flow<List<SiamikPresensiEntity>> = presensi

    override suspend fun replaceTranscript(rows: List<SiamikTranscriptRow>, syncedAt: Long) {
        transcript.value = rows.mapIndexed { index, row ->
            SiamikTranscriptEntity(
                key = "t$index",
                semester = row.semester,
                code = row.code,
                courseName = row.courseName,
                sks = row.sks,
                grade = row.grade,
                credit = row.credit,
                weighted = row.weighted,
                note = row.note,
                syncedAt = syncedAt,
            )
        }
    }

    override suspend fun replacePresensi(rows: List<SiamikPresensiRow>, syncedAt: Long) {
        presensi.value = rows.mapIndexed { index, row ->
            SiamikPresensiEntity(
                key = "p$index",
                code = row.code,
                courseName = row.courseName,
                sks = row.sks,
                className = row.className,
                attendanceText = row.attendanceText,
                attendancePercent = row.attendancePercent,
                syncedAt = syncedAt,
            )
        }
    }
}

private class FakeSettingsRepository : SettingsRepository {
    override val visualStyle = MutableStateFlow(VisualStyle.NEO_BRUTALISM)
    override val developerMode = MutableStateFlow(false)
    override val onboardingSeen = MutableStateFlow(false)
    override val legalAccepted = MutableStateFlow(false)
    override val themeMode = MutableStateFlow(ThemeMode.DARK)
    override val dynamicColor = MutableStateFlow(true)
    override val classReminderOffsetMinutes = MutableStateFlow(15)
    override val notificationsEnabled = MutableStateFlow(true)
    override val consentNeverShowAgain = MutableStateFlow(false)
    override val siamikAutofillEnabled = MutableStateFlow(false)
    override val lastAnnouncementCheckAt = MutableStateFlow<Long?>(null)
    override val lastUpdateCheckAt = MutableStateFlow<Long?>(null)
    override suspend fun setVisualStyle(style: VisualStyle) { visualStyle.value = style }
    override suspend fun setDeveloperMode(enabled: Boolean) { developerMode.value = enabled }
    override suspend fun setOnboardingSeen(seen: Boolean) { onboardingSeen.value = seen }
    override suspend fun setLegalAccepted(accepted: Boolean) { legalAccepted.value = accepted }
    override suspend fun setThemeMode(mode: ThemeMode) { themeMode.value = mode }
    override suspend fun setDynamicColor(enabled: Boolean) { dynamicColor.value = enabled }
    override suspend fun setClassReminderOffsetMinutes(minutes: Int) { classReminderOffsetMinutes.value = minutes }
    override suspend fun setNotificationsEnabled(enabled: Boolean) { notificationsEnabled.value = enabled }
    override suspend fun setConsentNeverShowAgain(never: Boolean) { consentNeverShowAgain.value = never }
    override suspend fun setSiamikAutofillEnabled(enabled: Boolean) { siamikAutofillEnabled.value = enabled }
    override suspend fun setLastAnnouncementCheckAt(epochMs: Long) { lastAnnouncementCheckAt.value = epochMs }
    override suspend fun setLastUpdateCheckAt(epochMs: Long) { lastUpdateCheckAt.value = epochMs }
}

private class FakeCredentialStore : SecureCredentialStore {
    override val hasCredentials: Flow<Boolean> = flowOf(false)
    override suspend fun save(npm: String, password: String) = Unit
    override suspend fun read(): Pair<String, String>? = null
    override suspend fun clear() = Unit
}

private class FakeCourseRepository : CourseRepository {
    val imports = mutableListOf<Pair<Long, List<KrsCourseRow>>>()
    override fun observeCourses(semesterId: Long): Flow<List<CourseEntity>> = flowOf(emptyList())
    override fun observeWeeklySchedule(semesterId: Long): Flow<List<ScheduleItem>> = flowOf(emptyList())
    override suspend fun importCourses(semesterId: Long, rows: List<KrsCourseRow>): KrsImportResult {
        imports += semesterId to rows
        return KrsImportResult(rows.size, 0)
    }
    override suspend fun addCourse(semesterId: Long, row: KrsCourseRow) = 0L
    override suspend fun updateCourse(courseId: Long, row: KrsCourseRow) = Unit
    override suspend fun deleteCourse(courseId: Long) = Unit
    override suspend fun addScheduleSlot(courseId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?) = Unit
    override suspend fun updateScheduleSlot(slotId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?) = Unit
    override suspend fun deleteScheduleSlot(slotId: Long) = Unit
    override suspend fun linkIlmuCourse(courseId: Long, ilmuCourseId: Long, lecturer: String?) = Unit
}

private class FakeSemesterRepository : SemesterRepository {
    var active = SemesterEntity(1, "2026/2027", id.eelmoo.app.domain.model.Term.GANJIL, 1, true, 1L)
    val updates = mutableListOf<Int>()
    override fun observeActive(): Flow<SemesterEntity?> = flowOf(active)
    override fun observeArchived(): Flow<List<SemesterEntity>> = flowOf(emptyList())
    override suspend fun getActive(): SemesterEntity = active
    override suspend fun ensureInitial(now: Long): SemesterEntity = active
    override suspend fun updateActiveNumber(number: Int) {
        updates += number
        active = active.copy(number = number)
    }
    override suspend fun rollover(target: RolloverTarget, now: Long): RolloverResult = error("unused")
}

private class FakeIlmu2SyncRepository : Ilmu2SyncRepository {
    override fun observeCachedCourses(): Flow<List<Ilmu2CoursePayload>> = flowOf(emptyList())
    override suspend fun applyCourses(semesterId: Long, courses: List<Ilmu2CoursePayload>): Int = courses.size
    override suspend fun applyDeadlines(semesterId: Long, deadlines: List<Ilmu2DeadlinePayload>): Int = deadlines.size
}