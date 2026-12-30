package id.eelmoo.app.ui.roadmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.RoadmapRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoadmapMilestoneUi(
    val type: String,
    val semesterRange: String,
    val summary: String,
)

data class RoadmapUiState(
    val prodi: String = "",
    val milestones: List<RoadmapMilestoneUi> = emptyList(),
    val noProdi: Boolean = true,
    val unavailable: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class RoadmapViewModel(
    private val profileRepository: ProfileRepository,
    private val roadmapRepository: RoadmapRepository,
    private val refreshRemote: suspend () -> Unit = {},
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val profile = profileRepository.observeProfile()
    private val milestones = profile.flatMapLatest { user ->
        val prodi = user?.prodi?.trim().orEmpty()
        if (prodi.isEmpty()) flowOf(emptyList()) else roadmapRepository.observeMilestones(prodi)
    }

    val uiState: StateFlow<RoadmapUiState> = combine(
        profile,
        milestones,
        refreshing,
        error,
    ) { user, items, isRefreshing, currentError ->
        val prodi = user?.prodi?.trim().orEmpty()
        RoadmapUiState(
            prodi = prodi,
            milestones = items.map {
                RoadmapMilestoneUi(
                    type = it.type,
                    semesterRange = it.semesterRange,
                    summary = it.summary,
                )
            },
            noProdi = prodi.isEmpty(),
            unavailable = prodi.isNotEmpty() && items.isEmpty(),
            isRefreshing = isRefreshing,
            error = currentError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = RoadmapUiState(),
    )

    fun refresh() {
        if (refreshing.value) return
        refreshing.value = true
        error.value = null
        viewModelScope.launch {
            val result = runCatching { refreshRemote() }
            error.value = result.exceptionOrNull()?.message
            refreshing.value = false
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = RoadmapViewModel(
                profileRepository = container.profileRepository,
                roadmapRepository = container.roadmapRepository,
                refreshRemote = { container.remoteSyncRepository.refresh() },
            ) as T
        }
    }
}
