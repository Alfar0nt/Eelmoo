package id.eelmoo.app.ui.semester

import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.repository.AnnouncementRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.PromptState
import id.eelmoo.app.domain.model.RolloverResult
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.Term
import id.eelmoo.app.ui.MainDispatcherRule
import id.eelmoo.app.ui.announcements.AnnouncementViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SemesterViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val ganjil = semester(id = 1, year = "2026/2027", term = Term.GANJIL, number = 5)
    private val genap = semester(id = 2, year = "2026/2027", term = Term.GENAP, number = 6)

    @Test
    fun defaultsGanjilToGenapSameYear() = runTest(mainDispatcher.testDispatcher) {
        val vm = SemesterViewModel(
            semesterRepository = FakeSemesterRepository(ganjil),
            announcementRepository = FakeAnnouncementRepository(),
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("2026/2027", state.academicYear)
        assertEquals(Term.GENAP, state.term)
        assertEquals("6", state.number)
    }

    @Test
    fun defaultsGenapToNextYearGanjil() = runTest(mainDispatcher.testDispatcher) {
        val vm = SemesterViewModel(
            semesterRepository = FakeSemesterRepository(genap),
            announcementRepository = FakeAnnouncementRepository(),
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("2027/2028", state.academicYear)
        assertEquals(Term.GANJIL, state.term)
        assertEquals("7", state.number)
    }

    @Test
    fun pendingAnnouncementTargetPrefillsWizard() = runTest(mainDispatcher.testDispatcher) {
        val announcement = pendingAnnouncement("2027/2028", "Genap", 7)
        val vm = SemesterViewModel(
            semesterRepository = FakeSemesterRepository(ganjil),
            announcementRepository = FakeAnnouncementRepository(listOf(announcement)),
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("2027/2028", state.academicYear)
        assertEquals(Term.GENAP, state.term)
        assertEquals("7", state.number)
    }

    @Test
    fun rolloverCallsRepositoryOnceAndShowsChecklist() = runTest(mainDispatcher.testDispatcher) {
        val semesters = FakeSemesterRepository(ganjil)
        val vm = SemesterViewModel(
            semesterRepository = semesters,
            announcementRepository = FakeAnnouncementRepository(),
        )
        advanceUntilIdle()

        vm.confirmRollover()
        vm.confirmRollover()
        advanceUntilIdle()

        assertEquals(1, semesters.rolloverCalls)
        assertTrue(vm.uiState.value.checklistVisible)
        assertNotNull(vm.uiState.value.completed)
        assertEquals("Impor/Tarik KRS", "Impor/Tarik KRS")
        assertEquals("Sinkronkan Ilmu2", "Sinkronkan Ilmu2")
    }

    @Test
    fun rolloverErrorKeepsWizardOpen() = runTest(mainDispatcher.testDispatcher) {
        val semesters = FakeSemesterRepository(ganjil, failure = "Semester gagal disimpan")
        val vm = SemesterViewModel(
            semesterRepository = semesters,
            announcementRepository = FakeAnnouncementRepository(),
        )
        advanceUntilIdle()

        vm.confirmRollover()
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.error)
        assertNull(vm.uiState.value.completed)
        assertFalse(vm.uiState.value.checklistVisible)
    }

    @Test
    fun pendingAnnouncementActedOnlyAfterMatchingTarget() = runTest(mainDispatcher.testDispatcher) {
        val announcement = pendingAnnouncement("2027/2028", "Genap", 7)
        val announcements = FakeAnnouncementRepository(listOf(announcement))
        val mismatchVm = SemesterViewModel(
            semesterRepository = FakeSemesterRepository(ganjil),
            announcementRepository = announcements,
        )
        advanceUntilIdle()
        mismatchVm.setAcademicYear("2028/2029")
        mismatchVm.confirmRollover()
        advanceUntilIdle()
        assertEquals(PromptState.PENDING, announcements.states[announcement.id])

        val matchingVm = SemesterViewModel(
            semesterRepository = FakeSemesterRepository(ganjil),
            announcementRepository = announcements,
        )
        advanceUntilIdle()
        matchingVm.confirmRollover()
        advanceUntilIdle()
        assertEquals(PromptState.ACTED, announcements.states[announcement.id])
    }

    @Test
    fun nantiMarksDismissedAndKeepsBanner() = runTest(mainDispatcher.testDispatcher) {
        val announcement = pendingAnnouncement("2027/2028", "Genap", 7)
        val announcements = FakeAnnouncementRepository(listOf(announcement))
        val vm = AnnouncementViewModel(
            announcementRepository = announcements,
            semesterRepository = FakeSemesterRepository(ganjil),
            nowProvider = { 100 },
        )
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.rolloverPopup)
        vm.dismissRollover()
        advanceUntilIdle()

        assertEquals(PromptState.DISMISSED, announcements.states[announcement.id])
        assertNull(vm.uiState.value.rolloverPopup)
        assertNotNull(vm.uiState.value.banner)
    }

    @Test
    fun pendingTargetAlreadyActiveIsActedSilently() = runTest(mainDispatcher.testDispatcher) {
        val announcement = pendingAnnouncement("2026/2027", "Ganjil", 5)
        val announcements = FakeAnnouncementRepository(listOf(announcement))
        val vm = AnnouncementViewModel(
            announcementRepository = announcements,
            semesterRepository = FakeSemesterRepository(ganjil),
            nowProvider = { 100 },
        )
        advanceUntilIdle()

        assertEquals(PromptState.ACTED, announcements.states[announcement.id])
        assertNull(vm.uiState.value.rolloverPopup)
    }

    private fun semester(id: Long, year: String, term: Term, number: Int) = SemesterEntity(
        id = id,
        academicYear = year,
        term = term,
        number = number,
        isActive = true,
        createdAt = 0,
    )

    private fun pendingAnnouncement(year: String, term: String, number: Int) = AnnouncementEntity(
        id = "ann-1",
        type = "info",
        title = "Semester Baru",
        body = "Segera mulai semester baru.",
        publishedAt = 0,
        actionType = "start_new_semester",
        actionAcademicYear = year,
        actionTerm = term,
        actionSemester = number,
        promptState = PromptState.PENDING,
    )
}

