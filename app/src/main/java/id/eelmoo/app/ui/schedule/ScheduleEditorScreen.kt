package id.eelmoo.app.ui.schedule

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooScreenPadding

@Composable
fun ScheduleEditorRoute(
    container: AppContainer,
    courseId: Long?,
    onBack: () -> Unit,
    viewModel: ScheduleEditorViewModel = viewModel(
        key = "schedule-editor-${courseId ?: "new"}",
        factory = ScheduleEditorViewModel.factory(container, courseId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScheduleEditorScreen(
        state = state,
        onBack = onBack,
        onUpdateField = viewModel::updateField,
        onAddSlot = viewModel::addSlot,
        onUpdateSlot = viewModel::updateSlot,
        onRemoveSlot = viewModel::removeSlot,
        onSave = viewModel::save,
        onSaveAnyway = viewModel::saveAnyway,
        onDismissConflict = viewModel::dismissConflict,
        onDelete = viewModel::delete,
    )
}

@Composable
fun ScheduleEditorScreen(
    state: ScheduleEditorUiState,
    onBack: () -> Unit,
    onUpdateField: (ScheduleCourseField, String) -> Unit,
    onAddSlot: () -> Unit,
    onUpdateSlot: (Int, ScheduleSlotEditUi) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onSaveAnyway: () -> Unit = {},
    onDismissConflict: () -> Unit = {},
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    var confirmDelete by remember { mutableStateOf(false) }
    var showErrorToast by remember { mutableStateOf(false) }
    LaunchedEffect(state.saved, state.deleted) {
        if (state.saved || state.deleted) onBack()
    }
    LaunchedEffect(state.error, state.errorNonce) {
        if (state.error != null && state.errorNonce > 0) {
            showErrorToast = true
            delay(3000)
            showErrorToast = false
        }
    }
    state.conflict?.let { conflict ->
        AlertDialog(
            onDismissRequest = onDismissConflict,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.muted,
            title = { Text("Jadwal bentrok", style = design.type.title) },
            text = {
                Text(
                    "Sudah ada ${conflict.courseName} pada ${conflict.dayLabel} ${conflict.timeLabel}. Tetap tambahkan jadwal ini?",
                    style = design.type.body,
                    color = colors.muted,
                )
            },
            confirmButton = {
                TextButton(shape = MaterialTheme.shapes.small, onClick = onSaveAnyway) {
                    Text(
                        text = "Tetap tambah",
                        style = design.type.calloutMedium,
                        color = colors.error,
                    )
                }
            },
            dismissButton = {
                TextButton(shape = MaterialTheme.shapes.small, onClick = onDismissConflict) {
                    Text(
                        text = "Ubah jadwal",
                        style = design.type.calloutMedium,
                        color = colors.accentInk,
                    )
                }
            },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.muted,
            title = { Text(stringResource(R.string.schedule_delete_title), style = design.type.title) },
            text = { Text(stringResource(R.string.schedule_delete_body), style = design.type.body) },
            confirmButton = {
                TextButton(shape = MaterialTheme.shapes.small, onClick = {
                    confirmDelete = false
                    onDelete()
                }) {
                    Text(
                        text = stringResource(R.string.schedule_delete_confirm),
                        style = design.type.calloutMedium,
                        color = colors.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = stringResource(R.string.common_cancel),
                        style = design.type.calloutMedium,
                        color = colors.muted,
                    )
                }
            },
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = eelmooScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
            ) {
                EelmooIconButton(
                    icon = EelmooIcon.BACK,
                    contentDescription = stringResource(R.string.schedule_back_desc),
                    tint = colors.accentInk,
                    onClick = onBack,
                )
                Text(
                    text = if (state.isNew) {
                        stringResource(R.string.schedule_add_course)
                    } else {
                        stringResource(R.string.schedule_edit_course)
                    },
                    style = design.type.title,
                    color = colors.ink,
                )
            }
        }
        if (state.isLoading) {
            item(key = "loading", contentType = "loading") {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .padding(design.spacing.section + design.spacing.tight),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.accentInk)
                }
            }
        } else {
            state.error?.let { message ->
                if (state.errorNonce == 0) {
                    item(key = "error", contentType = "error") {
                        EelmooCard {
                            Text(text = message, style = design.type.calloutMedium, color = colors.error)
                        }
                    }
                }
            }
            item(key = "course_fields", contentType = "course_fields") {
                EelmooCard {
                    Column(verticalArrangement = Arrangement.spacedBy(design.spacing.buttonVertical)) {
                        FormField(
                            label = stringResource(R.string.schedule_field_kode),
                            value = state.kode,
                            onValueChange = { onUpdateField(ScheduleCourseField.KODE, it) },
                        )
                        FormField(
                            label = stringResource(R.string.schedule_field_nama),
                            value = state.nama,
                            onValueChange = { onUpdateField(ScheduleCourseField.NAMA, it) },
                        )
                        FormField(
                            label = stringResource(R.string.schedule_field_sks),
                            value = state.sks,
                            keyboardType = KeyboardType.Number,
                            onValueChange = { onUpdateField(ScheduleCourseField.SKS, it) },
                        )
                        FormField(
                            label = stringResource(R.string.schedule_field_kelas),
                            value = state.kelas,
                            onValueChange = { onUpdateField(ScheduleCourseField.KELAS, it) },
                        )
                        FormField(
                            label = stringResource(R.string.schedule_field_ruang),
                            value = state.ruang,
                            onValueChange = { onUpdateField(ScheduleCourseField.RUANG, it) },
                        )
                        FormField(
                            label = stringResource(R.string.schedule_field_dosen),
                            value = state.dosen,
                            onValueChange = { onUpdateField(ScheduleCourseField.DOSEN, it) },
                        )
                    }
                }
            }
            item(key = "slots_header", contentType = "section") {
                SectionHeader(title = stringResource(R.string.schedule_slots))
            }
            if (state.slots.isEmpty()) {
                item(key = "slots_empty", contentType = "slots_empty") {
                    EelmooCard {
                        Text(
                            text = stringResource(R.string.schedule_not_set),
                            style = design.type.callout,
                            color = colors.muted,
                        )
                    }
                }
            }
            itemsIndexed(
                items = state.slots,
                key = { slotIndex, slot -> "slot-${slot.slotId ?: slotIndex}" },
            ) { slotIndex, slot ->
                SlotEditorCard(
                    slot = slot,
                    onUpdate = { onUpdateSlot(slotIndex, it) },
                    onRemove = { onRemoveSlot(slotIndex) },
                )
            }
            item(key = "add_slot", contentType = "action") {
                EelmooSecondaryButton(
                    text = stringResource(R.string.schedule_add_slot),
                    onClick = onAddSlot,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "save", contentType = "action") {
                EelmooPrimaryButton(
                    text = stringResource(R.string.schedule_save),
                    onClick = onSave,
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!state.isNew) {
                item(key = "delete", contentType = "action") {
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isSaving,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = stringResource(R.string.schedule_delete),
                            style = design.type.calloutMedium,
                            color = colors.error,
                        )
                    }
                }
            }
        }
    }
    AnimatedVisibility(
        visible = showErrorToast && state.error != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).padding(
            horizontal = design.spacing.screen,
            vertical = design.spacing.section,
        ),
    ) {
        EelmooCard {
            Text(
                text = state.error.orEmpty(),
                style = design.type.calloutMedium,
                color = colors.error,
            )
        }
    }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = design.type.subhead, color = colors.muted) },
        singleLine = true,
        textStyle = design.type.body,
        shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = fieldColors(colors),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun fieldColors(colors: id.eelmoo.app.ui.theme.EelmooColors) =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accentInk,
        unfocusedBorderColor = colors.separator,
        focusedLabelColor = colors.accentInk,
        unfocusedLabelColor = colors.muted,
        cursorColor = colors.accentInk,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
    )

