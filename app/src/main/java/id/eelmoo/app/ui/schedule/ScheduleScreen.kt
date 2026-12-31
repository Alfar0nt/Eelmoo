package id.eelmoo.app.ui.schedule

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import id.eelmoo.app.ui.components.ProfileAvatarButton
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.components.StatusPill
import id.eelmoo.app.ui.components.StatusTone
import androidx.compose.foundation.shape.RoundedCornerShape
import id.eelmoo.app.ui.theme.EelmooRadius
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooScreenPadding

@Composable
fun ScheduleRoute(
    container: AppContainer,
    onOpenEditor: (Long?) -> Unit,
    onImportKrs: () -> Unit,
    onOpenProfile: () -> Unit = {},
    viewModel: ScheduleViewModel = viewModel(factory = ScheduleViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScheduleScreen(
        state = state,
        onSelectSemester = viewModel::selectSemester,
        onOpenEditor = onOpenEditor,
        onImportKrs = onImportKrs,
        onOpenProfile = onOpenProfile,
    )
}

@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    onSelectSemester: (Long) -> Unit,
    onOpenEditor: (Long?) -> Unit,
    onImportKrs: () -> Unit,
    onOpenProfile: () -> Unit = {},
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = eelmooScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(EelmooSpacing.contentGap),
    ) {
        item(key = "header", contentType = "header") {
            EelmooLargeTitle(
                title = stringResource(R.string.jadwal_title),
                trailing = {
                    ProfileAvatarButton(
                        name = state.profileName,
                        onClick = onOpenProfile,
                    )
                },
            )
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
                    Spacer(Modifier.height(EelmooSpacing.tight))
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
                Column(verticalArrangement = Arrangement.spacedBy(EelmooSpacing.tight)) {
                    EelmooPrimaryButton(
                        text = stringResource(R.string.portal_pull_krs),
                        onClick = onImportKrs,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    EelmooSecondaryButton(
                        text = stringResource(R.string.schedule_add_course),
                        onClick = { onOpenEditor(null) },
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
                        actionLabel = if (state.isReadOnly) null else stringResource(R.string.portal_pull_krs),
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
            Column(verticalArrangement = Arrangement.spacedBy(EelmooSpacing.tight)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = EelmooSpacing.micro),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.tight),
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
                            horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.row),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.timeLabel,
                                    style = EelmooType.calloutMedium,
                                    color = colors.accent,
                                )
                                Spacer(Modifier.height(EelmooSpacing.micro))
                                Text(text = entry.courseName, style = EelmooType.headline, color = colors.ink)
                                if (entry.room.isNotBlank()) {
                                    Text(
                                        text = stringResource(R.string.schedule_room, entry.room),
                                        style = EelmooType.subhead,
                                        color = colors.muted,
                                        modifier = Modifier.padding(top = EelmooSpacing.hairline),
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
                                    shape = RoundedCornerShape(EelmooRadius.segment),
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
                        modifier = Modifier.padding(top = EelmooSpacing.hairline),
                    )
                    if (!state.isReadOnly) {
                        Spacer(Modifier.height(EelmooSpacing.tight))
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
    val design = LocalEelmooDesign.current; val colors = design.colors
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(EelmooSpacing.tight)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.semesterOptions.isNotEmpty(),
                shape = RoundedCornerShape(EelmooRadius.button),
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
                shape = RoundedCornerShape(EelmooRadius.segment),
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
