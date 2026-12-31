package id.eelmoo.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val visualStyle: VisualStyle = VisualStyle.NEO_BRUTALISM,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val classReminderOffset: Int = 15,
    val reminderOffsetDraft: Int = 15,
    val siamikAutofillEnabled: Boolean = false,
    val hasCredentials: Boolean = false,
    val consentNeverShowAgain: Boolean = false,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val credentialStore: SecureCredentialStore,
    private val feedback: FeedbackBus = Feedback.bus,
) : ViewModel() {
    private val draft = MutableStateFlow<Int?>(null)

    private val settingsState: Flow<BaseSettings> = combine(
        settingsRepository.visualStyle,
        settingsRepository.themeMode,
        settingsRepository.dynamicColor,
        settingsRepository.notificationsEnabled,
        settingsRepository.classReminderOffsetMinutes,
    ) { style, theme, dynamic, notifications, offset ->
        BaseSettings(style, theme, dynamic, notifications, offset)
    }

    private val metaState: Flow<MetaState> = combine(
        settingsRepository.consentNeverShowAgain,
        credentialStore.hasCredentials,
        draft,
    ) { consent, hasCredentials, draftOffset ->
        MetaState(consent, hasCredentials, draftOffset)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsState,
        settingsRepository.siamikAutofillEnabled,
        metaState,
    ) { base, autofill, meta ->
        SettingsUiState(
            visualStyle = base.visualStyle,
            themeMode = base.themeMode,
            dynamicColor = base.dynamicColor,
            notificationsEnabled = base.notificationsEnabled,
            classReminderOffset = base.classReminderOffset,
            reminderOffsetDraft = (meta.draftOffset ?: base.classReminderOffset).coerceIn(5, 60),
            siamikAutofillEnabled = autofill,
            hasCredentials = meta.hasCredentials,
            consentNeverShowAgain = meta.consentNeverShowAgain,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsUiState(),
    )

    fun setVisualStyle(style: VisualStyle) {
        viewModelScope.launch { settingsRepository.setVisualStyle(style) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    }

    fun setReminderOffsetDraft(minutes: Int) {
        draft.value = minutes.coerceIn(5, 60)
    }

    fun saveReminderOffset() {
        val value = (draft.value ?: uiState.value.classReminderOffset).coerceIn(5, 60)
        draft.value = value
        viewModelScope.launch {
            settingsRepository.setClassReminderOffsetMinutes(value)
            feedback.success("Pengingat kelas disimpan")
        }
    }

    fun setAutofillEnabled(enabled: Boolean, consentAccepted: Boolean) {
        if (enabled) {
            if (!consentAccepted) return
            viewModelScope.launch {
                settingsRepository.setSiamikAutofillEnabled(true)
                feedback.success("Ingat NPM & Password diaktifkan")
            }
        } else {
            viewModelScope.launch {
                credentialStore.clear()
                settingsRepository.setSiamikAutofillEnabled(false)
                feedback.info("Kredensial tersimpan dihapus")
            }
        }
    }

    fun setConsentNeverShowAgain(never: Boolean) {
        viewModelScope.launch { settingsRepository.setConsentNeverShowAgain(never) }
    }

    fun saveCredentials(npm: String, password: String, consentAccepted: Boolean) {
        if (!consentAccepted || npm.isBlank() || password.isBlank()) return
        viewModelScope.launch {
            credentialStore.save(npm.trim(), password)
            settingsRepository.setSiamikAutofillEnabled(true)
            feedback.success("Kredensial tersimpan")
        }
    }

    private data class BaseSettings(
        val visualStyle: VisualStyle,
        val themeMode: ThemeMode,
        val dynamicColor: Boolean,
        val notificationsEnabled: Boolean,
        val classReminderOffset: Int,
    )

    private data class MetaState(
        val consentNeverShowAgain: Boolean,
        val hasCredentials: Boolean,
        val draftOffset: Int?,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                settingsRepository = container.settingsRepository,
                credentialStore = container.credentialStore,
            ) as T
        }
    }
}
