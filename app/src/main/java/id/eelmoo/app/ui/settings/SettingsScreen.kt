package id.eelmoo.app.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSwitchRow
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors
import kotlin.math.roundToInt

@Composable
fun SettingsRoute(
    container: AppContainer,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        onBack = onBack,
        onThemeChange = viewModel::setThemeMode,
        onDynamicColorChange = viewModel::setDynamicColor,
        onOffsetDraftChange = viewModel::setReminderOffsetDraft,
        onSaveOffset = viewModel::saveReminderOffset,
        onNotificationsChange = viewModel::setNotificationsEnabled,
        onAutofillChange = viewModel::setAutofillEnabled,
        onConsentNeverShowAgain = viewModel::setConsentNeverShowAgain,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOffsetDraftChange: (Int) -> Unit,
    onSaveOffset: () -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onAutofillChange: (Boolean, Boolean) -> Unit,
    onConsentNeverShowAgain: (Boolean) -> Unit,
) {
    val colors = LocalEelmooColors.current
    val context = LocalContext.current
    val offsetDescription = stringResource(R.string.settings_class_reminder)
    var showConsent by rememberSaveable { mutableStateOf(false) }
    var neverAgain by rememberSaveable { mutableStateOf(false) }
    var notificationDenied by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationDenied = !granted
        onNotificationsChange(granted)
    }
    LaunchedEffect(state.notificationsEnabled) {
        if (state.notificationsEnabled) notificationDenied = false
    }
    val permissionRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    val hasNotificationPermission = !permissionRequired

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 8.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header", contentType = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EelmooIconButton(
                    icon = EelmooIcon.BACK,
                    contentDescription = stringResource(R.string.settings_back_desc),
                    tint = colors.accent,
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.settings_title),
                    style = EelmooType.largeTitle,
                    color = colors.ink,
                )
            }
        }

        item(key = "appearance", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = stringResource(R.string.settings_section_appearance))
                EelmooCard {
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = EelmooType.bodyMedium,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(8.dp))
                    ThemeSelector(selected = state.themeMode, onSelect = onThemeChange)
                    Spacer(Modifier.height(8.dp))
                    EelmooSwitchRow(
                        title = stringResource(R.string.settings_dynamic_color),
                        hint = stringResource(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                R.string.settings_dynamic_color_hint
                            } else {
                                R.string.settings_dynamic_color_unavailable
                            },
                        ),
                        checked = state.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        onCheckedChange = onDynamicColorChange,
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    )
                }
            }
        }

        item(key = "reminders", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = stringResource(R.string.settings_section_reminders))
                EelmooCard {
                    Text(
                        text = stringResource(R.string.settings_class_reminder),
                        style = EelmooType.bodyMedium,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_class_reminder_value,
                            state.reminderOffsetDraft,
                        ),
                        style = EelmooType.subhead,
                        color = colors.muted,
                    )
                    Slider(
                        value = state.reminderOffsetDraft.toFloat(),
                        onValueChange = { onOffsetDraftChange(it.roundToInt()) },
                        valueRange = 5f..60f,
                        steps = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = offsetDescription
                            },
                    )
                    EelmooPrimaryButton(
                        text = stringResource(R.string.common_save),
                        onClick = onSaveOffset,
                        enabled = state.reminderOffsetDraft != state.classReminderOffset,
                    )
                }
                EelmooCard {
                    EelmooSwitchRow(
                        title = stringResource(R.string.settings_notifications),
                        hint = stringResource(R.string.settings_notifications_hint),
                        checked = state.notificationsEnabled && hasNotificationPermission,
                        onCheckedChange = { enabled ->
                            if (enabled && permissionRequired) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                notificationDenied = false
                                onNotificationsChange(enabled)
                            }
                        },
                    )
                    if (notificationDenied) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = colors.error.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_notification_denied),
                                    style = EelmooType.subhead,
                                    color = colors.error,
                                )
                                TextButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    },
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_open_app_settings),
                                        style = EelmooType.calloutMedium,
                                        color = colors.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "portal", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = stringResource(R.string.settings_section_portal))
                EelmooCard {
                    EelmooSwitchRow(
                        title = stringResource(R.string.settings_remember_credentials),
                        hint = stringResource(R.string.settings_remember_credentials_hint),
                        checked = state.siamikAutofillEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                if (state.consentNeverShowAgain) {
                                    onAutofillChange(true, true)
                                } else {
                                    neverAgain = false
                                    showConsent = true
                                }
                            } else {
                                onAutofillChange(false, false)
                            }
                        },
                    )
                    if (state.hasCredentials) {
                        Text(
                            text = stringResource(R.string.settings_remember_credentials_saved),
                            style = EelmooType.subhead,
                            color = colors.success,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_siamik_pull_hint),
                        style = EelmooType.subhead,
                        color = colors.muted,
                    )
                }
            }
        }
    }

    if (showConsent) {
        ConsentDialog(
            neverAgain = neverAgain,
            onNeverAgainChange = { neverAgain = it },
            onDismiss = { showConsent = false },
            onAccept = {
                showConsent = false
                onAutofillChange(true, true)
                if (neverAgain) onConsentNeverShowAgain(true)
            },
        )
    }
}

@Composable
private fun ThemeSelector(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    val colors = LocalEelmooColors.current
    val options = listOf(
        ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.segmentBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row {
            options.forEach { (mode, label) ->
                val active = selected == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(
                            if (active) colors.segmentActive else Color.Transparent,
                            RoundedCornerShape(12.dp),
                        )
                        .selectable(
                            selected = active,
                            role = Role.RadioButton,
                            onClick = { onSelect(mode) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = if (active) EelmooType.calloutMedium else EelmooType.callout,
                        color = if (active) colors.ink else colors.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsentDialog(
    neverAgain: Boolean,
    onNeverAgainChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onAccept: () -> Unit,
) {
    val colors = LocalEelmooColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(
                text = stringResource(R.string.settings_consent_title),
                style = EelmooType.title,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.settings_consent_body),
                    style = EelmooType.callout,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onNeverAgainChange(!neverAgain) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(
                        checked = neverAgain,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accentFill,
                            checkmarkColor = colors.onAccent,
                            uncheckedColor = colors.check,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.settings_consent_never_again),
                        style = EelmooType.callout,
                        color = colors.ink,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept) {
                Text(
                    text = stringResource(R.string.settings_consent_accept),
                    style = EelmooType.calloutMedium,
                    color = colors.accent,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    style = EelmooType.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}
