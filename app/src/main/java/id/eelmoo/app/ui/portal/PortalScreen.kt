package id.eelmoo.app.ui.portal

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.portal.PortalTab
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EelmooLargeTitle
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.ProfileAvatarButton
import id.eelmoo.app.ui.theme.EelmooRadius
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign

@Composable
fun PortalRoute(
    container: AppContainer,
    initialRequest: PortalRequest = PortalRequest.NONE,
    onOpenSettings: () -> Unit,
    onOpenWizard: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onKrsReady: () -> Unit,
    onProfileReady: () -> Unit,
    viewModel: PortalViewModel = viewModel(
        key = "portal-${initialRequest.name}",
        factory = PortalViewModel.factory(container, initialRequest),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.krsReady) {
        if (state.krsReady) {
            onKrsReady()
            viewModel.consumeKrsReady()
        }
    }
    LaunchedEffect(state.profileReady) {
        if (state.profileReady) {
            onProfileReady()
            viewModel.consumeProfileReady()
        }
    }
    PortalScreen(
        state = state,
        onSelectTab = viewModel::selectTab,
        onRefresh = viewModel::refresh,
        onSyncIlmu2 = viewModel::syncIlmu2,
        onOpenIlmu2 = viewModel::openIlmu2,
        onSyncSiamik = viewModel::syncSiamik,
        onConfirmSyncKrs = viewModel::confirmSyncKrs,
        onCheckSyncProfile = viewModel::checkSyncProfile,
        onDismissSyncResult = viewModel::dismissSyncResult,
        onRequestKrs = viewModel::requestKrs,
        onRequestProfile = viewModel::requestProfile,
        onDismissError = viewModel::dismissError,
        onDismissHint = viewModel::dismissZeroIlmu2Hint,
        onRememberClick = viewModel::requestRemember,
        onOpenSettings = onOpenSettings,
        onOpenWizard = onOpenWizard,
        onOpenProfile = onOpenProfile,
        onConsentAccept = viewModel::acceptConsent,
        onConsentDismiss = viewModel::declineConsent,
        onSaveCredentials = viewModel::saveCredentials,
        onDismissCredentialDialog = viewModel::dismissCredentialDialog,
        onPayload = viewModel::onPayload,
        onPageVisited = viewModel::onPageVisited,
        onWebError = viewModel::onWebError,
        autofillScriptFor = viewModel::autofillScriptFor,
    )
}

