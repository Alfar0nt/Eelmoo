package id.eelmoo.app.ui.krs

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.schedule.ScheduleDayPicker
import id.eelmoo.app.ui.schedule.ScheduleTimeButton
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooScreenPadding

@Composable
fun KrsImportRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenSiamik: () -> Unit,
    viewModel: KrsImportViewModel = viewModel(factory = KrsImportViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    KrsImportScreen(
        state = state,
        onBack = onBack,
        onOpenSiamik = onOpenSiamik,
        onImport = viewModel::importDocument,
        onUpdateRow = viewModel::updateRow,
        onAddRow = viewModel::addRow,
        onRemoveRow = viewModel::removeRow,
        onSave = viewModel::save,
        onConfirmPairing = viewModel::confirmPairing,
        onDismissPairing = viewModel::dismissPairing,
        onClearError = viewModel::clearError,
    )
}

@Composable
fun KrsImportScreen(
    state: KrsImportUiState,
    onBack: () -> Unit,
    onOpenSiamik: () -> Unit,
    onImport: (Uri) -> Unit,
    onUpdateRow: (Int, KrsCourseRow) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: (Int) -> Unit,
    onSave: () -> Unit,
    onConfirmPairing: (Set<Long>) -> Unit,
    onDismissPairing: () -> Unit,
    onClearError: () -> Unit,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onImport(uri)
        }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onImport(uri)
    }
    val pickPdf = { pdfPicker.launch(arrayOf("application/pdf")) }
    val pickImage = { imagePicker.launch("image/*") }

    if (state.pairingSuggestions.isNotEmpty()) {
        KrsPairingDialog(
            suggestions = state.pairingSuggestions,
            onConfirm = onConfirmPairing,
            onSkip = onDismissPairing,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = eelmooScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(EelmooSpacing.contentGap),
    ) {
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.micro),
            ) {
                EelmooIconButton(
                    icon = EelmooIcon.BACK,
                    contentDescription = stringResource(R.string.krs_back_desc),
                    tint = colors.accent,
                    onClick = onBack,
                )
                Text(text = stringResource(R.string.krs_title), style = EelmooType.title, color = colors.ink)
            }
        }
        item(key = "siamik_primary", contentType = "action") {
            EelmooPrimaryButton(
                text = stringResource(R.string.portal_pull_krs),
                onClick = onOpenSiamik,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.isLoading) {
            item(key = "loading", contentType = "loading") {
                EelmooCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.row),
                    ) {
                        CircularProgressIndicator(color = colors.accent)
                        Text(
                            text = stringResource(R.string.krs_loading),
                            style = EelmooType.calloutMedium,
                            color = colors.ink,
                        )
                    }
                }
            }
        }
        state.error?.let { error ->
            item(key = "error", contentType = "error") {
                EelmooCard {
                    Text(text = error, style = EelmooType.calloutMedium, color = colors.error)
                    TextButton(onClick = onClearError, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = stringResource(R.string.common_cancel),
                            style = EelmooType.subheadMedium,
                            color = colors.muted,
                        )
                    }
                }
            }
        }
        if (state.rows.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                EelmooCard {
                    EmptyState(
                        title = stringResource(R.string.krs_empty_title),
                        message = stringResource(R.string.krs_empty_message),
                    )
                }
            }
        } else {
            item(key = "meta", contentType = "meta") {
                KrsHeaderCard(state = state)
            }
        }
        if (state.rows.isNotEmpty()) {
            itemsIndexed(
                items = state.rows,
                key = { index, _ -> "krs-row-$index" },
            ) { index, row ->
                KrsRowCard(
                    index = index,
                    row = row,
                    error = state.rowErrors[index],
                    onChange = { onUpdateRow(index, it) },
                    onRemove = { onRemoveRow(index) },
                )
            }
            item(key = "add_row", contentType = "action") {
                EelmooSecondaryButton(
                    text = stringResource(R.string.krs_add_row),
                    onClick = onAddRow,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (state.saved && state.resultMessage != null) {
                item(key = "result", contentType = "result") {
                    EelmooCard {
                        Text(
                            text = stringResource(R.string.krs_saved),
                            style = EelmooType.headline,
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(EelmooSpacing.micro))
                        Text(
                            text = state.resultMessage,
                            style = EelmooType.body,
                            color = colors.success,
                        )
                    }
                }
            }
            item(key = "save", contentType = "action") {
                EelmooPrimaryButton(
                    text = if (state.isSaving) {
                        stringResource(R.string.krs_saving)
                    } else {
                        stringResource(R.string.krs_save)
                    },
                    onClick = onSave,
                    enabled = !state.isSaving && !state.saved,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "pickers", contentType = "action") {
            Column(verticalArrangement = Arrangement.spacedBy(EelmooSpacing.tight)) {
                Text(
                    text = stringResource(R.string.krs_replace_file),
                    style = EelmooType.subheadMedium,
                    color = colors.muted,
                )
                EelmooSecondaryButton(
                    text = stringResource(R.string.krs_pick_pdf),
                    onClick = pickPdf,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                )
                EelmooSecondaryButton(
                    text = stringResource(R.string.krs_pick_image),
                    onClick = pickImage,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.rows.isEmpty()) {
                    EelmooSecondaryButton(
                        text = stringResource(R.string.krs_add_manual),
                        onClick = onAddRow,
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun KrsHeaderCard(state: KrsImportUiState) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    val header = state.header
    if (header.nama == null && header.npm == null && header.semester == null) return
    EelmooCard {
        Column(verticalArrangement = Arrangement.spacedBy(EelmooSpacing.micro)) {
            if (!header.nama.isNullOrBlank()) {
                Text(
                    text = "${stringResource(R.string.krs_header_nama)}: ${header.nama}",
                    style = EelmooType.bodyMedium,
                    color = colors.ink,
                )
            }
            if (!header.npm.isNullOrBlank()) {
                Text(
                    text = "${stringResource(R.string.krs_header_npm)}: ${header.npm}",
                    style = EelmooType.callout,
                    color = colors.muted,
                )
            }
            if (header.semester != null) {
                Text(
                    text = "${stringResource(R.string.krs_header_semester)}: ${header.semester}",
                    style = EelmooType.callout,
                    color = colors.muted,
                )
            }
        }
    }
}

@Composable
private fun KrsRowCard(
    index: Int,
    row: KrsCourseRow,
    error: String?,
    onChange: (KrsCourseRow) -> Unit,
    onRemove: () -> Unit,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    EelmooCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.krs_row_title, index + 1),
                style = EelmooType.headline,
                color = colors.ink,
            )
            TextButton(onClick = onRemove, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.krs_remove_row),
                    style = EelmooType.subheadMedium,
                    color = colors.error,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(EelmooSpacing.tight)) {
            KrsField(
                label = stringResource(R.string.schedule_field_kode),
                value = row.kode.orEmpty(),
                onChange = { onChange(row.copy(kode = it.ifBlank { null })) },
            )
            KrsField(
                label = stringResource(R.string.schedule_field_nama),
                value = row.nama,
                onChange = { onChange(row.copy(nama = it)) },
            )
            KrsField(
                label = stringResource(R.string.schedule_field_sks),
                value = row.sks?.toString().orEmpty(),
                keyboardType = KeyboardType.Number,
                onChange = { value ->
                    onChange(row.copy(sks = value.filter(Char::isDigit).takeIf { it.isNotEmpty() }?.toIntOrNull()))
                },
            )
            KrsField(
                label = stringResource(R.string.schedule_field_kelas),
                value = row.kelas.orEmpty(),
                onChange = { onChange(row.copy(kelas = it.ifBlank { null })) },
            )
            KrsField(
                label = stringResource(R.string.schedule_field_ruang),
                value = row.ruang.orEmpty(),
                onChange = { onChange(row.copy(ruang = it.ifBlank { null })) },
            )
            KrsField(
                label = stringResource(R.string.schedule_field_dosen),
                value = row.dosen.orEmpty(),
                onChange = { onChange(row.copy(dosen = it.ifBlank { null })) },
            )
        }
        Spacer(Modifier.height(EelmooSpacing.buttonVertical))
        ScheduleDayPicker(
            label = stringResource(R.string.schedule_day),
            day = row.dayOfWeek,
            onSelect = { onChange(row.copy(dayOfWeek = it)) },
        )
        Spacer(Modifier.height(EelmooSpacing.tight))
        Row(horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.buttonVertical)) {
            ScheduleTimeButton(
                label = stringResource(R.string.schedule_start),
                minutes = row.startMinutes,
                modifier = Modifier.weight(1f),
                onPick = { onChange(row.copy(startMinutes = it)) },
            )
            ScheduleTimeButton(
                label = stringResource(R.string.schedule_end),
                minutes = row.endMinutes,
                modifier = Modifier.weight(1f),
                onPick = { onChange(row.copy(endMinutes = it)) },
            )
        }
        if (row.dayOfWeek != null || row.startMinutes != null || row.endMinutes != null) {
            TextButton(shape = MaterialTheme.shapes.small, onClick = {
                onChange(row.copy(dayOfWeek = null, startMinutes = null, endMinutes = null))
            }) {
                Text(
                    text = stringResource(R.string.krs_clear_schedule),
                    style = EelmooType.subheadMedium,
                    color = colors.muted,
                )
            }
        }
        if (error != null) {
            Text(
                text = error,
                style = EelmooType.subheadMedium,
                color = colors.error,
                modifier = Modifier.padding(top = EelmooSpacing.micro),
            )
        }
    }
}

@Composable
private fun KrsField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, style = EelmooType.subhead, color = colors.muted) },
        singleLine = true,
        textStyle = EelmooType.body,
        shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.separator,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.muted,
            cursorColor = colors.accent,
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
