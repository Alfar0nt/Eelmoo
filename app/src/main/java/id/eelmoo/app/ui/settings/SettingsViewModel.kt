package id.eelmoo.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.core.debug.DebugLog
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.components.LoadingState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val visualStyle: VisualStyle = VisualStyle.NEO_BRUTALISM,
    val developerMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val classReminderOffset: Int = 15,
    val reminderOffsetDraft: Int = 15,
    val siamikAutofillEnabled: Boolean = false,
    val hasCredentials: Boolean = false,
    val consentNeverShowAgain: Boolean = false,
    val loading: LoadingState = LoadingState(),
    val wipeStep: Int = 0,
    val wipeInput: String = "",
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val credentialStore: SecureCredentialStore,
    private val feedback: FeedbackBus = Feedback.bus,
    private val wipeAllData: suspend () -> Unit = {},
    private val onNotificationsChanged: (Boolean) -> Unit = {},
    private val onReminderOffsetSaved: () -> Unit = {},
) : ViewModel() {
    private val draft = MutableStateFlow<Int?>(null)
    private val loaded = MutableStateFlow(false)
    private val wipe = MutableStateFlow(WipeState())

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
        settingsRepository.developerMode,
        credentialStore.hasCredentials,
        draft,
    ) { consent, developerMode, hasCredentials, draftOffset ->
        MetaState(consent, developerMode, hasCredentials, draftOffset)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsState,
        settingsRepository.siamikAutofillEnabled,
        metaState,
        loaded,
        wipe,
    ) { base, autofill, meta, isLoaded, wipeState ->
        SettingsUiState(
            visualStyle = base.visualStyle,
            developerMode = meta.developerMode,
            themeMode = base.themeMode,
            dynamicColor = base.dynamicColor,
            notificationsEnabled = base.notificationsEnabled,
            classReminderOffset = base.classReminderOffset,
            reminderOffsetDraft = (meta.draftOffset ?: base.classReminderOffset).coerceIn(5, 60),
            siamikAutofillEnabled = autofill,
            hasCredentials = meta.hasCredentials,
            consentNeverShowAgain = meta.consentNeverShowAgain,
            loading = LoadingState(isInitialLoading = !isLoaded),
            wipeStep = wipeState.step,
            wipeInput = wipeState.input,
        )
    }.onEach {
        loaded.value = true
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsUiState(loading = LoadingState(isInitialLoading = true)),
    )

    fun setVisualStyle(style: VisualStyle) {
        DebugLog.record("SETTINGS", "visual style=${style.name}")
        viewModelScope.launch { settingsRepository.setVisualStyle(style) }
    }

    fun setDeveloperMode(enabled: Boolean) {
        DebugLog.record("SETTINGS", "developer mode=$enabled")
        viewModelScope.launch { settingsRepository.setDeveloperMode(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        DebugLog.record("SETTINGS", "theme mode=${mode.name}")
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        DebugLog.record("SETTINGS", "dynamic color=$enabled")
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
            onNotificationsChanged(enabled)
        }
    }

    fun setReminderOffsetDraft(minutes: Int) {
        draft.value = minutes.coerceIn(5, 60)
    }

    fun saveReminderOffset() {
        val value = (draft.value ?: uiState.value.classReminderOffset).coerceIn(5, 60)
        draft.value = value
        viewModelScope.launch {
            settingsRepository.setClassReminderOffsetMinutes(value)
            onReminderOffsetSaved()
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

    fun clearDebugLog() {
        DebugLog.clear()
        feedback.info("Log debug dibersihkan")
    }

    fun startWipe() {
        wipe.value = WipeState(step = 1, input = "")
    }

    fun setWipeInput(value: String) {
        wipe.value = wipe.value.copy(input = value)
    }

    fun cancelWipe() {
        wipe.value = WipeState()
    }

    fun confirmWipePhrase() {
        val current = wipe.value
        when (current.step) {
            1 -> if (current.input.trim() == WIPE_PHRASE_1) {
                wipe.value = WipeState(step = 2, input = "")
            }
            2 -> if (current.input.trim() == WIPE_PHRASE_2) {
                viewModelScope.launch {
                    wipeAllData()
                    settingsRepository.setOnboardingSeen(false)
                    settingsRepository.setLegalAccepted(false)
                    wipe.value = WipeState()
                    feedback.success("Data aplikasi dihapus")
                }
            }
        }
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
        val developerMode: Boolean,
        val hasCredentials: Boolean,
        val draftOffset: Int?,
    )

    private data class WipeState(
        val step: Int = 0,
        val input: String = "",
    )

    companion object {
        private const val WIPE_PHRASE_1 = "yakin"
        private const val WIPE_PHRASE_2 = "yakin banget"

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                settingsRepository = container.settingsRepository,
                credentialStore = container.credentialStore,
                wipeAllData = { container.wipeAllData.wipeAllData() },
                onNotificationsChanged = { enabled ->
                    if (enabled) container.reminderScheduler.rebuildAll()
                    else container.reminderScheduler.cancelAll()
                },
                onReminderOffsetSaved = { container.reminderScheduler.rebuildAll() },
            ) as T
        }
    }
}
