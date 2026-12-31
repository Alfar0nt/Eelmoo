package id.eelmoo.app.ui.settings

import id.eelmoo.app.core.debug.DebugLog
import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun defaultThemeIsDark() = runTest(mainDispatcher.testDispatcher) {
        val vm = SettingsViewModel(FakeSettingsRepository(), FakeCredentialStore())
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, vm.uiState.value.themeMode)
    }

    @Test
    fun defaultVisualStyleIsNeoBrutalism() = runTest(mainDispatcher.testDispatcher) {
        val vm = SettingsViewModel(FakeSettingsRepository(), FakeCredentialStore())
        advanceUntilIdle()

        assertEquals(VisualStyle.NEO_BRUTALISM, vm.uiState.value.visualStyle)
    }

    @Test
    fun settingVisualStylePersists() = runTest(mainDispatcher.testDispatcher) {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(settings, FakeCredentialStore())
        advanceUntilIdle()

        vm.setVisualStyle(VisualStyle.APPLE_LIKE)
        advanceUntilIdle()

        assertEquals(VisualStyle.APPLE_LIKE, settings.visualStyle.value)
        assertEquals(VisualStyle.APPLE_LIKE, vm.uiState.value.visualStyle)
    }

    @Test
    fun switchingStylePreservesStoredDynamicColor() = runTest(mainDispatcher.testDispatcher) {
        val settings = FakeSettingsRepository().apply { dynamicColor.value = false }
        val vm = SettingsViewModel(settings, FakeCredentialStore())
        advanceUntilIdle()

        vm.setVisualStyle(VisualStyle.APPLE_LIKE)
        vm.setVisualStyle(VisualStyle.NEO_BRUTALISM)
        advanceUntilIdle()

        assertFalse(settings.dynamicColor.value)
        assertFalse(vm.uiState.value.dynamicColor)
    }

    @Test
    fun developerModePersistsAndExposesState() = runTest(mainDispatcher.testDispatcher) {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(settings, FakeCredentialStore())
        advanceUntilIdle()

        vm.setDeveloperMode(true)
        advanceUntilIdle()

        assertTrue(settings.developerMode.value)
        assertTrue(vm.uiState.value.developerMode)
    }

    @Test
    fun clearDebugLogEmptiesDebugRing() = runTest(mainDispatcher.testDispatcher) {
        DebugLog.clear()
        DebugLog.record("TEST", "entry")
        val vm = SettingsViewModel(FakeSettingsRepository(), FakeCredentialStore())
        advanceUntilIdle()

        vm.clearDebugLog()

        assertTrue(DebugLog.entries.value.isEmpty())
    }

    @Test
    fun settingThemeEmitsLight() = runTest(mainDispatcher.testDispatcher) {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(settings, FakeCredentialStore())
        advanceUntilIdle()

        vm.setThemeMode(ThemeMode.LIGHT)
        advanceUntilIdle()

        assertEquals(ThemeMode.LIGHT, settings.themeMode.value)
        assertEquals(ThemeMode.LIGHT, vm.uiState.value.themeMode)
    }

    @Test
    fun reminderOffsetIsCoercedToFiveThroughSixty() = runTest(mainDispatcher.testDispatcher) {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(settings, FakeCredentialStore())
        advanceUntilIdle()

        vm.setReminderOffsetDraft(1)
        vm.saveReminderOffset()
        advanceUntilIdle()
        assertEquals(5, settings.savedOffsets.last())

        vm.setReminderOffsetDraft(100)
        vm.saveReminderOffset()
        advanceUntilIdle()
        assertEquals(60, settings.savedOffsets.last())
    }

    @Test
    fun disablingAutofillClearsRememberedCredentialStore() = runTest(mainDispatcher.testDispatcher) {
        val settings = FakeSettingsRepository().apply { siamikAutofillEnabled.value = true }
        val credentials = FakeCredentialStore().apply { hasCredentials.value = true }
        val vm = SettingsViewModel(settings, credentials)
        advanceUntilIdle()

        vm.setAutofillEnabled(false, consentAccepted = false)
        advanceUntilIdle()

        assertEquals(1, credentials.clearCalls)
        assertFalse(settings.siamikAutofillEnabled.value)
        assertFalse(vm.uiState.value.siamikAutofillEnabled)
    }

    @Test
    fun enablingAutofillWithoutConsentDoesNotSave() = runTest(mainDispatcher.testDispatcher) {
        val settings = FakeSettingsRepository()
        val credentials = FakeCredentialStore()
        val vm = SettingsViewModel(settings, credentials)
        advanceUntilIdle()

        vm.setAutofillEnabled(true, consentAccepted = false)
        advanceUntilIdle()

        assertFalse(settings.siamikAutofillEnabled.value)
        assertEquals(0, credentials.saveCalls)
        assertFalse(vm.uiState.value.siamikAutofillEnabled)
    }

    @Test
    fun enablingAutofillWithConsentPersistsToggle() = runTest(mainDispatcher.testDispatcher) {
        val settings = FakeSettingsRepository()
        val vm = SettingsViewModel(settings, FakeCredentialStore())
        advanceUntilIdle()

        vm.setAutofillEnabled(true, consentAccepted = true)
        advanceUntilIdle()

        assertTrue(settings.siamikAutofillEnabled.value)
        assertTrue(vm.uiState.value.siamikAutofillEnabled)
    }
}

