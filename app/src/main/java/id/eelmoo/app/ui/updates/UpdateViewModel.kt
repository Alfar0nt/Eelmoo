package id.eelmoo.app.ui.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.BuildConfig
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.data.remote.UpdateCheck
import id.eelmoo.app.data.repository.UpdateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class UpdateUiState(
    val check: UpdateCheck = UpdateCheck.None,
    val dismissed: Boolean = false,
) {
    private val updates get() = when (check) {
        is UpdateCheck.Blocking -> check.updates
        is UpdateCheck.Optional -> check.updates
        UpdateCheck.None -> null
    }

    val isBlocking: Boolean get() = check is UpdateCheck.Blocking
    val isOptional: Boolean get() = check is UpdateCheck.Optional
    val visible: Boolean get() = isBlocking || (isOptional && !dismissed)
    val versionName: String? get() = updates?.latestVersionName
    val changelogId: String? get() = updates?.changelogId
    val apkUrl: String? get() = updates?.apkUrl
}

class UpdateViewModel(
    private val updateRepository: UpdateRepository,
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    private val openUrl: (String) -> Unit,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val feedback: FeedbackBus = Feedback.bus,
) : ViewModel() {
    private val dismissed = MutableStateFlow(false)

    val uiState: StateFlow<UpdateUiState> = combine(
        updateRepository.observe(currentVersionCode),
        dismissed,
    ) { check, isDismissed ->
        UpdateUiState(check = check, dismissed = isDismissed)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UpdateUiState(),
    )

    fun dismiss() {
        if (uiState.value.isOptional) dismissed.value = true
    }

    fun openUpdate() {
        val url = uiState.value.apkUrl ?: return
        if (!url.startsWith("https://")) {
            feedback.error("Tautan pembaruan tidak valid")
            return
        }
        feedback.info("Membuka halaman pembaruan")
        openUrl(url)
    }

    companion object {
        fun factory(
            container: id.eelmoo.app.AppContainer,
            openUrl: (String) -> Unit,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = UpdateViewModel(
                updateRepository = container.updateRepository,
                currentVersionCode = BuildConfig.VERSION_CODE,
                openUrl = openUrl,
            ) as T
        }
    }
}
