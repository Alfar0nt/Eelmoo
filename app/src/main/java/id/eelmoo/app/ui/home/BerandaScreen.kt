package id.eelmoo.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.components.EelmooLargeTitle
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EelmooTextButton
import id.eelmoo.app.ui.components.EelmooSkeleton
import id.eelmoo.app.ui.components.EelmooSkeletonList
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.components.ProfileAvatarButton
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.components.StatusPill
import id.eelmoo.app.ui.components.StatusTone
import id.eelmoo.app.ui.components.rememberSkeletonVisible
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooSurface
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BerandaRoute(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenJadwal: () -> Unit,
    onOpenAkademik: () -> Unit,
    onOpenAnnouncement: (String) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenPortal: () -> Unit = {},
    onOpenTasks: () -> Unit = onOpenJadwal,
    onOpenTaskUrl: (String, String) -> Unit = { _, _ -> },
    viewModel: BerandaViewModel = viewModel(factory = BerandaViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BerandaScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onOpenSettings = onOpenSettings,
        onOpenJadwal = onOpenJadwal,
        onOpenAkademik = onOpenAkademik,
        onOpenAnnouncement = onOpenAnnouncement,
        onOpenProfile = onOpenProfile,
        onOpenPortal = onOpenPortal,
        onOpenTasks = onOpenTasks,
        onOpenTaskUrl = onOpenTaskUrl,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BerandaScreen(
    state: BerandaUiState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenJadwal: () -> Unit,
    onOpenAkademik: () -> Unit,
    onOpenAnnouncement: (String) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenPortal: () -> Unit = {},
    onOpenTasks: () -> Unit = onOpenJadwal,
    onOpenTaskUrl: (String, String) -> Unit = { _, _ -> },
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val showSkeleton = rememberSkeletonVisible(state.loading)
    val dateLabel = remember {
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
            .format(LocalDate.now())
    }
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (showSkeleton) {
            EelmooSkeletonList(
                modifier = Modifier.fillMaxSize().padding(design.screenPadding()),
                label = stringResource(R.string.loading_skeleton),
                itemCount = 4,
            ) { index ->
                EelmooSkeleton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(
                            when (index) {
                                0 -> 56.dp
                                1 -> 112.dp
                                else -> 72.dp
                            },
                        ),
                )
            }
        } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = design.screenPadding(),
            verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
        ) {
            item(key = "header", contentType = "header") {
                EelmooLargeTitle(
                    title = stringResource(R.string.beranda_title),
                    eyebrow = stringResource(R.string.eyebrow_beranda),
                    subtitle = dateLabel,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
                        ) {
                            EelmooIconButton(
                                icon = EelmooIcon.SETTINGS,
                                contentDescription = stringResource(R.string.beranda_settings_desc),
                                tint = if (design.isNeo) colors.ink else colors.accentText,
                                onClick = onOpenSettings,
                            )
                            ProfileAvatarButton(
                                name = state.profileName,
                                onClick = onOpenProfile,
                            )
                        }
                    },
                )
            }

            if (state.profilePrompt) {
                item(key = "profile_prompt", contentType = "profile_prompt") {
                    EelmooCard {
                        Text(
                            text = stringResource(R.string.beranda_profile_prompt_title),
                            style = design.type.headline,
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(design.spacing.micro))
                        Text(
                            text = stringResource(R.string.beranda_profile_prompt_body),
                            style = design.type.callout,
                            color = colors.muted,
                        )
                        Spacer(Modifier.height(design.spacing.buttonVertical))
                        EelmooSecondaryButton(
                            text = stringResource(R.string.beranda_profile_prompt_action),
                            onClick = onOpenAkademik,
                        )
                    }
                }
            }

            item(key = "today_header", contentType = "section") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = design.spacing.micro),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.beranda_next_class),
                        style = design.type.headline,
                        color = colors.ink,
                    )
                    if (state.todayClassTotal > 0) {
                        val badgeShape = RoundedCornerShape(if (design.isNeo) 0.dp else 8.dp)
                        Box(
                            modifier = Modifier
                                .clip(badgeShape)
                                .background(colors.surface, badgeShape)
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
                                text = stringResource(R.string.beranda_class_count, state.todayClassTotal)
                                    .uppercase(Locale.ROOT),
                                style = design.type.micro,
                                color = colors.ink,
                            )
                        }
                    }
                }
            }
            item(key = "today_classes", contentType = "today_class") {
                if (state.todayClasses.isEmpty()) {
                    EelmooCard {
                        EmptyState(
                            title = stringResource(R.string.beranda_no_class_today),
                            actionLabel = stringResource(R.string.beranda_view_schedule),
                            onAction = onOpenJadwal,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                        state.todayClasses.forEach { today ->
                            TodayClassCard(item = today)
                        }
                        if (state.todayClassTotal > state.todayClasses.size) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                EelmooTextButton(
                                    text = stringResource(R.string.common_view_all),
                                    onClick = onOpenJadwal,
                                    color = colors.accentText,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "deadline_header", contentType = "section") {
                SectionHeader(title = stringResource(R.string.beranda_tasks))
            }
            item(key = "deadline", contentType = "deadline") {
                val deadline = state.nearestDeadline
                if (deadline != null) {
                    val deadlineInk = colors.onStatus
                    val shape = RoundedCornerShape(design.radius.card)
                    val badgeShape = RoundedCornerShape(if (design.isNeo) 0.dp else 8.dp)
                    val openTask = deadline.url?.let { url ->
                        { onOpenTaskUrl(url, deadline.title) }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .eelmooSurface(design, colors.error, shape)
                            .then(
                                if (openTask != null) {
                                    Modifier.clickable(onClick = openTask)
                                } else {
                                    Modifier
                                },
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(design.spacing.micro),
                    ) {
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
                                    text = "DEADLINE ${deadline.timeLabel}",
                                    style = design.type.micro,
                                    color = colors.ink,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
                            ) {
                                if (deadline.overdue) {
                                    Text(
                                        text = stringResource(R.string.beranda_overdue).uppercase(),
                                        style = design.type.micro,
                                        color = deadlineInk,
                                    )
                                }
                                EelmooIcon(
                                    icon = EelmooIcon.ARROW_UP_RIGHT,
                                    tint = deadlineInk,
                                    contentDescription = "Buka tugas ${deadline.title}",
                                )
                            }
                        }
                        Text(
                            text = deadline.title,
                            style = design.type.headline,
                            color = deadlineInk,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        if (deadline.courseName.isNotBlank()) {
                            Text(
                                text = deadline.courseName,
                                style = design.type.calloutMedium,
                                color = deadlineInk.copy(alpha = 0.85f),
                            )
                        }
                    }
                    if (state.openDeadlineCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            EelmooTextButton(
                                text = "${stringResource(R.string.common_view_all)} (${state.openDeadlineCount})",
                                onClick = onOpenTasks,
                                color = colors.accentText,
                            )
                        }
                    }
                } else {
                    EelmooCard {
                        EmptyState(title = stringResource(R.string.beranda_no_deadline))
                    }
                }
            }

            if (state.setup.isNotEmpty()) {
                item(key = "setup_checklist", contentType = "setup") {
                    SetupChecklistCard(
                        items = state.setup,
                        onOpenPortal = onOpenPortal,
                        onOpenProfile = onOpenProfile,
                        onOpenJadwal = onOpenJadwal,
                    )
                }
            }

            item(key = "announcements_header", contentType = "section") {
                SectionHeader(title = stringResource(R.string.beranda_announcements))
            }
            if (state.announcements.isEmpty()) {
                item(key = "announcements_empty", contentType = "announcement_empty") {
                    EelmooCard {
                        EmptyState(title = stringResource(R.string.beranda_no_announcements))
                    }
                }
            } else {
                items(
                    items = state.announcements,
                    key = { it.id },
                    contentType = { "announcement" },
                ) { announcement ->
                    EelmooCard(modifier = Modifier.clickable { onOpenAnnouncement(announcement.id) }) {
                        Text(
                            text = announcement.title,
                            style = design.type.headline,
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(design.spacing.micro))
                        Text(
                            text = announcement.body,
                            style = design.type.callout,
                            color = colors.muted,
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SetupChecklistCard(
    items: List<SetupItem>,
    onOpenPortal: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenJadwal: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    EelmooCard {
        Text(
            text = stringResource(R.string.beranda_setup_title),
            style = design.type.headline,
            color = colors.ink,
        )
        Spacer(Modifier.height(design.spacing.tight))
        items.forEach { item ->
            val open = when (item.key) {
                SetupChecklist.SIAMIK_LOGIN_SYNC, SetupChecklist.ILMU2_LOGIN_SYNC -> onOpenPortal
                SetupChecklist.PROFILE -> onOpenProfile
                else -> onOpenJadwal
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(design.radius.segment))
                    .clickable(onClick = open)
                    .padding(vertical = design.spacing.tight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = item.title, style = design.type.calloutMedium, color = colors.ink)
                    item.hint?.let { hint ->
                        Text(
                            text = hint,
                            style = design.type.callout,
                            color = colors.muted,
                            modifier = Modifier.padding(top = design.spacing.micro),
                        )
                    }
                }
                EelmooIcon(icon = EelmooIcon.CHEVRON_RIGHT, tint = colors.muted)
            }
        }
    }
}

@Composable
private fun TodayClassCard(item: TodayClassUi) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val ongoing = item.status == TodayClassStatus.ONGOING
    val shape = RoundedCornerShape(design.radius.card)
    val background = if (ongoing) colors.segmentActive else colors.surface
    val ink = if (ongoing) colors.onAccent else colors.ink
    val subInk = if (ongoing) colors.onAccent else colors.muted
    val chipShape = RoundedCornerShape(design.radius.segment)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .eelmooSurface(design = design, background = background, shape = shape)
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
                    .clip(chipShape)
                    .background(colors.surface, chipShape)
                    .then(
                        if (design.isNeo) {
                            Modifier.border(design.border.width, design.border.color, chipShape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(text = item.timeLabel, style = design.type.micro, color = colors.ink)
            }
            val statusLabel = when (item.status) {
                TodayClassStatus.ONGOING -> "SEDANG BERLANGSUNG"
                TodayClassStatus.NEXT -> "BERIKUTNYA"
                TodayClassStatus.UPCOMING -> "NANTI"
            }
            Text(
                text = statusLabel,
                style = design.type.micro,
                color = subInk,
                maxLines = 1,
                modifier = Modifier.padding(start = design.spacing.tight),
            )
        }
        Text(text = item.courseName, style = design.type.headline, color = ink)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (item.room.isBlank()) "" else stringResource(R.string.beranda_room, item.room),
                style = design.type.micro,
                color = subInk,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = design.spacing.tight),
            )
            item.sks?.let { sks ->
                Text(text = "$sks SKS", style = design.type.micro, color = subInk, maxLines = 1)
            }
        }
    }
}