private class FakeSettingsRepository : SettingsRepository {
    override val visualStyle = MutableStateFlow(VisualStyle.NEO_BRUTALISM)
    override val developerMode = MutableStateFlow(false)
    override val onboardingSeen = MutableStateFlow(false)
    override val themeMode = MutableStateFlow(ThemeMode.DARK)
    override val dynamicColor = MutableStateFlow(true)
    override val classReminderOffsetMinutes = MutableStateFlow(15)
    override val notificationsEnabled = MutableStateFlow(true)
    override val consentNeverShowAgain = MutableStateFlow(false)
    override val siamikAutofillEnabled = MutableStateFlow(false)
    override val lastAnnouncementCheckAt = MutableStateFlow<Long?>(null)
    override val lastUpdateCheckAt = MutableStateFlow<Long?>(null)
    val savedOffsets = mutableListOf<Int>()

    override suspend fun setVisualStyle(style: VisualStyle) {
        visualStyle.value = style
    }

    override suspend fun setDeveloperMode(enabled: Boolean) {
        developerMode.value = enabled
    }

    override suspend fun setOnboardingSeen(seen: Boolean) {
        onboardingSeen.value = seen
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dynamicColor.value = enabled
    }

    override suspend fun setClassReminderOffsetMinutes(minutes: Int) {
        val coerced = minutes.coerceIn(5, 60)
        classReminderOffsetMinutes.value = coerced
        savedOffsets += coerced
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        notificationsEnabled.value = enabled
    }

    override suspend fun setConsentNeverShowAgain(never: Boolean) {
        consentNeverShowAgain.value = never
    }

    override suspend fun setSiamikAutofillEnabled(enabled: Boolean) {
        siamikAutofillEnabled.value = enabled
    }

    override suspend fun setLastAnnouncementCheckAt(epochMs: Long) {
        lastAnnouncementCheckAt.value = epochMs
    }

    override suspend fun setLastUpdateCheckAt(epochMs: Long) {
        lastUpdateCheckAt.value = epochMs
    }
}

private class FakeCredentialStore : SecureCredentialStore {
    override val hasCredentials = MutableStateFlow(false)
    var saveCalls = 0
    var clearCalls = 0

    override suspend fun save(npm: String, password: String) {
        saveCalls++
        hasCredentials.value = true
    }

    override suspend fun read(): Pair<String, String>? = null

    override suspend fun clear() {
        clearCalls++
        hasCredentials.value = false
    }
}
