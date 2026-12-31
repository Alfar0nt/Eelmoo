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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.components.StatusPill
import id.eelmoo.app.ui.components.StatusTone
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooScreenPadding
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ArchiveRoute(
    container: AppContainer,
    onBack: () -> Unit,
    viewModel: ArchiveViewModel = viewModel(factory = ArchiveViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ArchiveScreen(
        state = state,
        onBack = onBack,
        onSelectSemester = viewModel::selectSemester,
    )
}

@Composable
fun ArchiveScreen(
    state: ArchiveUiState,
    onBack: () -> Unit,
    onSelectSemester: (Long) -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    var expanded by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = eelmooScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(EelmooSpacing.contentGap),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EelmooIconButton(
                    icon = EelmooIcon.BACK,
                    contentDescription = stringResource(R.string.archive_back_desc),
                    tint = colors.accent,
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.archive_title),
                    style = EelmooType.largeTitle,
                    color = colors.ink,
                )
            }
        }
        if (state.archivedSemesters.isEmpty()) {
            item(key = "empty") {
                EelmooCard {
                    EmptyState(
                        title = stringResource(R.string.archive_empty_title),
                        message = stringResource(R.string.archive_empty_body),
                    )
                }
            }
        } else {
            item(key = "picker") {
                Column {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, colors.separator),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                    ) {
                        Text(
                            text = state.selectedSemester?.let(::semesterLabel)
                                ?: stringResource(R.string.archive_title),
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
                        state.archivedSemesters.forEach { semester ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = semesterLabel(semester),
                                        style = EelmooType.callout,
                                        color = colors.ink,
                                    )
                                },
                                onClick = {
                                    expanded = false
                                    onSelectSemester(semester.id)
                                },
                            )
                        }
                    }
                }
            }
            item(key = "readonly") {
                EelmooCard {
                    StatusPill(
                        text = stringResource(R.string.archive_readonly),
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
            item(key = "courses_header") {
                SectionHeader(title = stringResource(R.string.archive_courses))
            }
            if (state.courses.isEmpty()) {
                item(key = "courses_empty") {
                    EelmooCard {
                        Text(
                            text = stringResource(R.string.archive_no_courses),
                            style = EelmooType.callout,
                            color = colors.muted,
                        )
                    }
                }
            } else {
                state.courses.forEach { course ->
                    item(key = "course-${course.id}") {
                        EelmooCard {
                            Text(text = course.nama, style = EelmooType.headline, color = colors.ink)
                            val detail = listOfNotNull(
                                course.kode,
                                course.sks?.let { "$it SKS" },
                                course.kelas,
                                course.dosen,
                            ).joinToString(" · ")
                            if (detail.isNotBlank()) {
                                Text(
                                    text = detail,
                                    style = EelmooType.subhead,
                                    color = colors.muted,
                                    modifier = Modifier.padding(top = EelmooSpacing.micro),
                                )
                            }
                        }
                    }
                }
            }
            item(key = "schedule_header") {
                SectionHeader(title = stringResource(R.string.archive_schedule))
            }
            if (state.schedule.isEmpty()) {
                item(key = "schedule_empty") {
                    EelmooCard {
                        Text(
                            text = stringResource(R.string.archive_no_schedule),
                            style = EelmooType.callout,
                            color = colors.muted,
                        )
                    }
                }
            } else {
                state.schedule.forEach { item ->
                    item(key = "schedule-${item.slotId}") {
                        EelmooCard {
                            Text(
                                text = "${dayLabel(item.dayOfWeek)} · ${clock(item.startMinutes)}–${clock(item.endMinutes)}",
                                style = EelmooType.calloutMedium,
                                color = colors.accent,
                            )
                            Text(
                                text = item.courseName,
                                style = EelmooType.headline,
                                color = colors.ink,
                                modifier = Modifier.padding(top = EelmooSpacing.hairline),
                            )
                            if (item.room.isNotBlank()) {
                                Text(
                                    text = item.room,
                                    style = EelmooType.subhead,
                                    color = colors.muted,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "deadlines_header") {
                SectionHeader(title = stringResource(R.string.archive_deadlines))
            }
            if (state.deadlines.isEmpty()) {
                item(key = "deadlines_empty") {
                    EelmooCard {
                        Text(
                            text = stringResource(R.string.archive_no_deadlines),
                            style = EelmooType.callout,
                            color = colors.muted,
                        )
                    }
                }
            } else {
                state.deadlines.forEach { deadline ->
                    item(key = "deadline-${deadline.id}") {
                        EelmooCard {
                            Text(text = deadline.title, style = EelmooType.headline, color = colors.ink)
                            Text(
                                text = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID"))
                                    .format(Instant.ofEpochMilli(deadline.dueAt).atZone(ZoneId.systemDefault())),
                                style = EelmooType.subhead,
                                color = colors.muted,
                                modifier = Modifier.padding(top = EelmooSpacing.hairline),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun semesterLabel(semester: SemesterEntity): String =
    "Semester ${semester.number} · ${semester.academicYear} ${semester.term.label}"

private fun dayLabel(day: Int): String = when (day) {
    1 -> "Senin"
    2 -> "Selasa"
    3 -> "Rabu"
    4 -> "Kamis"
    5 -> "Jumat"
    6 -> "Sabtu"
    7 -> "Minggu"
    else -> "-"
}

private fun clock(minutes: Int): String =
    String.format(Locale.US, "%02d.%02d", minutes / 60, minutes % 60)