@Composable
private fun SlotEditorCard(
    slot: ScheduleSlotEditUi,
    onUpdate: (ScheduleSlotEditUi) -> Unit,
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
                text = stringResource(R.string.schedule_slots),
                style = design.type.headline,
                color = colors.ink,
            )
            TextButton(onClick = onRemove, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.schedule_remove_slot),
                    style = design.type.subheadMedium,
                    color = colors.error,
                )
            }
        }
        Spacer(Modifier.height(design.spacing.micro))
        ScheduleDayPicker(
            label = stringResource(R.string.schedule_day),
            day = slot.dayOfWeek,
            onSelect = { onUpdate(slot.copy(dayOfWeek = it)) },
        )
        Spacer(Modifier.height(design.spacing.tight))
        Row(horizontalArrangement = Arrangement.spacedBy(design.spacing.buttonVertical)) {
            ScheduleTimeButton(
                label = stringResource(R.string.schedule_start),
                minutes = slot.startMinutes,
                modifier = Modifier.weight(1f),
                onPick = { onUpdate(slot.copy(startMinutes = it)) },
            )
            ScheduleTimeButton(
                label = stringResource(R.string.schedule_end),
                minutes = slot.endMinutes,
                modifier = Modifier.weight(1f),
                onPick = { onUpdate(slot.copy(endMinutes = it)) },
            )
        }
        Spacer(Modifier.height(design.spacing.tight))
        OutlinedTextField(
            value = slot.room,
            onValueChange = { onUpdate(slot.copy(room = it)) },
            label = {
                Text(
                    text = stringResource(R.string.schedule_field_ruang),
                    style = design.type.subhead,
                    color = colors.muted,
                )
            },
            singleLine = true,
            textStyle = design.type.body,
            shape = MaterialTheme.shapes.small,
            colors = fieldColors(colors),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun ScheduleDayPicker(
    label: String,
    day: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(design.spacing.micro)) {
        Text(text = label, style = design.type.subhead, color = colors.muted)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, colors.separator),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
            ) {
                Text(
                    text = day?.let(::dayLabel) ?: stringResource(R.string.schedule_day_empty),
                    style = design.type.calloutMedium,
                    color = colors.ink,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = MaterialTheme.shapes.small,
                containerColor = colors.elevated,
            ) {
                (1..5).forEach { value ->
                    DropdownMenuItem(
                        text = { Text(dayLabel(value), style = design.type.callout, color = colors.ink) },
                        onClick = {
                            expanded = false
                            onSelect(value)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun ScheduleTimeButton(
    label: String,
    minutes: Int?,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    val context = LocalContext.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(design.spacing.micro)) {
        Text(text = label, style = design.type.subhead, color = colors.muted)
        OutlinedButton(
            onClick = {
                TimePickerDialog(
                    context,
                    { _, hour, minute -> onPick(hour * 60 + minute) },
                    (minutes ?: 480) / 60,
                    (minutes ?: 480) % 60,
                    true,
                ).show()
            },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, colors.separator),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
        ) {
            Text(
                text = minutes?.let(::formatMinutes) ?: "--.--",
                style = design.type.calloutMedium,
                color = colors.ink,
            )
        }
    }
}
