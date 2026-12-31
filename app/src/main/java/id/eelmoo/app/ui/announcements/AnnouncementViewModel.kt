package id.eelmoo.app.ui.announcements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.repository.AnnouncementRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.PromptState
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.Term
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AnnouncementUiState(
    val visibleAnnouncements: List<AnnouncementEntity> = emptyList(),
    val rolloverPopup: AnnouncementEntity? = null,
    val rolloverTarget: RolloverTarget? = null,
    val banner: AnnouncementEntity? = null,
    val bannerTarget: RolloverTarget? = null,
    val detail: AnnouncementEntity? = null,
)

fun AnnouncementEntity.rolloverTargetOrNull(): RolloverTarget? {
    if (actionType != "start_new_semester") return null
    val year = actionAcademicYear ?: return null
    val term = when (actionTerm) {
        Term.GANJIL.label -> Term.GANJIL
        Term.GENAP.label -> Term.GENAP
        else -> return null
    }
    val number = actionSemester ?: return null
    if (!Regex("^\\d{4}/\\d{4}$").matches(year) || number !in 1..14) return null
    return RolloverTarget(year, term, number)
}

fun RolloverTarget.matches(semester: SemesterEntity?): Boolean =
    semester != null &&
        semester.academicYear == academicYear &&
        semester.term == term &&
        semester.number == number

class AnnouncementViewModel(
    private val announcementRepository: AnnouncementRepository,
    private val semesterRepository: SemesterRepository,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val feedback: FeedbackBus = Feedback.bus,
) : ViewModel() {
    private val now = nowProvider()
    private val detailId = MutableStateFlow<String?>(null)
    private val visible = announcementRepository.observeVisible(now)
    private val pending = announcementRepository.observePendingRollover(now)
    private val active = semesterRepository.observeActive()

    val uiState: StateFlow<AnnouncementUiState> = combine(
        visible,
        pending,
        active,
        detailId,
    ) { visibleItems, pendingItem, activeSemester, selectedDetailId ->
        val pendingTarget = pendingItem?.rolloverTargetOrNull()
        val popup = if (
            pendingItem != null &&
            pendingTarget != null &&
            !pendingTarget.matches(activeSemester)
        ) {
            pendingItem
        } else {
            null
        }
        val bannerItem = visibleItems.firstOrNull {
            it.promptState != PromptState.ACTED && it.rolloverTargetOrNull() != null
        }
        AnnouncementUiState(
            visibleAnnouncements = visibleItems,
            rolloverPopup = popup,
            rolloverTarget = popup?.rolloverTargetOrNull(),
            banner = bannerItem,
            bannerTarget = bannerItem?.rolloverTargetOrNull(),
            detail = visibleItems.firstOrNull { it.id == selectedDetailId },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AnnouncementUiState(),
    )

    init {
        viewModelScope.launch {
            combine(pending, active) { pendingItem, activeSemester ->
                pendingItem to activeSemester
            }.collect { (pendingItem, activeSemester) ->
                if (pendingItem != null) {
                    val target = pendingItem.rolloverTargetOrNull()
                    if (target != null && target.matches(activeSemester)) {
                        announcementRepository.setPromptState(pendingItem.id, PromptState.ACTED)
                    }
                }
            }
        }
    }

    fun dismissRollover() {
        val item = uiState.value.rolloverPopup ?: return
        viewModelScope.launch {
            runCatching {
                announcementRepository.setPromptState(item.id, PromptState.DISMISSED)
            }.onSuccess {
                feedback.info("Pengingat ditunda")
            }.onFailure {
                feedback.error(
                    "Gagal menunda pengingat",
                    retryLabel = "Coba lagi",
                    onRetry = ::dismissRollover,
                )
            }
        }
    }

    fun openDetail(id: String) {
        detailId.value = id
    }

    fun dismissDetail() {
        detailId.value = null
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AnnouncementViewModel(
                announcementRepository = container.announcementRepository,
                semesterRepository = container.semesterRepository,
            ) as T
        }
    }
}
