package id.eelmoo.app.ui.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EelmooLargeTitle
import id.eelmoo.app.ui.components.EelmooSegmentedControl
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.components.ProfileAvatarButton
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.components.StatusPill
import id.eelmoo.app.ui.components.StatusTone
import id.eelmoo.app.ui.theme.EelmooShadow
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooHardShadow
import id.eelmoo.app.ui.theme.eelmooScreenPadding
import id.eelmoo.app.ui.theme.eelmooSurface
import java.time.LocalTime
import java.util.Locale
import kotlinx.coroutines.launch

enum class SchedulePage { KULIAH, TUGAS }

private enum class TaskFilter { SEMUA, BELUM, SELESAI }

private val weekdayChips = listOf(
    1 to "SEN",
    2 to "SEL",
    3 to "RAB",
    4 to "KAM",
    5 to "JUM",
)

private val weekdayNames = mapOf(
    1 to "Senin",
    2 to "Selasa",
    3 to "Rabu",
    4 to "Kamis",
    5 to "Jumat",
)

@Composable
fun ScheduleRoute(
    container: AppContainer,
    page: SchedulePage = SchedulePage.KULIAH,
    onPageChange: (SchedulePage) -> Unit = {},
    onOpenEditor: (Long?) -> Unit,
    onImportKrs: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onOpenTask: (String?, String) -> Unit = { _, _ -> },
    viewModel: ScheduleViewModel = viewModel(factory = ScheduleViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScheduleScreen(
        state = state,
        onSelectSemester = viewModel::selectSemester,
        onSelectDay = viewModel::selectDay,
        onOpenEditor = onOpenEditor,
        onImportKrs = onImportKrs,
        onOpenProfile = onOpenProfile,
        page = page,
        onPageChange = onPageChange,
        onSetTaskDone = viewModel::setTaskDone,
        onOpenTask = onOpenTask,
    )
}

@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    onSelectSemester: (Long) -> Unit,
    onSelectDay: (Int) -> Unit = {},
    onOpenEditor: (Long?) -> Unit,
    onImportKrs: () -> Unit,
    onOpenProfile: () -> Unit = {},
    page: SchedulePage = SchedulePage.KULIAH,
    onPageChange: (SchedulePage) -> Unit = {},
    onSetTaskDone: (Long, Boolean) -> Unit = { _, _ -> },
    onOpenTask: (String?, String) -> Unit = { _, _ -> },
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = page.ordinal) { SchedulePage.entries.size }
    val semesterNumber = state.selectedSemesterLabel.substringAfter("Semester ", "").substringBefore(" ")
    val taskCount = state.tasks.size
    val eyebrow = if (page == SchedulePage.KULIAH) {
        "SEMESTER $semesterNumber • ${state.totalSks} SKS"
    } else {
        "SEMESTER $semesterNumber • $taskCount TUGAS"
    }

    LaunchedEffect(page) {
        if (pagerState.currentPage != page.ordinal) {
            pagerState.animateScrollToPage(page.ordinal)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            val target = SchedulePage.entries.getOrNull(settled) ?: return@collect
            if (target != page) onPageChange(target)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = design.spacing.screen)
                .padding(top = design.spacing.top),
        ) {
            EelmooLargeTitle(
                title = if (page == SchedulePage.KULIAH) "Jadwal Kuliah" else "Tugas",
                eyebrow = eyebrow,
                trailing = {
                    ProfileAvatarButton(
                        name = state.profileName,
                        onClick = onOpenProfile,
                    )
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = design.spacing.tight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
            ) {
                EelmooIconButton(
                    icon = EelmooIcon.CHEVRON_LEFT,
                    contentDescription = "Halaman sebelumnya",
                    tint = if (pagerState.currentPage > 0) colors.ink else colors.muted,
                    enabled = pagerState.currentPage > 0,
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                        }
                    },
                )
                EelmooSegmentedControl(
                    options = listOf(
                        SchedulePage.KULIAH to "Jadwal Kuliah",
                        SchedulePage.TUGAS to "Tugas",
                    ),
                    selected = if (pagerState.currentPage == 0) SchedulePage.KULIAH else SchedulePage.TUGAS,
                    onSelect = { target ->
                        scope.launch { pagerState.animateScrollToPage(target.ordinal) }
                    },
                    modifier = Modifier.weight(1f),
                )
                EelmooIconButton(
                    icon = EelmooIcon.CHEVRON_RIGHT,
                    contentDescription = "Halaman berikutnya",
                    tint = if (pagerState.currentPage < SchedulePage.entries.size - 1) colors.ink else colors.muted,
                    enabled = pagerState.currentPage < SchedulePage.entries.size - 1,
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                (pagerState.currentPage + 1).coerceAtMost(SchedulePage.entries.size - 1),
                            )
                        }
                    },
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { index ->
            when (SchedulePage.entries[index]) {
                SchedulePage.KULIAH -> KuliahPage(
                    state = state,
                    onSelectSemester = onSelectSemester,
                    onSelectDay = onSelectDay,
                    onOpenEditor = onOpenEditor,
                    onImportKrs = onImportKrs,
                )
                SchedulePage.TUGAS -> TugasPage(
                    state = state,
                    onSetTaskDone = onSetTaskDone,
                    onOpenTask = onOpenTask,
                )
            }
        }
    }
}

