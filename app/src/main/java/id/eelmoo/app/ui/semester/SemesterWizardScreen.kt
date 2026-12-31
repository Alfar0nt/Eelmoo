package id.eelmoo.app.ui.semester

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.Term
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooScreenPadding

@Composable
fun SemesterWizardRoute(
    container: AppContainer,
    initialTarget: RolloverTarget?,
    onBack: () -> Unit,
    onOpenImportKrs: () -> Unit,
    onSyncIlmu2: () -> Unit,
    viewModel: SemesterViewModel = viewModel(
        key = "semester-wizard-${initialTarget?.academicYear}-${initialTarget?.term}-${initialTarget?.number}",
        factory = SemesterViewModel.factory(container, initialTarget),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SemesterWizardScreen(
        state = state,
        onBack = onBack,
        onAcademicYearChange = viewModel::setAcademicYear,
        onTermChange = viewModel::setTerm,
        onNumberChange = viewModel::setNumber,
        onConfirm = viewModel::confirmRollover,
        onOpenImportKrs = onOpenImportKrs,
        onSyncIlmu2 = onSyncIlmu2,
    )
}

@Composable
fun SemesterWizardScreen(
    state: SemesterWizardUiState,
    onBack: () -> Unit,
    onAcademicYearChange: (String) -> Unit,
    onTermChange: (Term) -> Unit,
    onNumberChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onOpenImportKrs: () -> Unit,
    onSyncIlmu2: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = eelmooScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(EelmooSpacing.contentGap),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EelmooIconButton(
                    icon = EelmooIcon.BACK,
                    contentDescription = stringResource(R.string.wizard_back_desc),
                    tint = colors.accent,
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.wizard_title),
                    style = EelmooType.largeTitle,
                    color = colors.ink,
                )
            }
        }
        if (state.completed == null) {
            item(key = "form") {
                EelmooCard {
                    OutlinedTextField(
                        value = state.academicYear,
                        onValueChange = onAcademicYearChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.wizard_year), style = EelmooType.subhead, color = colors.muted) },
                        singleLine = true,
                        textStyle = EelmooType.body,
                        shape = MaterialTheme.shapes.small,
                        colors = wizardFieldColors(colors),
                    )
                    Spacer(Modifier.height(EelmooSpacing.tight))
                    Text(
                        text = stringResource(R.string.wizard_term),
                        style = EelmooType.subhead,
                        color = colors.muted,
                    )
                    Spacer(Modifier.height(EelmooSpacing.micro + EelmooSpacing.hairline))
                    Row(horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.tight)) {
                        Term.entries.forEach { term ->
                            val selected = state.term == term
                            val label = stringResource(
                                if (term == Term.GANJIL) R.string.wizard_term_ganjil else R.string.wizard_term_genap,
                            )
                            if (selected) {
                                EelmooPrimaryButton(
                                    text = label,
                                    onClick = { onTermChange(term) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                EelmooSecondaryButton(
                                    text = label,
                                    onClick = { onTermChange(term) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(EelmooSpacing.tight))
                    OutlinedTextField(
                        value = state.number,
                        onValueChange = onNumberChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.wizard_number), style = EelmooType.subhead, color = colors.muted) },
                        singleLine = true,
                        textStyle = EelmooType.body,
                        shape = MaterialTheme.shapes.small,
                        colors = wizardFieldColors(colors),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            }
            item(key = "confirm") {
                EelmooCard {
                    Text(
                        text = stringResource(R.string.wizard_confirm_label),
                        style = EelmooType.headline,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(R.string.wizard_confirm_body),
                        style = EelmooType.callout,
                        color = colors.muted,
                        modifier = Modifier.padding(top = EelmooSpacing.micro),
                    )
                    state.error?.let { error ->
                        Text(
                            text = error,
                            style = EelmooType.subhead,
                            color = colors.error,
                            modifier = Modifier.padding(top = EelmooSpacing.tight),
                        )
                    }
                    Spacer(Modifier.height(EelmooSpacing.row))
                    EelmooPrimaryButton(
                        text = stringResource(
                            if (state.isSaving) R.string.wizard_saving else R.string.wizard_confirm_action,
                        ),
                        onClick = onConfirm,
                        enabled = !state.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            item(key = "success") {
                EelmooCard {
                    Text(
                        text = stringResource(R.string.wizard_success_title),
                        style = EelmooType.headline,
                        color = colors.ink,
                    )
                    val semester = state.completed.semester
                    Text(
                        text = stringResource(
                            R.string.wizard_active_label,
                            semester.number.toString(),
                            semester.academicYear,
                            semester.term.label,
                        ),
                        style = EelmooType.callout,
                        color = colors.muted,
                        modifier = Modifier.padding(top = EelmooSpacing.micro),
                    )
                    Spacer(Modifier.height(EelmooSpacing.contentGap))
                    Text(
                        text = stringResource(R.string.wizard_checklist),
                        style = EelmooType.subhead,
                        color = colors.muted,
                    )
                    Spacer(Modifier.height(EelmooSpacing.tight))
                    EelmooPrimaryButton(
                        text = stringResource(R.string.wizard_import_krs),
                        onClick = onOpenImportKrs,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(EelmooSpacing.tight))
                    EelmooSecondaryButton(
                        text = stringResource(R.string.wizard_sync_ilmu2),
                        onClick = onSyncIlmu2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun wizardFieldColors(colors: id.eelmoo.app.ui.theme.EelmooColors) =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.separator,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.muted,
        cursorColor = colors.accent,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
    )
