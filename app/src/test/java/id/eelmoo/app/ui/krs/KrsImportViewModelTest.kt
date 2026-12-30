package id.eelmoo.app.ui.krs

import android.net.Uri
import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.krs.KrsOcrExtractor
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.Ilmu2SyncRepository
import id.eelmoo.app.data.repository.KrsDraftStore
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import id.eelmoo.app.domain.model.Ilmu2DeadlinePayload
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsImportDraft
import id.eelmoo.app.domain.model.KrsImportResult
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.ScheduleItem
import id.eelmoo.app.domain.model.Term
import id.eelmoo.app.ui.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KrsImportViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val sampleText = """
        NPM = 21083010001
        Semester= 5
        Nama = Mahasiswa Contoh
        No | Kode | Nama Kuliah | SKS | Kelas | Ruang | Tanggal
        1 | SI231110 | Sistem Informasi | 3 | A | G215 | 2026-08-12 09:00:00
    """.trimIndent()

    @Test
    fun parsedRowsLandInDraftWithoutSaving() = runTest(mainDispatcher.testDispatcher) {
        val draftStore = KrsDraftStore()
        val repository = FakeCourseRepository()
        val vm = viewModel(draftStore, repository, FakeOcr { sampleText })

        vm.importDocument(Uri.parse("content://test/krs.pdf"))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.rows.size)
        assertEquals("SI231110", state.rows.first().kode)
        assertEquals(state.rows, draftStore.draft.value?.rows)
        assertEquals(0, repository.importCalls)
    }

    @Test
    fun saveCallsImportCoursesAndReportsCounts() = runTest(mainDispatcher.testDispatcher) {
        val draftStore = KrsDraftStore().apply {
            set(
                KrsImportDraft(
                    rows = listOf(row("Sistem Informasi"), row("Basis Data")),
                ),
            )
        }
        val repository = FakeCourseRepository(importResult = KrsImportResult(added = 1, updated = 1))
        val vm = viewModel(draftStore, repository, FakeOcr { sampleText })

        vm.save()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, repository.importCalls)
        assertEquals(2, repository.lastRows.size)
        assertEquals(1, state.added)
        assertEquals(1, state.updated)
        assertTrue(state.saved)
        assertEquals("1 baru, 1 diperbarui", state.resultMessage)
    }

    @Test
    fun parseErrorKeepsDraftEditable() = runTest(mainDispatcher.testDispatcher) {
        val draftStore = KrsDraftStore().apply {
            set(KrsImportDraft(rows = listOf(row("Sistem Informasi"))))
        }
        val vm = viewModel(draftStore, FakeCourseRepository(), FakeOcr { "bukan teks krs" })

        vm.importDocument(Uri.parse("content://test/krs.pdf"))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.rows.size)
        assertEquals("Sistem Informasi", state.rows.first().nama)
        assertNotNull(state.error)
        assertEquals(state.rows, draftStore.draft.value?.rows)
    }

    @Test
    fun saveRejectsInvalidScheduleBeforeCallingRepository() = runTest(mainDispatcher.testDispatcher) {
        val draftStore = KrsDraftStore().apply {
            set(
                KrsImportDraft(
                    rows = listOf(row("Sistem Informasi").copy(dayOfWeek = 1, startMinutes = 600, endMinutes = 600)),
                ),
            )
        }
        val repository = FakeCourseRepository()
        val vm = viewModel(draftStore, repository, FakeOcr { sampleText })

        vm.save()
        advanceUntilIdle()

        assertEquals(0, repository.importCalls)
        assertTrue(vm.uiState.value.error != null)
        assertTrue(vm.uiState.value.rowErrors[0]?.contains("Jadwal") == true)
    }

    @Test
    fun pairingSuggestionsAppearAfterSaveAndConfirmLinksIlmu2Course() =
        runTest(mainDispatcher.testDispatcher) {
            val draftStore = KrsDraftStore().apply {
                set(KrsImportDraft(rows = listOf(row("Sistem Informasi"))))
            }
            val repository = FakeCourseRepository(
                courses = listOf(course(5, "Sistem Informasi")),
            )
            val ilmu2 = FakeIlmu2SyncRepository(
                cached = listOf(Ilmu2CoursePayload(10, "TA Gasal 26/27 - Bu Ani - Sistem Informasi - Kelas A")),
            )
            val vm = viewModel(draftStore, repository, FakeOcr { sampleText }, ilmu2)

            vm.save()
            advanceUntilIdle()

            val suggestion = vm.uiState.value.pairingSuggestions.single()
            assertEquals(5L, suggestion.courseId)
            assertEquals(10L, suggestion.ilmu2CourseId)
            assertEquals("Bu Ani", suggestion.lecturer)

            vm.confirmPairing(setOf(5L))
            advanceUntilIdle()
            assertEquals(listOf(LinkCall(5L, 10L, "Bu Ani")), repository.linkCalls)
        }

    @Test
    fun pairingIsEmptyWhenIlmu2CacheIsEmpty() = runTest(mainDispatcher.testDispatcher) {
        val draftStore = KrsDraftStore().apply {
            set(KrsImportDraft(rows = listOf(row("Sistem Informasi"))))
        }
        val repository = FakeCourseRepository(courses = listOf(course(5, "Sistem Informasi")))
        val vm = viewModel(draftStore, repository, FakeOcr { sampleText }, FakeIlmu2SyncRepository())

        vm.save()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.pairingSuggestions.isEmpty())
    }

    private fun viewModel(
        draftStore: KrsDraftStore,
        repository: CourseRepository,
        extractor: KrsOcrExtractor,
        ilmu2: Ilmu2SyncRepository = FakeIlmu2SyncRepository(),
    ) = KrsImportViewModel(
        ocrExtractor = extractor,
        courseRepository = repository,
        semesterRepository = FakeSemesterRepository(activeSemester),
        draftStore = draftStore,
        ilmu2SyncRepository = ilmu2,
        nowProvider = { 1_700_000_000_000L },
    )

    private fun row(name: String) = KrsCourseRow(
        kode = "SI231110",
        nama = name,
        sks = 3,
        kelas = "A",
    )

    private fun course(id: Long, name: String) = CourseEntity(
        id = id,
        semesterId = 1,
        identityKey = "KEY-$id",
        nama = name,
        createdAt = 0,
        updatedAt = 0,
    )

    private val activeSemester = SemesterEntity(
        id = 1,
        academicYear = "2026/2027",
        term = Term.GANJIL,
        number = 5,
        isActive = true,
        createdAt = 0,
    )
}

