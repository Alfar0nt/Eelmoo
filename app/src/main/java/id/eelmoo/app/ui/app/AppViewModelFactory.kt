package id.eelmoo.app.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import id.eelmoo.app.AppContainer

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(
        settingsRepository = container.settingsRepository,
        connectivityObserver = container.connectivityObserver,
        updateRepository = container.updateRepository,
        remoteSyncRepository = container.remoteSyncRepository,
    ) as T
}
