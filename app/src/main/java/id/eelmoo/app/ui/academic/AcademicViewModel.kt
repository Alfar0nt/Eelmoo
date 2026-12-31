package id.eelmoo.app.ui.academic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.DeadlineRepository
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.data.repository.SiamikAcademicRepository
import id.eelmoo.app.domain.model.ScheduleItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class AcademicUiState(
    val profile: ProfileEntity? = null,
    val activeSemester: SemesterEntity? = null,
    val archivedSemesters: List<SemesterEntity> = emptyList(),
    val selectedArchiveId: Long? = null,
    val selectedArchive: SemesterEntity? = null,
    val archiveCourses: List<CourseEntity> = emptyList(),
    val archiveSchedule: List<ScheduleItem> = emptyList(),
    val archiveDeadlines: List<DeadlineEntity> = emptyList(),
    val selectedArchiveIsReadOnly: Boolean = false,
    val siamikHistory: AcademicHistoryUiState = AcademicHistoryUiState(),
) {
    val profileSemesterNumber: Int? get() = activeSemester?.number
}

@OptIn(ExperimentalCoroutinesApi::class)
class AcademicViewModel(
    private val profileRepository: ProfileRepository,
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val deadlineRepository: DeadlineRepository,
    private val siamikAcademicRepository: SiamikAcademicRepository? = null,
) : ViewModel() {
    private val selectedArchiveId = MutableStateFlow<Long?>(null)

    private val archiveData: Flow<ArchiveData> = combine(
        semesterRepository.observeArchived(),
        selectedArchiveId,
    ) { archived, selectedId ->
        archived.firstOrNull { it.id == selectedId }
    }.flatMapLatest { semester ->
        if (semester == null) {
            flowOf(ArchiveData(null, emptyList(), emptyList(), emptyList()))
        } else {
            combine(
                courseRepository.observeCourses(semester.id),
                courseRepository.observeWeeklySchedule(semester.id),
                deadlineRepository.observeDeadlines(semester.id),
            ) { courses, schedule, deadlines ->
                ArchiveData(
                    selected = semester,
                    courses = courses,
                    schedule = schedule,
                    deadlines = deadlines,
                )
            }
        }
    }

    private val baseState: Flow<AcademicUiState> = combine(
        profileRepository.observeProfile(),
        semesterRepository.observeActive(),
        semesterRepository.observeArchived(),
        selectedArchiveId,
        archiveData,
    ) { profile, active, archived, selectedId, archive ->
        AcademicUiState(
            profile = profile,
            activeSemester = active,
            archivedSemesters = archived,
            selectedArchiveId = selectedId ?: archive.selected?.id,
            selectedArchive = archive.selected,
            archiveCourses = archive.courses,
            archiveSchedule = archive.schedule,
            archiveDeadlines = archive.deadlines,
            selectedArchiveIsReadOnly = archive.selected != null && !archive.selected.isActive,
        )
    }

    private val historyState: Flow<AcademicHistoryUiState> =
        siamikAcademicRepository?.let { repository ->
            combine(repository.observeTranscript(), repository.observePresensi()) { transcript, presensi ->
                buildAcademicHistoryUiState(transcript, presensi)
            }
        } ?: flowOf(AcademicHistoryUiState())

    val uiState: StateFlow<AcademicUiState> = combine(baseState, historyState) { base, history ->
        base.copy(siamikHistory = history)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AcademicUiState(),
    )

    fun selectArchive(id: Long) {
        selectedArchiveId.value = id
    }

    private data class ArchiveData(
        val selected: SemesterEntity?,
        val courses: List<CourseEntity>,
        val schedule: List<ScheduleItem>,
        val deadlines: List<DeadlineEntity>,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AcademicViewModel(
                profileRepository = container.profileRepository,
                semesterRepository = container.semesterRepository,
                courseRepository = container.courseRepository,
                deadlineRepository = container.deadlineRepository,
                siamikAcademicRepository = container.siamikAcademicRepository,
            ) as T
        }
    }
}