@Composable
private fun KuliahPage(
    state: ScheduleUiState,
    onSelectSemester: (Long) -> Unit,
    onSelectDay: (Int) -> Unit,
    onOpenEditor: (Long?) -> Unit,
    onImportKrs: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val nowMinutes = remember { LocalTime.now().let { it.hour * 60 + it.minute } }
    val selectedDay = state.days.firstOrNull { it.dayOfWeek == state.selectedDayOfWeek }
    val selectedLabel = selectedDay?.label ?: weekdayNames[state.selectedDayOfWeek] ?: "Senin"
    val selectedSks = selectedDay?.entries?.sumOf { it.sks ?: 0 } ?: 0
    val nextSlotId = if (selectedDay?.isToday == true) {
        selectedDay.entries
            .filter { it.startMinutes > nowMinutes }
            .minByOrNull { it.startMinutes }
            ?.slotId
    } else {
        null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = design.spacing.screen,
            end = design.spacing.screen,
            top = design.spacing.tight,
            bottom = design.spacing.bottom,
        ),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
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
                    Spacer(Modifier.height(design.spacing.tight))
                    Text(
                        text = stringResource(R.string.schedule_archived_readonly),
                        style = design.type.callout,
                        color = colors.muted,
                    )
                }
            }
        }
        if (!state.isReadOnly) {
            item(key = "actions", contentType = "actions") {
                EelmooCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
                        ) {
                            val pillShape = RoundedCornerShape(if (design.isNeo) 0.dp else 8.dp)
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(
                                        if (design.isNeo) colors.success else colors.accentSurface,
                                        pillShape,
                                    )
                                    .then(
                                        if (design.isNeo) {
                                            Modifier.border(design.border.width, design.border.color, pillShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "KRS SIAMIK",
                                    style = design.type.micro,
                                    color = if (design.isNeo) colors.onStatus else colors.ink,
                                )
                            }
                            Text(
                                text = "${state.courseCount} MATKUL",
                                style = design.type.micro,
                                color = colors.ink,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
                        ) {
                            ScheduleChipButton(
                                text = stringResource(R.string.schedule_import_krs),
                                background = colors.accentFill,
                                contentColor = colors.onAccent,
                                onClick = onImportKrs,
                                modifier = Modifier.weight(1f),
                            )
                            ScheduleChipButton(
                                text = "+ ${stringResource(R.string.schedule_add_course)}",
                                background = colors.segmentBg,
                                contentColor = colors.ink,
                                onClick = { onOpenEditor(null) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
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
        item(key = "day_selector", contentType = "day_selector") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
            ) {
                weekdayChips.forEach { (day, label) ->
                    val active = state.selectedDayOfWeek == day
                    val shape = RoundedCornerShape(design.radius.segment)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .then(
                                if (active && design.isNeo) {
                                    Modifier.eelmooHardShadow(design, shape = shape)
                                } else {
                                    Modifier
                                },
                            )
                            .clip(shape)
                            .background(if (active) colors.segmentActive else colors.surface)
                            .border(
                                width = if (design.isNeo) design.border.width else 1.dp,
                                color = if (design.isNeo) design.border.color else colors.separator,
                                shape = shape,
                            )
                            .selectable(
                                selected = active,
                                role = Role.Tab,
                                onClick = { onSelectDay(day) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = design.type.micro,
                            color = if (active) {
                                if (design.isNeo) colors.onAccent else colors.ink
                            } else {
                                colors.ink
                            },
                        )
                    }
                }
            }
        }
        item(key = "selected_day_header", contentType = "selected_day_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedLabel.uppercase(Locale.ROOT),
                    style = design.type.title,
                    color = colors.ink,
                )
                Text(
                    text = "$selectedSks SKS HARI INI",
                    style = design.type.micro,
                    color = colors.muted,
                )
            }
        }
        if (selectedDay == null || selectedDay.entries.isEmpty()) {
            item(key = "selected_empty", contentType = "selected_empty") {
                EelmooCard {
                    Text(
                        text = "Tidak ada mata kuliah pada hari ini.",
                        style = design.type.callout,
                        color = colors.muted,
                    )
                }
            }
        } else {
            items(
                items = selectedDay.entries,
                key = { "slot-${it.slotId}" },
                contentType = { "entry" },
            ) { entry ->
                val isNow = selectedDay.isToday &&
                    nowMinutes >= entry.startMinutes &&
                    nowMinutes < entry.endMinutes
                val highlighted = isNow && design.isNeo
                val isNext = !isNow && design.isNeo && entry.slotId == nextSlotId
                val cardBg = when {
                    highlighted -> colors.segmentActive
                    isNext -> colors.segmentBg
                    else -> colors.surface
                }
                val cardInk = if (highlighted) colors.onAccent else colors.ink
                val cardMuted = if (highlighted) colors.onAccent else colors.muted
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .eelmooSurface(
                            design = design,
                            background = cardBg,
                            shape = RoundedCornerShape(design.radius.card),
                            border = if (isNext) design.border.copy(color = colors.accent) else design.border,
                        )
                        .padding(design.spacing.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(design.spacing.tight),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .border(
                                    width = if (design.isNeo) design.border.width else 1.dp,
                                    color = if (design.isNeo) design.border.color else colors.separator,
                                    shape = RoundedCornerShape(design.radius.segment),
                                )
                                .background(colors.surface)
                                .padding(horizontal = design.spacing.tight, vertical = design.spacing.micro),
                        ) {
                            Text(
                                text = entry.timeLabel,
                                style = design.type.micro,
                                color = colors.ink,
                            )
                        }
                        val status = when {
                            isNow -> "BERLANGSUNG"
                            isNext -> "BERIKUTNYA"
                            entry.startMinutes < 12 * 60 -> "SESI PAGI"
                            else -> "SESI SIANG"
                        }
                        Text(
                            text = status,
                            style = design.type.micro,
                            color = cardMuted,
                        )
                    }
                    Text(
                        text = entry.courseName,
                        style = design.type.headline,
                        color = cardInk,
                    )
                    if (!entry.lecturer.isNullOrBlank()) {
                        Text(
                            text = "Dosen: ${entry.lecturer}",
                            style = design.type.callout,
                            color = cardMuted,
                        )
                    }
                    HorizontalDivider(
                        color = if (design.isNeo) design.border.color else colors.separator,
                        thickness = if (design.isNeo) design.border.width else 1.dp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "RUANG: ${entry.room.ifBlank { "-" }}",
                            style = design.type.micro,
                            color = cardMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = design.spacing.tight),
                        )
                        Text(
                            text = "${entry.sks ?: 0} SKS",
                            style = design.type.micro,
                            color = cardMuted,
                            maxLines = 1,
                        )
                    }
                    if (!state.isReadOnly) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = { onOpenEditor(entry.courseId) },
                                shape = RoundedCornerShape(design.radius.segment),
                            ) {
                                Text(
                                    text = stringResource(R.string.schedule_edit),
                                    style = design.type.calloutMedium,
                                    color = cardInk,
                                )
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
                    Text(text = course.courseName, style = design.type.headline, color = colors.ink)
                    Text(
                        text = stringResource(R.string.schedule_not_set),
                        style = design.type.subhead,
                        color = colors.muted,
                        modifier = Modifier.padding(top = design.spacing.hairline),
                    )
                    if (!state.isReadOnly) {
                        Spacer(Modifier.height(design.spacing.tight))
                        ScheduleChipButton(
                            text = stringResource(R.string.schedule_set),
                            background = colors.segmentBg,
                            contentColor = colors.ink,
                            onClick = { onOpenEditor(course.courseId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TugasPage(
    state: ScheduleUiState,
    onSetTaskDone: (Long, Boolean) -> Unit,
    onOpenTask: (String?, String) -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    var filter by remember { mutableStateOf(TaskFilter.SEMUA) }
    val open = state.tasks.filterNot { it.isDone }
    val done = state.tasks.filter { it.isDone }
    val urgent = open.filter { it.urgent }.sortedBy { it.dueAt }
    val upcoming = open.filterNot { it.urgent }.sortedBy { it.dueAt }
    val visibleDone = if (filter == TaskFilter.BELUM) emptyList() else done.sortedBy { it.dueAt }
    val showOpen = filter != TaskFilter.SELESAI

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = design.spacing.screen,
            end = design.spacing.screen,
            top = design.spacing.tight,
            bottom = design.spacing.bottom,
        ),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
        item(key = "filters", contentType = "filters") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
            ) {
                TaskFilter.entries.forEach { option ->
                    val count = when (option) {
                        TaskFilter.SEMUA -> state.tasks.size
                        TaskFilter.BELUM -> open.size
                        TaskFilter.SELESAI -> done.size
                    }
                    val label = when (option) {
                        TaskFilter.SEMUA -> "SEMUA ($count)"
                        TaskFilter.BELUM -> "BELUM ($count)"
                        TaskFilter.SELESAI -> "SELESAI ($count)"
                    }
                    val active = filter == option
                    val shape = RoundedCornerShape(design.radius.segment)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (active && design.isNeo) {
                                    Modifier.eelmooHardShadow(
                                        design,
                                        shadow = EelmooShadow(2.dp, 2.dp, design.shadow.color),
                                        shape = shape,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clip(shape)
                            .background(if (active) colors.accentFill else colors.surface, shape)
                            .border(
                                width = if (design.isNeo) design.border.width else 1.dp,
                                color = if (design.isNeo) colors.separator else colors.separator,
                                shape = shape,
                            )
                            .selectable(
                                selected = active,
                                role = Role.Tab,
                                onClick = { filter = option },
                            )
                            .defaultMinSize(minHeight = 40.dp)
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = design.type.micro,
                            color = if (active) colors.onAccent else colors.ink,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        if (state.tasks.isEmpty()) {
            item(key = "tasks_empty", contentType = "tasks_empty") {
                EelmooCard {
                    EmptyState(
                        title = "Belum ada tugas",
                        message = "Sinkronkan Ilmu 2 dari Portal untuk menarik tenggat tugas.",
                    )
                }
            }
        }
        if (showOpen && urgent.isNotEmpty()) {
            item(key = "urgent_header", contentType = "section") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "MENDESAK",
                        style = design.type.title,
                        color = colors.ink,
                    )
                    val shape = RoundedCornerShape(if (design.isNeo) 0.dp else 8.dp)
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(colors.error, shape)
                            .then(
                                if (design.isNeo) {
                                    Modifier.border(design.border.width, design.border.color, shape)
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "${urgent.size} HARI INI",
                            style = design.type.micro,
                            color = colors.onStatus,
                        )
                    }
                }
            }
            items(
                items = urgent,
                key = { "urgent-${it.id}" },
                contentType = { "urgent" },
            ) { task ->
                UrgentTaskCard(
                    task = task,
                    onOpen = { onOpenTask(task.url, task.title) },
                    onDone = { onSetTaskDone(task.id, true) },
                )
            }
        }
        if (showOpen && upcoming.isNotEmpty()) {
            item(key = "upcoming_header", contentType = "section") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "MENDATANG",
                        style = design.type.title,
                        color = colors.ink,
                    )
                    Text(
                        text = "${upcoming.size} TUGAS",
                        style = design.type.micro,
                        color = colors.muted,
                    )
                }
            }
            items(
                items = upcoming,
                key = { "upcoming-${it.id}" },
                contentType = { "upcoming" },
            ) { task ->
                UpcomingTaskCard(
                    task = task,
                    onOpen = { onOpenTask(task.url, task.title) },
                )
            }
        }
        if (visibleDone.isNotEmpty()) {
            item(key = "done_header", contentType = "section") {
                Text(
                    text = "SELESAI",
                    style = design.type.title,
                    color = colors.ink,
                )
            }
            items(
                items = visibleDone,
                key = { "done-${it.id}" },
                contentType = { "done" },
            ) { task ->
                DoneTaskCard(task = task, onReactivate = { onSetTaskDone(task.id, false) })
            }
        }
        if (state.tasks.isNotEmpty() && filter == TaskFilter.SEMUA) {
            item(key = "tasks_footer", contentType = "footer") {
                Spacer(Modifier.height(design.spacing.micro))
            }
        }
    }
}

