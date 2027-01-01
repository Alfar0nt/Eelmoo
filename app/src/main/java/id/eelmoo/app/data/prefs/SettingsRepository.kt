package id.eelmoo.app.data.prefs

import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SettingsRepository {
    val visualStyle: Flow<VisualStyle>
    val developerMode: Flow<Boolean>
    val onboardingSeen: Flow<Boolean>
    val legalAccepted: Flow<Boolean>
    val themeMode: Flow<ThemeMode>
    val dynamicColor: Flow<Boolean>
    val classReminderOffsetMinutes: Flow<Int>
    val notificationsEnabled: Flow<Boolean>
    val consentNeverShowAgain: Flow<Boolean>
    val siamikAutofillEnabled: Flow<Boolean>
    val lastAnnouncementCheckAt: Flow<Long?>
    val lastUpdateCheckAt: Flow<Long?>

    suspend fun setVisualStyle(style: VisualStyle)
    suspend fun setDeveloperMode(enabled: Boolean)
    suspend fun setOnboardingSeen(seen: Boolean)
    suspend fun setLegalAccepted(accepted: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setClassReminderOffsetMinutes(minutes: Int)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setConsentNeverShowAgain(never: Boolean)
    suspend fun setSiamikAutofillEnabled(enabled: Boolean)
    suspend fun setLastAnnouncementCheckAt(epochMs: Long)
    suspend fun setLastUpdateCheckAt(epochMs: Long)
}

class SettingsRepositoryImpl(private val store: SettingsStore) : SettingsRepository {
    private val data = store.data

    override val visualStyle: Flow<VisualStyle> = data.map { proto ->
        if (!proto.hasVisualStyle()) {
            VisualStyle.NEO_BRUTALISM
        } else {
            runCatching { VisualStyle.valueOf(proto.visualStyle) }
                .getOrDefault(VisualStyle.NEO_BRUTALISM)
        }
    }

    override val developerMode: Flow<Boolean> = data.map { proto ->
        if (proto.hasDeveloperMode()) proto.developerMode else false
    }

    override val onboardingSeen: Flow<Boolean> = data.map { proto ->
        if (proto.hasOnboardingSeen()) proto.onboardingSeen else false
    }

    override val legalAccepted: Flow<Boolean> = data.map { proto ->
        if (proto.hasLegalAccepted()) proto.legalAccepted else false
    }

    override val themeMode: Flow<ThemeMode> = data.map { proto ->
        if (!proto.hasThemeMode()) {
            ThemeMode.DARK
        } else {
            runCatching { ThemeMode.valueOf(proto.themeMode) }.getOrDefault(ThemeMode.DARK)
        }
    }

    override val dynamicColor: Flow<Boolean> = data.map { proto ->
        if (proto.hasDynamicColor()) proto.dynamicColor else true
    }

    override val classReminderOffsetMinutes: Flow<Int> = data.map { proto ->
        if (proto.hasClassReminderOffsetMinutes()) {
            proto.classReminderOffsetMinutes.coerceIn(5, 60)
        } else {
            15
        }
    }

    override val notificationsEnabled: Flow<Boolean> = data.map { proto ->
        if (proto.hasNotificationsEnabled()) proto.notificationsEnabled else true
    }

    override val consentNeverShowAgain: Flow<Boolean> = data.map { it.consentNeverShowAgain }

    override val siamikAutofillEnabled: Flow<Boolean> = data.map { it.siamikAutofillEnabled }

    override val lastAnnouncementCheckAt: Flow<Long?> = data.map { proto ->
        if (proto.hasLastAnnouncementCheckAt()) proto.lastAnnouncementCheckAt else null
    }

    override val lastUpdateCheckAt: Flow<Long?> = data.map { proto ->
        if (proto.hasLastUpdateCheckAt()) proto.lastUpdateCheckAt else null
    }

    override suspend fun setVisualStyle(style: VisualStyle) {
        store.update { it.toBuilder().setVisualStyle(style.name).build() }
    }

    override suspend fun setDeveloperMode(enabled: Boolean) {
        store.update { it.toBuilder().setDeveloperMode(enabled).build() }
    }

    override suspend fun setOnboardingSeen(seen: Boolean) {
        store.update { it.toBuilder().setOnboardingSeen(seen).build() }
    }

    override suspend fun setLegalAccepted(accepted: Boolean) {
        store.update { it.toBuilder().setLegalAccepted(accepted).build() }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        store.update { it.toBuilder().setThemeMode(mode.name).build() }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        store.update { it.toBuilder().setDynamicColor(enabled).build() }
    }

    override suspend fun setClassReminderOffsetMinutes(minutes: Int) {
        store.update {
            it.toBuilder()
                .setClassReminderOffsetMinutes(minutes.coerceIn(5, 60))
                .build()
        }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        store.update { it.toBuilder().setNotificationsEnabled(enabled).build() }
    }

    override suspend fun setConsentNeverShowAgain(never: Boolean) {
        store.update { it.toBuilder().setConsentNeverShowAgain(never).build() }
    }

    override suspend fun setSiamikAutofillEnabled(enabled: Boolean) {
        store.update { it.toBuilder().setSiamikAutofillEnabled(enabled).build() }
    }

    override suspend fun setLastAnnouncementCheckAt(epochMs: Long) {
        store.update { it.toBuilder().setLastAnnouncementCheckAt(epochMs).build() }
    }

    override suspend fun setLastUpdateCheckAt(epochMs: Long) {
        store.update { it.toBuilder().setLastUpdateCheckAt(epochMs).build() }
    }
}