@Composable
fun PortalScreen(
    state: PortalUiState,
    onSelectTab: (PortalTab) -> Unit,
    onRefresh: () -> Unit,
    onSyncIlmu2: () -> Unit,
    onRequestKrs: () -> Unit = {},
    onRequestProfile: () -> Unit = {},
    onDismissError: () -> Unit,
    onDismissHint: () -> Unit = {},
    onRememberClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWizard: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onConsentAccept: (Boolean) -> Unit,
    onConsentDismiss: () -> Unit,
    onSaveCredentials: (String, String) -> Unit,
    onDismissCredentialDialog: () -> Unit,
    onPayload: (id.eelmoo.app.portal.PortalPayload) -> Unit,
    onPageVisited: (String?) -> Unit,
    onWebError: (String) -> Unit,
    autofillScriptFor: suspend (String?, String) -> String?,
    onOpenIlmu2: () -> Unit = {},
    onSyncSiamik: () -> Unit = {},
    onConfirmSyncKrs: () -> Unit = {},
    onCheckSyncProfile: () -> Unit = {},
    onDismissSyncResult: () -> Unit = {},
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    var menuExpanded by remember { mutableStateOf(false) }
    var neverAgain by remember { mutableStateOf(false) }

    if (state.showConsent) {
        ConsentDialog(
            neverAgain = neverAgain,
            onNeverAgainChange = { neverAgain = it },
            onDismiss = {
                neverAgain = false
                onConsentDismiss()
            },
            onAccept = {
                onConsentAccept(neverAgain)
                neverAgain = false
            },
        )
    }
    if (state.showCredentialDialog) {
        CredentialDialog(
            onSave = onSaveCredentials,
            onDismiss = onDismissCredentialDialog,
        )
    }
    state.syncResult?.let { result ->
        SyncResultDialog(
            result = result,
            onConfirmKrs = onConfirmSyncKrs,
            onCheckProfile = onCheckSyncProfile,
            onDismiss = onDismissSyncResult,
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = EelmooSpacing.screen, vertical = EelmooSpacing.tight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.micro),
        ) {
            EelmooLargeTitle(
                title = stringResource(R.string.portal_title),
                modifier = Modifier.weight(1f),
                trailing = {
                    EelmooIconButton(
                        icon = EelmooIcon.REFRESH,
                        contentDescription = stringResource(R.string.portal_refresh_desc),
                        tint = colors.accent,
                        onClick = onRefresh,
                    )
                    Box {
                        EelmooIconButton(
                            icon = EelmooIcon.SETTINGS,
                            contentDescription = stringResource(R.string.portal_menu_desc),
                            tint = colors.accent,
                            onClick = { menuExpanded = true },
                        )
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            shape = MaterialTheme.shapes.small,
                            containerColor = colors.elevated,
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (state.autofillEnabled) {
                                            stringResource(R.string.portal_forget_credentials)
                                        } else {
                                            stringResource(R.string.portal_remember_credentials)
                                        },
                                        style = EelmooType.callout,
                                        color = colors.ink,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRememberClick()
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.settings_title),
                                        style = EelmooType.callout,
                                        color = colors.ink,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSettings()
                                },
                            )
                        }
                    }
                    ProfileAvatarButton(
                        name = state.profileName,
                        onClick = onOpenProfile,
                    )
                },
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = EelmooSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(EelmooSpacing.buttonVertical),
        ) {
            PortalTabs(selected = state.tab, onSelect = onSelectTab)
            if (state.tab == PortalTab.ILMU2) {
                EelmooPrimaryButton(
                    text = stringResource(R.string.portal_sync_ilmu2),
                    onClick = onSyncIlmu2,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                EelmooPrimaryButton(
                    text = stringResource(
                        if (state.isSyncing) R.string.portal_syncing_siamik else R.string.portal_sync_siamik,
                    ),
                    onClick = onSyncSiamik,
                    enabled = !state.isSyncing,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            state.error?.let { error ->
                EelmooCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.tight),
                    ) {
                        Text(
                            text = error,
                            style = EelmooType.calloutMedium,
                            color = colors.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onDismissError, shape = MaterialTheme.shapes.small) {
                            Text(
                                text = stringResource(R.string.common_close),
                                style = EelmooType.subheadMedium,
                                color = colors.muted,
                            )
                        }
                    }
                }
            }
            if (state.tab == PortalTab.ILMU2 && state.ilmu2State == Ilmu2SyncState.AUTH_REQUIRED) {
                EelmooCard {
                    Text(
                        text = stringResource(R.string.portal_ilmu2_auth_required),
                        style = EelmooType.calloutMedium,
                        color = colors.ink,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onOpenIlmu2, shape = MaterialTheme.shapes.small) {
                            Text(
                                text = stringResource(R.string.portal_open_ilmu2),
                                style = EelmooType.subheadMedium,
                                color = colors.accent,
                            )
                        }
                    }
                }
            }
            if (state.tab == PortalTab.ILMU2 && state.ilmu2State == Ilmu2SyncState.EMPTY) {
                EelmooCard {
                    Text(
                        text = stringResource(R.string.portal_ilmu2_empty),
                        style = EelmooType.calloutMedium,
                        color = colors.ink,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onOpenIlmu2, shape = MaterialTheme.shapes.small) {
                            Text(
                                text = stringResource(R.string.portal_open_ilmu2),
                                style = EelmooType.subheadMedium,
                                color = colors.muted,
                            )
                        }
                        TextButton(onClick = onSyncIlmu2, shape = MaterialTheme.shapes.small) {
                            Text(
                                text = stringResource(R.string.portal_reload_ilmu2),
                                style = EelmooType.subheadMedium,
                                color = colors.accent,
                            )
                        }
                    }
                }
            }
            state.lastSyncLabel?.let { label ->
                Text(text = label, style = EelmooType.subhead, color = colors.muted)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EelmooSpacing.screen, vertical = EelmooSpacing.micro)
                .background(colors.segmentBg, MaterialTheme.shapes.small)
                .padding(horizontal = EelmooSpacing.tight, vertical = EelmooSpacing.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.portal_webview_safe),
                style = EelmooType.micro,
                color = colors.muted,
            )
        }
        Spacer(Modifier.height(EelmooSpacing.tight))
        PortalWebView(
            url = state.startUrl,
            urlToken = state.urlToken,
            reloadSignal = state.reloadSignal,
            tab = state.tab,
            request = state.request,
            requestToken = state.urlToken,
            onPayload = onPayload,
            onPageVisited = onPageVisited,
            onWebError = onWebError,
            autofillScriptFor = autofillScriptFor,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@Composable
private fun PortalTabs(
    selected: PortalTab,
    onSelect: (PortalTab) -> Unit,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.segmentBg, MaterialTheme.shapes.small)
            .padding(EelmooSpacing.micro),
        horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.micro),
    ) {
        PortalTab.entries.forEach { tab ->
            val active = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(EelmooSize.touch)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (active) colors.segmentActive else Color.Transparent)
                    .selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (tab == PortalTab.ILMU2) {
                        stringResource(R.string.portal_tab_ilmu2)
                    } else {
                        stringResource(R.string.portal_tab_siamik)
                    },
                    style = EelmooType.calloutMedium,
                    color = if (active) colors.accent else colors.muted,
                )
            }
        }
    }
}