private data class LinkCall(val courseId: Long, val ilmu2CourseId: Long, val lecturer: String?)

private class FakeOcr(private val text: () -> String) : KrsOcrExtractor {
    override suspend fun extractText(uri: Uri): String = text()
}

private class FakeSemesterRepository(private val active: SemesterEntity?) : SemesterRepository {
    override fun observeActive(): Flow<SemesterEntity?> = flowOf(active)
    override fun observeArchived(): Flow<List<SemesterEntity>> = flowOf(emptyList())
    override suspend fun getActive(): SemesterEntity? = active
    override suspend fun ensureInitial(now: Long): SemesterEntity = active ?: error("no semester")
    override suspend fun updateActiveNumber(number: Int) = Unit
    override suspend fun rollover(target: RolloverTarget, now: Long): id.eelmoo.app.domain.model.RolloverResult =
        error("not used")
}

private class FakeCourseRepository(
    private val courses: List<CourseEntity> = emptyList(),
    private val importResult: KrsImportResult = KrsImportResult(added = 0, updated = 0),
) : CourseRepository {
    var importCalls = 0
    var lastRows: List<KrsCourseRow> = emptyList()
    val linkCalls = mutableListOf<LinkCall>()

    override fun observeCourses(semesterId: Long): Flow<List<CourseEntity>> = flowOf(courses)
    override fun observeWeeklySchedule(semesterId: Long): Flow<List<ScheduleItem>> = flowOf(emptyList())
    override suspend fun importCourses(semesterId: Long, rows: List<KrsCourseRow>): KrsImportResult {
        importCalls++
        lastRows = rows
        return importResult
    }
    override suspend fun addCourse(semesterId: Long, row: KrsCourseRow): Long = 1L
    override suspend fun updateCourse(courseId: Long, row: KrsCourseRow) = Unit
    override suspend fun deleteCourse(courseId: Long) = Unit
    override suspend fun addScheduleSlot(
        courseId: Long,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        room: String?,
        note: String?,
    ) = Unit
    override suspend fun updateScheduleSlot(
        slotId: Long,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        room: String?,
        note: String?,
    ) = Unit
    override suspend fun deleteScheduleSlot(slotId: Long) = Unit
    override suspend fun linkIlmuCourse(courseId: Long, ilmuCourseId: Long, lecturer: String?) {
        linkCalls += LinkCall(courseId, ilmuCourseId, lecturer)
    }
}

private class FakeIlmu2SyncRepository(
    private val cached: List<Ilmu2CoursePayload> = emptyList(),
) : Ilmu2SyncRepository {
    override fun observeCachedCourses(): Flow<List<Ilmu2CoursePayload>> = flowOf(cached)
    override suspend fun applyCourses(semesterId: Long, courses: List<Ilmu2CoursePayload>): Int = courses.size
    override suspend fun applyDeadlines(semesterId: Long, deadlines: List<Ilmu2DeadlinePayload>): Int = deadlines.size
}
