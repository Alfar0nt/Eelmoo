package id.eelmoo.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign

@Composable
fun ProfileRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onFetchFromSiamik: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(
        state = state,
        onBack = onBack,
        onFetchFromSiamik = onFetchFromSiamik,
        onNamaChange = viewModel::updateNama,
        onNpmChange = viewModel::updateNpm,
        onProdiChange = viewModel::updateProdi,
        onSemesterChange = viewModel::updateSemester,
        onSave = viewModel::save,
        onAcceptDraft = viewModel::acceptDraft,
        onDismissDraft = viewModel::dismissDraft,
    )
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onFetchFromSiamik: () -> Unit,
    onNamaChange: (String) -> Unit,
    onNpmChange: (String) -> Unit,
    onProdiChange: (String) -> Unit,
    onSemesterChange: (String) -> Unit,
    onSave: () -> Unit,
    onAcceptDraft: () -> Unit,
    onDismissDraft: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = EelmooSpacing.screen, vertical = EelmooSpacing.tight),
        verticalArrangement = Arrangement.spacedBy(EelmooSpacing.row),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EelmooIconButton(
                icon = EelmooIcon.BACK,
                contentDescription = stringResource(R.string.profile_back_desc),
                tint = colors.accent,
                onClick = onBack,
            )
            Text(
                text = stringResource(R.string.profile_title),
                style = EelmooType.largeTitle,
                color = colors.ink,
            )
        }
        if (!state.hasProfile) {
            EelmooCard {
                EmptyState(
                    title = stringResource(R.string.profile_empty_title),
                    message = stringResource(R.string.profile_empty_body),
                )
            }
        }
        EelmooCard {
            OutlinedTextField(
                value = state.nama,
                onValueChange = onNamaChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.profile_nama), style = EelmooType.subhead, color = colors.muted) },
                singleLine = true,
                textStyle = EelmooType.body,
                shape = MaterialTheme.shapes.small,
                colors = profileFieldColors(colors),
            )
            Spacer(Modifier.height(EelmooSpacing.tight))
            OutlinedTextField(
                value = state.npm,
                onValueChange = onNpmChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.profile_npm), style = EelmooType.subhead, color = colors.muted) },
                singleLine = true,
                textStyle = EelmooType.body,
                shape = MaterialTheme.shapes.small,
                colors = profileFieldColors(colors),
            )
            Spacer(Modifier.height(EelmooSpacing.tight))
            OutlinedTextField(
                value = state.prodi,
                onValueChange = onProdiChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.profile_prodi), style = EelmooType.subhead, color = colors.muted) },
                singleLine = true,
                textStyle = EelmooType.body,
                shape = MaterialTheme.shapes.small,
                colors = profileFieldColors(colors),
            )
            Spacer(Modifier.height(EelmooSpacing.tight))
            OutlinedTextField(
                value = state.semesterInput,
                onValueChange = onSemesterChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.profile_semester), style = EelmooType.subhead, color = colors.muted) },
                singleLine = true,
                textStyle = EelmooType.body,
                shape = MaterialTheme.shapes.small,
                colors = profileFieldColors(colors),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            if (!state.hasActiveSemester) {
                Text(
                    text = stringResource(R.string.akademik_semester_missing),
                    style = EelmooType.subhead,
                    color = colors.error,
                    modifier = Modifier.padding(top = EelmooSpacing.micro + EelmooSpacing.hairline),
                )
            }
            state.error?.let { error ->
                Text(
                    text = error,
                    style = EelmooType.subhead,
                    color = colors.error,
                    modifier = Modifier.padding(top = EelmooSpacing.tight),
                )
            }
            if (state.saved) {
                Text(
                    text = stringResource(R.string.profile_saved),
                    style = EelmooType.subhead,
                    color = colors.success,
                    modifier = Modifier.padding(top = EelmooSpacing.tight),
                )
            }
            Spacer(Modifier.height(EelmooSpacing.row))
            EelmooPrimaryButton(
                text = stringResource(if (state.isSaving) R.string.profile_saving else R.string.profile_save),
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(EelmooSpacing.tight))
            EelmooSecondaryButton(
                text = stringResource(R.string.profile_fetch_siamik),
                onClick = onFetchFromSiamik,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(EelmooSpacing.row))
    }

    if (state.showDraftConfirmation && state.draftPreview != null) {
        val draft = state.draftPreview
        AlertDialog(
            onDismissRequest = onDismissDraft,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.muted,
            title = { Text(stringResource(R.string.profile_draft_title), style = EelmooType.title) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(
                        EelmooSpacing.micro + EelmooSpacing.hairline,
                    ),
                ) {
                    Text(stringResource(R.string.profile_draft_body), style = EelmooType.callout)
                    Text("${stringResource(R.string.profile_nama)}: ${draft.nama}", style = EelmooType.callout, color = colors.ink)
                    Text("${stringResource(R.string.profile_npm)}: ${draft.npm}", style = EelmooType.callout, color = colors.ink)
                    Text("${stringResource(R.string.profile_prodi)}: ${draft.prodi}", style = EelmooType.callout, color = colors.ink)
                }
            },
            confirmButton = {
                TextButton(onClick = onAcceptDraft, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = stringResource(R.string.profile_draft_apply),
                        style = EelmooType.calloutMedium,
                        color = colors.accent,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDraft, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = stringResource(R.string.profile_draft_dismiss),
                        style = EelmooType.calloutMedium,
                        color = colors.muted,
                    )
                }
            },
        )
    }
}

@Composable
private fun profileFieldColors(colors: id.eelmoo.app.ui.theme.EelmooColors) =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.separator,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.muted,
        cursorColor = colors.accent,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
    )
