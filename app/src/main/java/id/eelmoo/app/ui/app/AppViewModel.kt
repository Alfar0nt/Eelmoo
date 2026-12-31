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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val visualStyle: VisualStyle = VisualStyle.NEO_BRUTALISM,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = true,
    val offline: Boolean = false,
    val updateCheck: UpdateCheck = UpdateCheck.None,
)

class AppViewModel(
    settingsRepository: SettingsRepository,
    connectivityObserver: ConnectivityObserver,
    updateRepository: UpdateRepository,
    private val remoteSyncRepository: RemoteSyncRepository,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val feedback: FeedbackBus = Feedback.bus,
) : ViewModel() {
    val uiState: StateFlow<AppUiState> = combine(
        settingsRepository.visualStyle,
        settingsRepository.themeMode,
        settingsRepository.dynamicColor,
        connectivityObserver.isOnline,
        updateRepository.observe(BuildConfig.VERSION_CODE),
    ) { visualStyle, theme, dynamicColor, online, updateCheck ->
        AppUiState(
            visualStyle = visualStyle,
            themeMode = theme,
            dynamicColor = dynamicColor,
            offline = !online,
            updateCheck = updateCheck,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppUiState(),
    )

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
