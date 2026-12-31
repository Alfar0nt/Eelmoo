package id.eelmoo.app.ui.semester

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.data.repository.AnnouncementRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.PromptState
import id.eelmoo.app.domain.model.RolloverResult
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.Term
import id.eelmoo.app.ui.announcements.rolloverTargetOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SemesterWizardUiState(
    val academicYear: String = "",
    val term: Term = Term.GANJIL,
    val number: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val completed: RolloverResult? = null,
    val checklistVisible: Boolean = false,
)

class SemesterViewModel(
    private val semesterRepository: SemesterRepository,
    private val announcementRepository: AnnouncementRepository,
    private val initialTarget: RolloverTarget? = null,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private val _uiState = MutableStateFlow(SemesterWizardUiState())
    val uiState: StateFlow<SemesterWizardUiState> = _uiState.asStateFlow()
    private var edited = false

    init {
        viewModelScope.launch {
            val active = runCatching {
                semesterRepository.getActive() ?: semesterRepository.ensureInitial(nowProvider())
            }.getOrNull()
            if (active != null) {
                applyTarget(initialTarget ?: defaultTarget(active), edited = initialTarget != null)
            }
            if (initialTarget == null) {
                announcementRepository.observePendingRollover(nowProvider()).collect { pending ->
                    val target = pending?.rolloverTargetOrNull() ?: return@collect
                    val currentActive = runCatching { semesterRepository.getActive() }.getOrNull()
                    if (currentActive != null && target.matchesActive(currentActive)) {
                        announcementRepository.setPromptState(pending.id, PromptState.ACTED)
                    } else if (!edited && _uiState.value.completed == null) {
                        applyTarget(target, edited = false)
                    }
                }
            }
        }
    }

    fun setAcademicYear(value: String) {
        edited = true
        _uiState.update { it.copy(academicYear = value, error = null) }
    }

    fun setTerm(term: Term) {
        edited = true
        _uiState.update { it.copy(term = term, error = null) }
    }

    fun setNumber(value: String) {
        edited = true
        _uiState.update { it.copy(number = value.filter { ch -> ch.isDigit() }, error = null) }
    }

    fun confirmRollover() {
        val state = _uiState.value
        if (state.isSaving || state.completed != null) return
        val year = state.academicYear.trim()
        val number = state.number.trim().toIntOrNull()
        val error = when {
            !Regex("^\\d{4}/\\d{4}$").matches(year) -> "Tahun akademik harus berformat YYYY/YYYY"
            number == null || number !in 1..14 -> "Semester harus antara 1 dan 14"
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }
        val target = RolloverTarget(year, state.term, number!!)
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val result = semesterRepository.rollover(target, nowProvider())
                val resultMatches = result.semester.academicYear == target.academicYear &&
                    result.semester.term == target.term &&
                    result.semester.number == target.number
                if (resultMatches) markMatchingAnnouncementActed(target)
                Feedback.bus.success("Semester baru aktif")
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        completed = result,
                        checklistVisible = resultMatches,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                Feedback.bus.error("Gagal memulai semester baru")
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = e.message ?: "Gagal memulai semester baru",
                    )
                }
            }
        }
    }

    private suspend fun markMatchingAnnouncementActed(target: RolloverTarget) {
        val visible = runCatching { announcementRepository.observeVisible(nowProvider()).first() }
            .getOrDefault(emptyList())
        visible
            .firstOrNull { it.rolloverTargetOrNull() == target && it.promptState != PromptState.ACTED }
            ?.let { announcementRepository.setPromptState(it.id, PromptState.ACTED) }
    }

    private fun applyTarget(target: RolloverTarget, edited: Boolean) {
        this.edited = edited
        _uiState.update {
            it.copy(
                academicYear = target.academicYear,
                term = target.term,
                number = target.number.toString(),
                error = null,
            )
        }
    }

    private fun defaultTarget(active: SemesterEntity): RolloverTarget =
        when (active.term) {
            Term.GANJIL -> RolloverTarget(
                academicYear = active.academicYear,
                term = Term.GENAP,
                number = active.number + 1,
            )
            Term.GENAP -> {
                val years = active.academicYear.split("/")
                val nextYear = if (years.size == 2) {
                    val start = years[0].toIntOrNull() ?: 0
                    val end = years[1].toIntOrNull() ?: (start + 1)
                    "${start + 1}/${end + 1}"
                } else {
                    active.academicYear
                }
                RolloverTarget(academicYear = nextYear, term = Term.GANJIL, number = active.number + 1)
            }
        }

    private fun RolloverTarget.matchesActive(active: SemesterEntity): Boolean =
        active.academicYear == academicYear && active.term == term && active.number == number

    companion object {
        fun factory(
            container: AppContainer,
            initialTarget: RolloverTarget? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SemesterViewModel(
                semesterRepository = container.semesterRepository,
                announcementRepository = container.announcementRepository,
                initialTarget = initialTarget,
            ) as T
        }
    }
}