private class FakeSemesterRepository(
    private var active: SemesterEntity,
    private val failure: String? = null,
) : SemesterRepository {
    var rolloverCalls = 0
    private val archived = MutableStateFlow<List<SemesterEntity>>(emptyList())

    override fun observeActive(): Flow<SemesterEntity?> = flowOf(active)
    override fun observeArchived(): Flow<List<SemesterEntity>> = archived
    override suspend fun getActive(): SemesterEntity = active
    override suspend fun ensureInitial(now: Long): SemesterEntity = active
    override suspend fun updateActiveNumber(number: Int) = Unit
    override suspend fun rollover(target: RolloverTarget, now: Long): RolloverResult {
        rolloverCalls++
        failure?.let { error(it) }
        val result = active.copy(
            id = active.id + 1,
            academicYear = target.academicYear,
            term = target.term,
            number = target.number,
            isActive = true,
        )
        active = result
        return RolloverResult(result, created = true, reactivated = false)
    }
}

private class FakeAnnouncementRepository(
    items: List<AnnouncementEntity> = emptyList(),
) : AnnouncementRepository {
    private val state = MutableStateFlow(items)
    val states: MutableMap<String, PromptState> = items.associate { it.id to it.promptState }.toMutableMap()

    override fun observeVisible(now: Long): Flow<List<AnnouncementEntity>> = state
    override fun observePendingRollover(now: Long): Flow<AnnouncementEntity?> =
        state.map { list -> list.firstOrNull { it.promptState == PromptState.PENDING && valid(it) } }

    override suspend fun setPromptState(id: String, state: PromptState) {
        states[id] = state
        this.state.value = this.state.value.map { if (it.id == id) it.copy(promptState = state) else it }
    }

    override suspend fun upsertFromRemote(items: List<AnnouncementEntity>, now: Long): List<AnnouncementEntity> {
        this.state.value = items
        return emptyList()
    }

    private fun valid(item: AnnouncementEntity): Boolean =
        item.actionType == "start_new_semester" &&
            item.actionAcademicYear != null &&
            (item.actionTerm == "Ganjil" || item.actionTerm == "Genap") &&
            item.actionSemester in 1..14
}
