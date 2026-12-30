package id.eelmoo.app.ui.semester

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.DeadlineRepository
import id.eelmoo.app.data.repository.SemesterRepository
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

data class ArchiveUiState(
    val archivedSemesters: List<SemesterEntity> = emptyList(),
    val selectedSemesterId: Long? = null,
    val selectedSemester: SemesterEntity? = null,
    val courses: List<CourseEntity> = emptyList(),
    val schedule: List<ScheduleItem> = emptyList(),
    val deadlines: List<DeadlineEntity> = emptyList(),
    val isReadOnly: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ArchiveViewModel(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val deadlineRepository: DeadlineRepository,
) : ViewModel() {
    private val selectedId = MutableStateFlow<Long?>(null)

    private val content: Flow<ArchiveContent> = combine(
        semesterRepository.observeArchived(),
        selectedId,
    ) { archived, id ->
        archived.firstOrNull { it.id == id } ?: archived.firstOrNull()
    }.flatMapLatest { semester ->
        if (semester == null) {
            flowOf(ArchiveContent(null, emptyList(), emptyList(), emptyList()))
        } else {
            combine(
                courseRepository.observeCourses(semester.id),
                courseRepository.observeWeeklySchedule(semester.id),
                deadlineRepository.observeDeadlines(semester.id),
            ) { courses, schedule, deadlines ->
                ArchiveContent(semester, courses, schedule, deadlines)
            }
        }
    }

    val uiState: StateFlow<ArchiveUiState> = combine(
        semesterRepository.observeArchived(),
        selectedId,
        content,
    ) { archived, id, selectedContent ->
        ArchiveUiState(
            archivedSemesters = archived,
            selectedSemesterId = id ?: selectedContent.semester?.id,
            selectedSemester = selectedContent.semester,
            courses = selectedContent.courses,
            schedule = selectedContent.schedule,
            deadlines = selectedContent.deadlines,
            isReadOnly = selectedContent.semester != null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ArchiveUiState(),
    )

    fun selectSemester(id: Long) {
        selectedId.value = id
    }

    private data class ArchiveContent(
        val semester: SemesterEntity?,
        val courses: List<CourseEntity>,
        val schedule: List<ScheduleItem>,
        val deadlines: List<DeadlineEntity>,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ArchiveViewModel(
                semesterRepository = container.semesterRepository,
                courseRepository = container.courseRepository,
                deadlineRepository = container.deadlineRepository,
            ) as T
        }
    }
}
