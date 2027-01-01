package id.eelmoo.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.core.network.ConnectivityObserver
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.data.repository.AnnouncementRepository
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.DeadlineRepository
import id.eelmoo.app.data.repository.Ilmu2SyncRepository
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.ScheduleItem
import id.eelmoo.app.ui.components.LoadingState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BerandaViewModel(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val deadlineRepository: DeadlineRepository,
    private val announcementRepository: AnnouncementRepository,
    private val profileRepository: ProfileRepository,
    private val ilmu2SyncRepository: Ilmu2SyncRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val refreshRemote: suspend () -> Unit = {},
    private val feedback: FeedbackBus = Feedback.bus,
) : ViewModel() {
    private val now = nowProvider()
    private val refreshing = MutableStateFlow(false)
    private val loaded = MutableStateFlow(false)

    private val content: Flow<Content> = semesterRepository.observeActive().flatMapLatest { semester ->
        val announcements = announcementRepository.observeVisible(now)
        val profile = profileRepository.observeProfile()
        val courses = semester?.let { courseRepository.observeCourses(it.id) } ?: flowOf(emptyList())
        val base = if (semester == null) {
            combine(announcements, profile) { items, user ->
                Content(emptyList(), 0, null, 0, items, user)
            }
        } else {
            combine(
                courseRepository.observeWeeklySchedule(semester.id),
                deadlineRepository.observeDeadlines(semester.id),
                announcements,
                profile,
            ) { schedule, deadlines, items, user ->
                val today = todayClasses(schedule)
                Content(
                    todayClasses = today.items,
                    todayClassTotal = today.total,
                    deadline = nearestDeadline(deadlines),
                    openDeadlines = deadlines.count { !it.isDone },
                    announcements = items,
                    profile = user,
                    schedule = schedule,
                )
            }
        }
        combine(base, courses, ilmu2SyncRepository.observeCachedCourses()) { core, courseList, ilmu2Courses ->
            core.copy(
                setup = SetupChecklist.from(
                    profile = core.profile,
                    courses = courseList,
                    slots = core.schedule,
                    ilmu2Courses = ilmu2Courses.size,
                    siamikKrs = courseList.size,
                ),
            )
        }
    }

    val uiState: StateFlow<BerandaUiState> = combine(
        content,
        connectivityObserver.isOnline,
        refreshing,
        loaded,
    ) { base, online, refreshingNow, isLoaded ->
        val hasContent = base.todayClasses.isNotEmpty() ||
            base.todayClassTotal > 0 ||
            base.deadline != null ||
            base.announcements.isNotEmpty() ||
            base.profile != null
        BerandaUiState(
            todayClasses = base.todayClasses,
            todayClassTotal = base.todayClassTotal,
            nearestDeadline = base.deadline,
            openDeadlineCount = base.openDeadlines,
            announcements = base.announcements.map {
                AnnouncementUi(it.id, it.title, it.body, it.publishedAt)
            },
            offline = !online,
            profileName = base.profile?.nama.orEmpty(),
            profilePrompt = base.profile == null,
            setup = base.setup,
            isRefreshing = refreshingNow,
            loading = LoadingState(
                isInitialLoading = !isLoaded,
                isRefreshing = refreshingNow,
                hasCachedContent = hasContent,
            ),
        )
    }.onEach {
        loaded.value = true
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BerandaUiState(loading = LoadingState(isInitialLoading = true)),
    )

    fun refresh() {
        if (refreshing.value) return
        refreshing.value = true
        viewModelScope.launch {
            runCatching { refreshRemote() }
                .onSuccess { feedback.success("Data berhasil diperbarui") }
                .onFailure {
                    feedback.error(
                        "Gagal memperbarui data",
                        retryLabel = "Coba lagi",
                        onRetry = ::refresh,
                    )
                }
            refreshing.value = false
        }
    }

    private fun todayClasses(schedule: List<ScheduleItem>): TodaySnapshot {
        val local = Instant.ofEpochMilli(now).atZone(zone)
        val today = local.dayOfWeek.value
        val nowMinutes = local.hour * 60 + local.minute
        val visible = schedule
            .filter { it.dayOfWeek == today && it.endMinutes > nowMinutes }
            .sortedBy { it.startMinutes }
        var nextTaken = false
        val mapped = visible.map { item ->
            val status = when {
                item.startMinutes <= nowMinutes && nowMinutes < item.endMinutes ->
                    TodayClassStatus.ONGOING
                !nextTaken -> {
                    nextTaken = true
                    TodayClassStatus.NEXT
                }
                else -> TodayClassStatus.UPCOMING
            }
            TodayClassUi(
                courseName = item.courseName,
                timeLabel = "${clock(item.startMinutes)}–${clock(item.endMinutes)}",
                room = item.room,
                startsAtMinutes = item.startMinutes,
                sks = item.sks,
                status = status,
            )
        }
        return TodaySnapshot(mapped.take(2), visible.size)
    }

    private fun nearestDeadline(deadlines: List<DeadlineEntity>): DeadlineUi? =
        deadlines
            .filterNot { it.isDone }
            .minByOrNull { it.dueAt }
            ?.let {
                val due = Instant.ofEpochMilli(it.dueAt).atZone(zone)
                DeadlineUi(
                    id = it.id,
                    title = it.title,
                    courseName = it.ilmuCourseName.orEmpty(),
                    dueLabel = due.format(DUE_FORMAT),
                    timeLabel = due.format(TIME_FORMAT),
                    url = it.url,
                    overdue = it.dueAt <= now,
                )
            }

    private fun clock(minutes: Int): String = String.format(Locale.US, "%02d.%02d", minutes / 60, minutes % 60)

    private data class TodaySnapshot(
        val items: List<TodayClassUi>,
        val total: Int,
    )

    private data class Content(
        val todayClasses: List<TodayClassUi>,
        val todayClassTotal: Int,
        val deadline: DeadlineUi?,
        val openDeadlines: Int,
        val announcements: List<AnnouncementEntity>,
        val profile: ProfileEntity?,
        val schedule: List<ScheduleItem> = emptyList(),
        val setup: List<SetupItem> = emptyList(),
    )

    companion object {
        private val DUE_FORMAT = DateTimeFormatter.ofPattern("d MMM, HH.mm", Locale.forLanguageTag("id-ID"))
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH.mm", Locale.forLanguageTag("id-ID"))

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = BerandaViewModel(
                semesterRepository = container.semesterRepository,
                courseRepository = container.courseRepository,
                deadlineRepository = container.deadlineRepository,
                announcementRepository = container.announcementRepository,
                profileRepository = container.profileRepository,
                ilmu2SyncRepository = container.ilmu2SyncRepository,
                connectivityObserver = container.connectivityObserver,
                refreshRemote = { container.remoteSyncRepository.refresh() },
            ) as T
        }
    }
}
