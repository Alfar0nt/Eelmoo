package id.eelmoo.app.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.BuildConfig
import id.eelmoo.app.AppContainer
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.core.network.ConnectivityObserver
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.data.remote.UpdateCheck
import id.eelmoo.app.data.repository.RemoteSyncRepository
import id.eelmoo.app.data.repository.UpdateRepository
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val visualStyle: VisualStyle = VisualStyle.NEO_BRUTALISM,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = true,
    val onboardingSeen: Boolean = false,
    val legalAccepted: Boolean = false,
    val onboardingResolved: Boolean = false,
    val offline: Boolean = false,
    val updateCheck: UpdateCheck = UpdateCheck.None,
)

private data class SettingsSnapshot(
    val visualStyle: VisualStyle = VisualStyle.NEO_BRUTALISM,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = true,
    val onboardingSeen: Boolean = false,
    val legalAccepted: Boolean = false,
)

class AppViewModel(
    private val settingsRepository: SettingsRepository,
    connectivityObserver: ConnectivityObserver,
    updateRepository: UpdateRepository,
    private val remoteSyncRepository: RemoteSyncRepository,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val feedback: FeedbackBus = Feedback.bus,
) : ViewModel() {
    private val settings: Flow<SettingsSnapshot> = combine(
        settingsRepository.visualStyle,
        settingsRepository.themeMode,
        settingsRepository.dynamicColor,
        settingsRepository.onboardingSeen,
        settingsRepository.legalAccepted,
    ) { visualStyle, theme, dynamicColor, onboardingSeen, legalAccepted ->
        SettingsSnapshot(
            visualStyle = visualStyle,
            themeMode = theme,
            dynamicColor = dynamicColor,
            onboardingSeen = onboardingSeen,
            legalAccepted = legalAccepted,
        )
    }

    val uiState: StateFlow<AppUiState> = combine(
        settings,
        connectivityObserver.isOnline,
        updateRepository.observe(BuildConfig.VERSION_CODE),
    ) { snapshot, online, updateCheck ->
        AppUiState(
            visualStyle = snapshot.visualStyle,
            themeMode = snapshot.themeMode,
            dynamicColor = snapshot.dynamicColor,
            onboardingSeen = snapshot.onboardingSeen,
            legalAccepted = snapshot.legalAccepted,
            onboardingResolved = true,
            offline = !online,
            updateCheck = updateCheck,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppUiState(),
    )

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingSeen(true)
            settingsRepository.setLegalAccepted(true)
        }
    }

    fun refreshRemote() {
        viewModelScope.launch {
            runCatching { remoteSyncRepository.refresh(nowProvider()) }
                .onSuccess { feedback.success("Data berhasil diperbarui") }
                .onFailure {
                    feedback.error(
                        "Gagal memperbarui data",
                        retryLabel = "Coba lagi",
                        onRetry = ::refreshRemote,
                    )
                }
        }
    }
}