@Composable
private fun UrgentTaskCard(
    task: ScheduleTaskUi,
    onOpen: () -> Unit,
    onDone: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val ink = colors.onStatus
    val shape = RoundedCornerShape(design.radius.card)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .eelmooSurface(design, colors.error, shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(design.spacing.tight),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val badgeShape = RoundedCornerShape(if (design.isNeo) 0.dp else 8.dp)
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
                    text = "DEADLINE ${task.timeLabel}",
                    style = design.type.micro,
                    color = colors.ink,
                )
            }
            Text(
                text = if (task.overdue) "TERLAMBAT" else "BELUM KUMPUL",
                style = design.type.micro,
                color = ink,
            )
        }
        Text(text = task.title, style = design.type.headline, color = ink)
        if (task.courseName.isNotBlank()) {
            Text(
                text = task.courseName,
                style = design.type.calloutMedium,
                color = ink.copy(alpha = 0.85f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = design.spacing.micro),
            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
        ) {
            ScheduleChipButton(
                text = "BUKA ILMU2",
                background = if (design.isNeo) colors.surface else colors.elevated,
                contentColor = colors.ink,
                onClick = onOpen,
                modifier = Modifier.weight(1f),
            )
            ScheduleChipButton(
                text = "TANDAI SELESAI",
                background = colors.accentFill,
                contentColor = colors.onAccent,
                onClick = onDone,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun UpcomingTaskCard(
    task: ScheduleTaskUi,
    onOpen: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    EelmooCard(
        modifier = Modifier.clickable(onClick = onOpen),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(design.spacing.micro),
            ) {
                Text(text = task.dueLabel, style = design.type.micro, color = colors.muted)
                Text(text = task.title, style = design.type.headline, color = colors.ink)
                if (task.courseName.isNotBlank()) {
                    Text(
                        text = task.courseName,
                        style = design.type.calloutMedium,
                        color = colors.muted,
                    )
                }
            }
            EelmooIcon(
                icon = EelmooIcon.ARROW_UP_RIGHT,
                tint = colors.ink,
                contentDescription = "Buka tugas ${task.title}",
            )
        }
    }
}

@Composable
private fun DoneTaskCard(
    task: ScheduleTaskUi,
    onReactivate: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    EelmooCard(background = colors.elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(design.spacing.micro)) {
            Text(text = "SELESAI • ${task.dueLabel}", style = design.type.micro, color = colors.muted)
            Text(text = task.title, style = design.type.headline, color = colors.ink)
            if (task.courseName.isNotBlank()) {
                Text(text = task.courseName, style = design.type.callout, color = colors.muted)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onReactivate, shape = RoundedCornerShape(design.radius.segment)) {
                    Text(
                        text = "Aktifkan lagi",
                        style = design.type.calloutMedium,
                        color = if (design.isNeo) colors.ink else colors.accentText,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleChipButton(
    text: String,
    background: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.segment)
    Box(
        modifier = modifier
            .eelmooHardShadow(
                design = design,
                shadow = if (design.isNeo) {
                    EelmooShadow(2.dp, 2.dp, design.shadow.color)
                } else {
                    design.shadow
                },
                shape = shape,
            )
            .clip(shape)
            .background(if (enabled) background else colors.toggleOff, shape)
            .then(
                if (design.border.width > 0.dp) {
                    Modifier.border(design.border.width, design.border.color, shape)
                } else {
                    Modifier
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 40.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (design.isNeo) text.uppercase(Locale.ROOT) else text,
            style = design.type.micro,
            color = if (enabled) contentColor else colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SemesterPicker(
    state: ScheduleUiState,
    onSelectSemester: (Long) -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.semesterOptions.isNotEmpty(),
            shape = RoundedCornerShape(design.radius.button),
            border = BorderStroke(
                width = if (design.isNeo) design.border.width else 1.dp,
                color = if (design.isNeo) colors.separator else colors.separator,
            ),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
        ) {
            Text(
                text = state.selectedSemesterLabel,
                style = design.type.calloutMedium,
                color = colors.ink,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(design.radius.segment),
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
                            style = design.type.callout,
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