@Composable
private fun SyncResultDialog(
    result: SiamikSyncResultUi,
    onConfirmKrs: () -> Unit,
    onCheckProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    val profileLabel = stringResource(
        if (result.hasProfile) R.string.portal_sync_result_yes else R.string.portal_sync_result_no,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(text = stringResource(R.string.portal_sync_result_title), style = EelmooType.title)
        },
        text = {
            Text(
                text = stringResource(
                    R.string.portal_sync_result_body,
                    profileLabel,
                    result.krsCount,
                    result.presensiCount,
                    result.transcriptCount,
                ),
                style = EelmooType.body,
                color = colors.muted,
            )
        },
        confirmButton = {
            Row {
                if (result.hasProfile) {
                    TextButton(onClick = onCheckProfile, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = stringResource(R.string.portal_sync_check_profile),
                            style = EelmooType.calloutMedium,
                            color = colors.accent,
                        )
                    }
                }
                if (result.krsCount > 0) {
                    TextButton(onClick = onConfirmKrs, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = stringResource(R.string.portal_sync_confirm_krs),
                            style = EelmooType.calloutMedium,
                            color = colors.accent,
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.common_close),
                    style = EelmooType.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}

@Composable
private fun CredentialDialog(
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    var npm by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(text = stringResource(R.string.portal_remember_title), style = EelmooType.title)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EelmooSpacing.tight)) {
                OutlinedTextField(
                    value = npm,
                    onValueChange = { npm = it.filter(Char::isDigit) },
                    label = {
                        Text(
                            text = stringResource(R.string.portal_npm),
                            style = EelmooType.subhead,
                            color = colors.muted,
                        )
                    },
                    singleLine = true,
                    textStyle = EelmooType.body,
                    shape = MaterialTheme.shapes.small,
                    colors = credentialFieldColors(colors),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = {
                        Text(
                            text = stringResource(R.string.portal_password),
                            style = EelmooType.subhead,
                            color = colors.muted,
                        )
                    },
                    singleLine = true,
                    textStyle = EelmooType.body,
                    shape = MaterialTheme.shapes.small,
                    colors = credentialFieldColors(colors),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(npm, password)
                    password = ""
                },
                enabled = npm.isNotBlank() && password.isNotBlank(),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = stringResource(R.string.portal_save_credentials),
                    style = EelmooType.calloutMedium,
                    color = if (npm.isNotBlank() && password.isNotBlank()) colors.accent else colors.muted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    style = EelmooType.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}

@Composable
private fun credentialFieldColors(colors: id.eelmoo.app.ui.theme.EelmooColors) =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.separator,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.muted,
        cursorColor = colors.accent,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
    )
