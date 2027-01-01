package id.eelmoo.app.ui.portal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.activity.compose.BackHandler
import android.webkit.WebView
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import id.eelmoo.app.ui.theme.eelmooHardShadow
import id.eelmoo.app.ui.theme.eelmooSurface

@Composable
fun PortalRoute(
    viewModel: PortalViewModel,
    onOpenSettings: () -> Unit,
    onOpenWizard: () -> Unit,
    onOpenProfile: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PortalScreen(
        state = state,
        onSelectTab = viewModel::selectTab,
        onRefresh = viewModel::refresh,
        onSyncIlmu2 = viewModel::syncIlmu2,
        onOpenIlmu2 = viewModel::openIlmu2,
        onSyncSiamik = viewModel::syncSiamik,
        onSyncBoth = viewModel::syncBoth,
        onOpenSiamik = viewModel::openSiamik,
        onBackToPortal = viewModel::backToPortal,
        onDismissLoginPrompt = viewModel::dismissLoginPrompt,
        onConfirmLogin = viewModel::confirmLoginPrompt,
        onSyncOpenKrs = viewModel::confirmSyncKrs,
        onSyncOpenProfile = viewModel::checkSyncProfile,
        onApplySync = viewModel::applySiamikSync,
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
    onSyncOpenKrs: () -> Unit = {},
    onSyncOpenProfile: () -> Unit = {},
    onApplySync: () -> Unit = {},
    onDismissSyncResult: () -> Unit = {},
    onSyncBoth: () -> Unit = {},
    onOpenSiamik: () -> Unit = {},
    onBackToPortal: () -> Unit = {},
    onDismissLoginPrompt: () -> Unit = {},
    onConfirmLogin: () -> Unit = {},
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    var menuExpanded by remember { mutableStateOf(false) }
    var neverAgain by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = state.showWebView) {
        val webView = webViewRef
        val canGoBack = webView != null &&
            webView.copyBackForwardList().currentIndex > 0
        if (canGoBack) {
            webView!!.evaluateJavascript("history.back()", null)
        } else {
            onBackToPortal()
        }
    }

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
            onApplyBoth = onApplySync,
            onDismiss = onDismissSyncResult,
        )
    }
    if (state.showLoginPrompt) {
        AlertDialog(
            onDismissRequest = onBackToPortal,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.muted,
            title = { Text("Perlu login", style = design.type.title) },
            text = {
                Text(
                    if (state.loginPromptTab == PortalTab.ILMU2) {
                        "Sesi Ilmu 2 belum aktif. Silakan login di halaman Ilmu 2 terlebih dahulu."
                    } else {
                        "Sesi SIAMIK belum aktif. Silakan login di halaman SIAMIK terlebih dahulu."
                    },
                    style = design.type.body,
                    color = colors.muted,
                )
            },
            confirmButton = {
                TextButton(
                    shape = MaterialTheme.shapes.small,
                    onClick = onConfirmLogin,
                ) {
                    Text(
                        text = "Login di WebView",
                        style = design.type.calloutMedium,
                        color = if (design.isNeo) colors.ink else colors.accentInk,
                    )
                }
            },
            dismissButton = {
                TextButton(shape = MaterialTheme.shapes.small, onClick = onBackToPortal) {
                    Text(
                        text = "Batal",
                        style = design.type.calloutMedium,
                        color = colors.muted,
                    )
                }
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (state.showWebView) {
            PortalWebHeader(
                tab = state.tab,
                syncing = if (state.tab == PortalTab.ILMU2) state.syncingIlmu2 else state.syncingSiamik,
                onBack = onBackToPortal,
                onReload = onRefresh,
                onSync = if (state.tab == PortalTab.ILMU2) onSyncIlmu2 else onSyncSiamik,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = design.spacing.screen, vertical = design.spacing.tight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
            ) {
                EelmooLargeTitle(
                    title = stringResource(R.string.portal_title),
                    modifier = Modifier.weight(1f),
                    trailing = {
                        Box {
                            EelmooIconButton(
                                icon = EelmooIcon.SETTINGS,
                                contentDescription = stringResource(R.string.portal_menu_desc),
                                tint = colors.accentInk,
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
                                            style = design.type.callout,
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
                                            style = design.type.callout,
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
        }
        if (!state.showWebView) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = design.spacing.screen),
                verticalArrangement = Arrangement.spacedBy(design.spacing.buttonVertical),
            ) {
                EelmooPrimaryButton(
                    text = if (state.isSyncing) "Menyinkronkan…" else "Sinkronkan keduanya",
                    onClick = onSyncBoth,
                    enabled = !state.isSyncing,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.error?.let { error ->
                    PortalErrorCard(message = error, onDismiss = onDismissError)
                }
                PortalCard(
                    title = "Portal SIAMIK",
                    urlLabel = "SIAMIK.UPNJATIM.AC.ID",
                    description = "Profil, KRS, presensi, dan transkrip.",
                    accentCard = false,
                    primaryLabel = "Buka SIAMIK →",
                    primaryBackground = colors.accentFill,
                    primaryContent = colors.onAccent,
                    syncLabel = "Sinkronkan",
                    syncing = state.syncingSiamik,
                    anySyncing = state.isSyncing,
                    onOpen = onOpenSiamik,
                    onSync = onSyncSiamik,
                )
                PortalCard(
                    title = "Ilmu2 Moodle",
                    urlLabel = "ILMU2.UPNJATIM.AC.ID",
                    description = "Course dan tenggat tugas dari Moodle.",
                    accentCard = false,
                    primaryLabel = "Buka ILMU2 →",
                    primaryBackground = if (design.isNeo) colors.error else colors.accentFill,
                    primaryContent = if (design.isNeo) colors.onStatus else colors.onAccent,
                    syncLabel = "Sinkronkan",
                    syncing = state.syncingIlmu2,
                    anySyncing = state.isSyncing,
                    onOpen = onOpenIlmu2,
                    onSync = onSyncIlmu2,
                )
                state.lastSyncLabel?.let { label ->
                    Text(text = label, style = design.type.subhead, color = colors.muted)
                }
                Spacer(Modifier.height(design.spacing.tight))
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = design.spacing.screen),
                verticalArrangement = Arrangement.spacedBy(design.spacing.buttonVertical),
            ) {
                state.error?.let { error ->
                    PortalErrorCard(message = error, onDismiss = onDismissError)
                }
            }
            Spacer(Modifier.height(design.spacing.tight))
            PortalWebView(
                url = state.startUrl,
                urlToken = state.urlToken,
                reloadSignal = state.reloadSignal,
                tab = state.tab,
                request = state.request,
                onPayload = onPayload,
                onPageVisited = onPageVisited,
                onWebError = onWebError,
                autofillScriptFor = autofillScriptFor,
                autofillEnabled = state.autofillEnabled,
                onWebViewReady = { webViewRef = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
    }
}

@Composable
private fun PortalErrorCard(
    message: String,
    onDismiss: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    EelmooCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
        ) {
            Text(
                text = message,
                style = design.type.calloutMedium,
                color = colors.error,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.common_close),
                    style = design.type.subheadMedium,
                    color = colors.muted,
                )
            }
        }
    }
}

@Composable
private fun PortalCard(
    title: String,
    urlLabel: String,
    description: String,
    accentCard: Boolean,
    primaryLabel: String,
    primaryBackground: Color,
    primaryContent: Color,
    syncLabel: String,
    syncing: Boolean,
    anySyncing: Boolean,
    onOpen: () -> Unit,
    onSync: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val cardBg = if (accentCard) colors.accentFill else colors.surface
    val ink = if (accentCard) colors.onAccent else colors.ink
    val subInk = if (accentCard) colors.onAccent.copy(alpha = 0.82f) else colors.muted
    val badgeShape = RoundedCornerShape(if (design.isNeo) 0.dp else 8.dp)
    EelmooCard(background = cardBg) {
        Column(verticalArrangement = Arrangement.spacedBy(design.spacing.row)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .clip(badgeShape)
                        .background(if (design.isNeo) colors.surface else colors.elevated, badgeShape)
                        .then(
                            if (design.isNeo) {
                                Modifier.border(design.border.width, design.border.color, badgeShape)
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = urlLabel,
                        style = design.type.micro,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.micro)) {
                Text(text = title, style = design.type.headline, color = ink)
                Text(text = description, style = design.type.callout, color = subInk)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
            ) {
                PortalSmallButton(
                    text = primaryLabel,
                    background = primaryBackground,
                    contentColor = primaryContent,
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                )
                PortalSmallButton(
                    text = syncLabel,
                    background = colors.segmentBg,
                    contentColor = if (design.isNeo) colors.ink else colors.ink,
                    onClick = onSync,
                    enabled = !anySyncing,
                    loading = syncing,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PortalSmallButton(
    text: String,
    background: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.segment)
    Box(
        modifier = modifier
            .eelmooHardShadow(
                design = design,
                shadow = if (design.isNeo) {
                    design.shadow.copy(x = 2.dp, y = 2.dp)
                } else {
                    design.shadow
                },
                shape = shape,
            )
            .clip(shape)
            .background(if (enabled) background else colors.toggleOff, shape)
            .then(
                if (design.border.width > 0.dp) {
                    Modifier.border(
                        design.border.width,
                        if (enabled) design.border.color else colors.separator,
                        shape,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 44.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val labelColor = if (enabled) contentColor else colors.muted
        if (loading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = labelColor,
                    strokeWidth = 2.dp,
                )
                Text(text = text, style = design.type.micro, color = labelColor, maxLines = 1)
            }
        } else {
            Text(
                text = if (design.isNeo) text.uppercase(java.util.Locale.ROOT) else text,
                style = design.type.micro,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SyncResultDialog(
    result: SiamikSyncResultUi,
    onApplyBoth: () -> Unit,
    onDismiss: () -> Unit,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    val profileLabel = stringResource(
        if (result.hasProfile) R.string.portal_sync_result_yes else R.string.portal_sync_result_no,
    )
    val semesterNote = if (result.detectedSemester != null) {
        "\n\n" + stringResource(
            R.string.portal_sync_result_semester,
            result.detectedSemester,
        )
    } else {
        ""
    }
    val canApply = result.canApplyProfile ||
        result.krsCount > 0 ||
        (result.detectedSemester != null && result.detectedSemester != result.currentSemester)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(text = stringResource(R.string.portal_sync_result_title), style = design.type.title)
        },
        text = {
            Text(
                text = stringResource(
                    R.string.portal_sync_result_body,
                    profileLabel,
                    result.krsCount,
                    result.presensiCount,
                    result.transcriptCount,
                ) + semesterNote,
                style = design.type.body,
                color = colors.muted,
            )
        },
        confirmButton = {
            if (canApply) {
                TextButton(onClick = onApplyBoth, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = stringResource(R.string.portal_sync_apply_both),
                        style = design.type.calloutMedium,
                        color = if (design.isNeo) colors.ink else colors.accentInk,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.common_close),
                    style = design.type.calloutMedium,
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
            Text(text = stringResource(R.string.portal_remember_title), style = design.type.title)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                OutlinedTextField(
                    value = npm,
                    onValueChange = { npm = it.filter(Char::isDigit) },
                    label = {
                        Text(
                            text = stringResource(R.string.portal_npm),
                            style = design.type.subhead,
                            color = colors.muted,
                        )
                    },
                    singleLine = true,
                    textStyle = design.type.body,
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
                            style = design.type.subhead,
                            color = colors.muted,
                        )
                    },
                    singleLine = true,
                    textStyle = design.type.body,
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
                    style = design.type.calloutMedium,
                    color = if (npm.isNotBlank() && password.isNotBlank()) colors.accent else colors.muted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    style = design.type.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}

@Composable
internal fun PortalWebHeader(
    tab: PortalTab,
    syncing: Boolean,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onSync: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = design.spacing.screen, vertical = design.spacing.tight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
    ) {
        EelmooIconButton(
            icon = EelmooIcon.BACK,
            contentDescription = stringResource(R.string.portal_back_desc),
            tint = colors.accentInk,
            onClick = onBack,
        )
        Text(
            text = if (tab == PortalTab.ILMU2) {
                stringResource(R.string.portal_tab_ilmu2)
            } else {
                stringResource(R.string.portal_tab_siamik)
            },
            style = design.type.title,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        PortalWebActionChip(
            icon = EelmooIcon.REFRESH,
            label = stringResource(R.string.portal_reload_label),
            contentDescription = stringResource(R.string.portal_refresh_desc),
            enabled = true,
            onClick = onReload,
        )
        PortalWebActionChip(
            icon = EelmooIcon.SYNC,
            label = if (syncing) {
                stringResource(R.string.portal_syncing_label)
            } else {
                stringResource(R.string.portal_sync_label)
            },
            contentDescription = stringResource(R.string.portal_sync_desc),
            enabled = !syncing,
            onClick = onSync,
        )
    }
}

@Composable
private fun PortalWebActionChip(
    icon: EelmooIcon,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.button)
    val contentColor = if (enabled) colors.ink else colors.muted
    Row(
        modifier = Modifier
            .clip(shape)
            .eelmooSurface(design, colors.surface, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .defaultMinSize(minHeight = EelmooSize.touch)
            .padding(horizontal = design.spacing.tight, vertical = design.spacing.hairline),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(design.spacing.hairline),
    ) {
        EelmooIcon(icon = icon, tint = contentColor)
        Text(text = label, style = design.type.calloutMedium, color = contentColor, maxLines = 1)
    }
}

@Composable
private fun credentialFieldColors(colors: id.eelmoo.app.ui.theme.EelmooColors) =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accentInk,
        unfocusedBorderColor = colors.separator,
        focusedLabelColor = colors.accentInk,
        unfocusedLabelColor = colors.muted,
        cursorColor = colors.accentInk,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
    )
