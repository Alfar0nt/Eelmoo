package id.eelmoo.app.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.core.network.ConnectivityObserver
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AppUiState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = true,
    val offline: Boolean = false,
)

class AppViewModel(
    settingsRepository: SettingsRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {
    val uiState: StateFlow<AppUiState> = combine(
        settingsRepository.themeMode,
        settingsRepository.dynamicColor,
        connectivityObserver.isOnline,
    ) { theme, dynamicColor, online ->
        AppUiState(themeMode = theme, dynamicColor = dynamicColor, offline = !online)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppUiState(),
    )
}
