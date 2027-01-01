package id.eelmoo.app.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.BuildConfig
import id.eelmoo.app.R
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooPushedHeader
import id.eelmoo.app.ui.components.EelmooSegmentedControl
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EelmooSkeleton
import id.eelmoo.app.ui.components.EelmooSkeletonList
import id.eelmoo.app.ui.components.EelmooSwitchRow
import id.eelmoo.app.ui.components.EelmooTextButton
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.components.rememberSkeletonVisible
import id.eelmoo.app.ui.portal.ConsentDialog
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import kotlin.math.roundToInt

@Composable
fun SettingsRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenDebugLog: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        onBack = onBack,
        onStyleChange = viewModel::setVisualStyle,
        onDeveloperModeChange = viewModel::setDeveloperMode,
        onOpenDebugLog = onOpenDebugLog,
        onOpenAbout = onOpenAbout,
        onClearDebugLog = viewModel::clearDebugLog,
        onThemeChange = viewModel::setThemeMode,
        onDynamicColorChange = viewModel::setDynamicColor,
        onOffsetDraftChange = viewModel::setReminderOffsetDraft,
        onSaveOffset = viewModel::saveReminderOffset,
        onNotificationsChange = viewModel::setNotificationsEnabled,
        onAutofillChange = viewModel::setAutofillEnabled,
        onConsentNeverShowAgain = viewModel::setConsentNeverShowAgain,
        onWipeStart = viewModel::startWipe,
        onWipeInputChange = viewModel::setWipeInput,
        onWipeCancel = viewModel::cancelWipe,
        onWipeConfirm = viewModel::confirmWipePhrase,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onStyleChange: (VisualStyle) -> Unit,
    onDeveloperModeChange: (Boolean) -> Unit,
    onOpenDebugLog: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onClearDebugLog: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOffsetDraftChange: (Int) -> Unit,
    onSaveOffset: () -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onAutofillChange: (Boolean, Boolean) -> Unit,
    onConsentNeverShowAgain: (Boolean) -> Unit,
    onWipeStart: () -> Unit = {},
    onWipeInputChange: (String) -> Unit = {},
    onWipeCancel: () -> Unit = {},
    onWipeConfirm: () -> Unit = {},
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val showSkeleton = rememberSkeletonVisible(state.loading)
    if (showSkeleton) {
        EelmooSkeletonList(
            modifier = Modifier.fillMaxSize().padding(design.screenPadding()),
            label = stringResource(R.string.loading_skeleton),
            itemCount = 4,
        ) { index ->
            EelmooSkeleton(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (index == 0) 56.dp else 78.dp),
            )
        }
        return
    }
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
    val notificationsOn = state.notificationsEnabled && hasNotificationPermission

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = design.screenPadding(),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
        item(key = "header", contentType = "header") {
            EelmooPushedHeader(
                title = stringResource(R.string.settings_title),
                backContentDescription = stringResource(R.string.settings_back_desc),
                eyebrow = stringResource(R.string.eyebrow_settings),
                onBack = onBack,
            )
        }

        item(key = "appearance", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.settings_section_appearance))
                EelmooCard {
                    Text(
                        text = stringResource(R.string.settings_visual_style),
                        style = design.type.bodyMedium,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(design.spacing.tight))
                    EelmooSegmentedControl(
                        options = listOf(
                            VisualStyle.NEO_BRUTALISM to stringResource(R.string.settings_style_neo),
                            VisualStyle.APPLE_LIKE to stringResource(R.string.settings_style_apple),
                        ),
                        selected = state.visualStyle,
                        onSelect = onStyleChange,
                        role = androidx.compose.ui.semantics.Role.RadioButton,
                    )
                    Spacer(Modifier.height(design.spacing.tight))
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = design.type.bodyMedium,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(design.spacing.tight))
                    EelmooSegmentedControl(
                        options = listOf(
                            ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                            ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                            ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                        ),
                        selected = state.themeMode,
                        onSelect = onThemeChange,
                        role = androidx.compose.ui.semantics.Role.RadioButton,
                    )
                    Spacer(Modifier.height(design.spacing.tight))
                    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    val dynamicAvailable = dynamicSupported &&
                        state.visualStyle == VisualStyle.APPLE_LIKE
                    EelmooSwitchRow(
                        title = stringResource(R.string.settings_dynamic_color),
                        hint = stringResource(
                            when {
                                !dynamicSupported -> R.string.settings_dynamic_color_unavailable
                                state.visualStyle == VisualStyle.NEO_BRUTALISM ->
                                    R.string.settings_dynamic_color_neo_hint
                                else -> R.string.settings_dynamic_color_hint
                            },
                        ),
                        checked = state.dynamicColor && dynamicAvailable,
                        onCheckedChange = onDynamicColorChange,
                        enabled = dynamicAvailable,
                    )
                }
            }
        }

        item(key = "reminders", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.settings_section_reminders))
                EelmooCard {
                    EelmooSwitchRow(
                        title = stringResource(R.string.settings_notifications),
                        hint = stringResource(R.string.settings_notifications_hint),
                        checked = notificationsOn,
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
                        Spacer(Modifier.height(design.spacing.tight))
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    colors.elevated,
                                    androidx.compose.foundation.shape.RoundedCornerShape(design.radius.segment),
                                )
                                .padding(design.spacing.row),
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_notification_denied),
                                    style = design.type.subhead,
                                    color = colors.errorInk,
                                )
                                EelmooTextButton(
                                    text = stringResource(R.string.settings_open_app_settings),
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    },
                                )
                            }
                        }
                    }
                }
                EelmooCard {
                    Text(
                        text = stringResource(R.string.settings_class_reminder),
                        style = design.type.bodyMedium,
                        color = if (notificationsOn) colors.ink else colors.muted,
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_class_reminder_value,
                            state.reminderOffsetDraft,
                        ),
                        style = design.type.subhead,
                        color = if (notificationsOn) colors.muted else colors.muted.copy(alpha = 0.65f),
                    )
                    Slider(
                        value = state.reminderOffsetDraft.toFloat(),
                        onValueChange = { onOffsetDraftChange(it.roundToInt()) },
                        valueRange = 5f..60f,
                        steps = 10,
                        enabled = notificationsOn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = offsetDescription
                            },
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentFill,
                            activeTrackColor = colors.accentFill,
                            inactiveTrackColor = colors.toggleOff,
                            activeTickColor = colors.onAccent,
                            inactiveTickColor = colors.muted,
                            disabledThumbColor = colors.muted.copy(alpha = 0.5f),
                            disabledActiveTrackColor = colors.toggleOff,
                            disabledInactiveTrackColor = colors.toggleOff,
                            disabledActiveTickColor = colors.muted.copy(alpha = 0.5f),
                            disabledInactiveTickColor = colors.muted.copy(alpha = 0.5f),
                        ),
                    )
                    EelmooPrimaryButton(
                        text = stringResource(R.string.common_save),
                        onClick = onSaveOffset,
                        enabled = notificationsOn && state.reminderOffsetDraft != state.classReminderOffset,
                    )
                }
            }
        }

        item(key = "portal", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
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
                            style = design.type.subhead,
                            color = if (design.isNeo) colors.ink else colors.success,
                        )
                    }
                    Spacer(Modifier.height(design.spacing.tight))
                    Text(
                        text = stringResource(R.string.settings_siamik_pull_hint),
                        style = design.type.subhead,
                        color = colors.muted,
                    )
                }
            }
        }

        item(key = "about", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.settings_section_about))
                EelmooCard {
                    Text(
                        text = stringResource(R.string.settings_about_hint),
                        style = design.type.callout,
                        color = colors.muted,
                    )
                    EelmooSecondaryButton(
                        text = stringResource(R.string.settings_about_button),
                        onClick = onOpenAbout,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item(key = "developer", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.settings_section_developer))
                EelmooCard {
                    EelmooSwitchRow(
                        title = stringResource(R.string.settings_developer_mode),
                        hint = stringResource(R.string.settings_developer_mode_hint),
                        checked = state.developerMode,
                        onCheckedChange = onDeveloperModeChange,
                    )
                    if (state.developerMode) {
                        val styleLabel = stringResource(
                            if (state.visualStyle == VisualStyle.NEO_BRUTALISM) {
                                R.string.settings_style_neo
                            } else {
                                R.string.settings_style_apple
                            },
                        )
                        val modeLabel = stringResource(
                            when (state.themeMode) {
                                ThemeMode.DARK -> R.string.settings_theme_dark
                                ThemeMode.LIGHT -> R.string.settings_theme_light
                                ThemeMode.SYSTEM -> R.string.settings_theme_system
                            },
                        )
                        val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                        Spacer(Modifier.height(design.spacing.tight))
                        Text(
                            text = stringResource(R.string.settings_developer_version, BuildConfig.VERSION_NAME),
                            style = design.type.subhead,
                            color = colors.muted,
                        )
                        Text(
                            text = stringResource(R.string.settings_developer_sdk, Build.VERSION.SDK_INT),
                            style = design.type.subhead,
                            color = colors.muted,
                        )
                        Text(
                            text = stringResource(R.string.settings_developer_device, deviceLabel),
                            style = design.type.subhead,
                            color = colors.muted,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_developer_style,
                                styleLabel,
                                modeLabel,
                            ),
                            style = design.type.subhead,
                            color = colors.muted,
                        )
                        Spacer(Modifier.height(design.spacing.tight))
                        EelmooPrimaryButton(
                            text = stringResource(R.string.settings_open_debug_log),
                            onClick = onOpenDebugLog,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(design.spacing.tight))
                        EelmooSecondaryButton(
                            text = stringResource(R.string.settings_clear_debug_log),
                            onClick = onClearDebugLog,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        item(key = "wipe", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.settings_section_data))
                EelmooCard {
                    Text(
                        text = stringResource(R.string.settings_wipe_hint),
                        style = design.type.callout,
                        color = colors.muted,
                    )
                    Spacer(Modifier.height(design.spacing.tight))
                    TextButton(
                        onClick = onWipeStart,
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(design.radius.button),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_wipe_title),
                            style = design.type.calloutMedium,
                            color = colors.errorInk,
                        )
                    }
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

    when (state.wipeStep) {
        1, 2 -> WipeConfirmDialog(
            step = state.wipeStep,
            input = state.wipeInput,
            onInputChange = onWipeInputChange,
            onDismiss = onWipeCancel,
            onConfirm = onWipeConfirm,
        )
    }
}

