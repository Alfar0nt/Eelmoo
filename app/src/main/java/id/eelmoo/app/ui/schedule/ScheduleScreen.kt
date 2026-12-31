package id.eelmoo.app.ui.schedule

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooLargeTitle
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.components.StatusPill
import id.eelmoo.app.ui.components.StatusTone
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors

@Composable
fun ScheduleRoute(
    container: AppContainer,
    onOpenEditor: (Long?) -> Unit,
    onImportKrs: () -> Unit,
    viewModel: ScheduleViewModel = viewModel(factory = ScheduleViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScheduleScreen(
        state = state,
        onSelectSemester = viewModel::selectSemester,
        onOpenEditor = onOpenEditor,
        onImportKrs = onImportKrs,
    )
}

@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    onSelectSemester: (Long) -> Unit,
    onOpenEditor: (Long?) -> Unit,
    onImportKrs: () -> Unit,
) {
    val colors = LocalEelmooColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header", contentType = "header") {
            EelmooLargeTitle(title = stringResource(R.string.jadwal_title))
        }
        item(key = "semester", contentType = "semester") {
            SemesterPicker(state = state, onSelectSemester = onSelectSemester)
        }
        if (state.isReadOnly) {
            item(key = "readonly", contentType = "readonly") {
                EelmooCard {
                    StatusPill(
                        text = stringResource(R.string.schedule_archive_readonly),
                        tone = StatusTone.NEUTRAL,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.schedule_archived_readonly),
                        style = EelmooType.callout,
                        color = colors.muted,
                    )
                }
            }
        }
        if (!state.isReadOnly) {
            item(key = "actions", contentType = "actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EelmooPrimaryButton(
                        text = stringResource(R.string.schedule_add_course),
                        onClick = { onOpenEditor(null) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    EelmooSecondaryButton(
                        text = stringResource(R.string.schedule_import_krs),
                        onClick = onImportKrs,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (state.empty && !state.semesterMissing) {
            item(key = "empty", contentType = "empty") {
                EelmooCard {
                    EmptyState(
                        title = stringResource(R.string.schedule_empty_title),
                        message = stringResource(R.string.schedule_empty_message),
                        actionLabel = if (state.isReadOnly) null else stringResource(R.string.schedule_import_krs),
                        onAction = if (state.isReadOnly) null else onImportKrs,
                    )
                }
            }
        }
        items(
            items = state.days,
            key = { "day-${it.dayOfWeek}" },
            contentType = { "day" },
        ) { day ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = day.label, style = EelmooType.headline, color = colors.ink)
                    if (day.isToday) {
                        StatusPill(text = stringResource(R.string.schedule_today))
                    }
                }
                day.entries.forEach { entry ->
                    EelmooCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.timeLabel,
                                    style = EelmooType.calloutMedium,
                                    color = colors.accent,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(text = entry.courseName, style = EelmooType.headline, color = colors.ink)
                                if (entry.room.isNotBlank()) {
                                    Text(
                                        text = stringResource(R.string.schedule_room, entry.room),
                                        style = EelmooType.subhead,
                                        color = colors.muted,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                                if (!entry.lecturer.isNullOrBlank()) {
                                    Text(
                                        text = entry.lecturer,
                                        style = EelmooType.subhead,
                                        color = colors.muted,
                                    )
                                }
                            }
                            if (!state.isReadOnly) {
                                TextButton(
                                    onClick = { onOpenEditor(entry.courseId) },
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = stringResource(R.string.schedule_edit),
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
        if (state.unscheduled.isNotEmpty()) {
            item(key = "unscheduled_header", contentType = "section") {
                SectionHeader(title = stringResource(R.string.schedule_unscheduled))
            }
            items(
                items = state.unscheduled,
                key = { "unscheduled-${it.courseId}" },
                contentType = { "unscheduled" },
            ) { course ->
                EelmooCard {
                    Text(text = course.courseName, style = EelmooType.headline, color = colors.ink)
                    Text(
                        text = stringResource(R.string.schedule_not_set),
                        style = EelmooType.subhead,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    if (!state.isReadOnly) {
                        Spacer(Modifier.height(8.dp))
                        EelmooSecondaryButton(
                            text = stringResource(R.string.schedule_set),
                            onClick = { onOpenEditor(course.courseId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SemesterPicker(
    state: ScheduleUiState,
    onSelectSemester: (Long) -> Unit,
) {
    val colors = LocalEelmooColors.current
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.semesterOptions.isNotEmpty(),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, colors.separator),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
            ) {
                Text(
                    text = state.selectedSemesterLabel,
                    style = EelmooType.calloutMedium,
                    color = colors.ink,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = MaterialTheme.shapes.small,
                containerColor = colors.elevated,
            ) {
                state.semesterOptions.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (option.isActive) {
                                    "${option.label} · ${stringResource(R.string.schedule_active)}"
                                } else {
                                    option.label
                                },
                                style = EelmooType.callout,
                                color = colors.ink,
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectSemester(option.id)
                        },
                    )
                }
            }
        }
    }
}