@Composable
private fun WipeConfirmDialog(
    step: Int,
    input: String,
    onInputChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val required = if (step == 1) "yakin" else "yakin banget"
    val firstStep = step == 1
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(design.radius.modal),
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(
                text = stringResource(
                    if (firstStep) R.string.settings_wipe_dialog_title
                    else R.string.settings_wipe_dialog2_title,
                ),
                style = design.type.title,
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(
                        if (firstStep) R.string.settings_wipe_dialog_body
                        else R.string.settings_wipe_dialog2_body,
                    ),
                    style = design.type.body,
                    color = colors.muted,
                )
                Spacer(Modifier.height(design.spacing.row))
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    label = {
                        Text(
                            text = stringResource(
                                if (firstStep) R.string.settings_wipe_hint_1
                                else R.string.settings_wipe_hint_2,
                            ),
                            style = design.type.subhead,
                            color = colors.muted,
                        )
                    },
                    singleLine = true,
                    textStyle = design.type.body,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(design.radius.segment),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentInk,
                        unfocusedBorderColor = colors.separator,
                        focusedLabelColor = colors.accentInk,
                        unfocusedLabelColor = colors.muted,
                        cursorColor = colors.accentInk,
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = input.trim() == required,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(design.radius.segment),
            ) {
                Text(
                    text = stringResource(
                        if (firstStep) R.string.settings_wipe_confirm_1
                        else R.string.settings_wipe_confirm_2,
                    ),
                    style = design.type.calloutMedium,
                    color = if (input.trim() == required) colors.errorInk else colors.muted,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(design.radius.segment),
            ) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    style = design.type.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}
