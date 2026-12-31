package id.eelmoo.app.ui.academic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooPushedHeader
import id.eelmoo.app.ui.components.EelmooSegmentedControl
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.components.StatusPill
import id.eelmoo.app.ui.components.StatusTone
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooScreenPadding

private enum class AcademicHistorySection { KHS, TRANSKRIP, PRESENSI }

@Composable
fun AcademicHistoryRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onSyncSiamik: () -> Unit,
    viewModel: AcademicHistoryViewModel = viewModel(factory = AcademicHistoryViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AcademicHistoryScreen(state = state, onBack = onBack, onSyncSiamik = onSyncSiamik)
}

@Composable
fun AcademicHistoryScreen(
    state: AcademicHistoryUiState,
    onBack: () -> Unit,
    onSyncSiamik: () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(AcademicHistorySection.KHS) }
    val design = LocalEelmooDesign.current; val colors = design.colors
    val sections = listOf(
        AcademicHistorySection.KHS to stringResource(R.string.akademik_history_tab_khs),
        AcademicHistorySection.TRANSKRIP to stringResource(R.string.akademik_history_tab_transkrip),
        AcademicHistorySection.PRESENSI to stringResource(R.string.akademik_history_tab_presensi),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = eelmooScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
        item(key = "header") {
            EelmooPushedHeader(
                title = stringResource(R.string.akademik_history_title),
                eyebrow = stringResource(R.string.eyebrow_history),
                backContentDescription = stringResource(R.string.akademik_history_back_desc),
                onBack = onBack,
            )
        }
        item(key = "readonly") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
            ) {
                StatusPill(
                    text = stringResource(R.string.akademik_history_readonly),
                    tone = StatusTone.NEUTRAL,
                )
                Text(
                    text = stringResource(R.string.akademik_history_readonly_hint),
                    style = design.type.subhead,
                    color = colors.muted,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (!state.hasData) {
            item(key = "empty") {
                EelmooCard {
                    EmptyState(
                        title = stringResource(R.string.akademik_history_empty_title),
                        message = stringResource(R.string.akademik_history_empty_body),
                        actionLabel = stringResource(R.string.akademik_history_sync),
                        onAction = onSyncSiamik,
                    )
                }
            }
        } else {
            item(key = "summary") { AcademicSummaryCards(state.summary) }
            item(key = "sections") {
                EelmooSegmentedControl(
                    options = sections,
                    selected = section,
                    onSelect = { section = it },
                )
            }
            when (section) {
                AcademicHistorySection.KHS -> {
                    if (state.khs.isEmpty()) {
                        item(key = "khs-empty") { HistoryEmptyCard(R.string.akademik_history_no_khs, onSyncSiamik) }
                    } else {
                        items(state.khs, key = { "khs-${it.semester}" }) { semester ->
                            KhsCard(semester)
                        }
                    }
                }
                AcademicHistorySection.TRANSKRIP -> {
                    if (state.transcript.isEmpty()) {
                        item(key = "transcript-empty") {
                            HistoryEmptyCard(R.string.akademik_history_no_transcript, onSyncSiamik)
                        }
                    } else {
                        items(state.transcript, key = { "transcript-${it.key}" }) { row ->
                            TranscriptCard(row)
                        }
                    }
                }
                AcademicHistorySection.PRESENSI -> {
                    if (state.presensi.isEmpty()) {
                        item(key = "presensi-empty") {
                            HistoryEmptyCard(R.string.akademik_history_no_presensi, onSyncSiamik)
                        }
                    } else {
                        items(state.presensi, key = { "presensi-${it.key}" }) { row ->
                            PresensiCard(row)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AcademicSummaryCards(
    summary: AcademicSummaryUi,
    modifier: Modifier = Modifier,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    EelmooCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
        ) {
            SummaryMetric(
                label = stringResource(R.string.akademik_summary_ipk),
                value = summary.ipk,
                modifier = Modifier.weight(1f),
            )
            SummaryMetric(
                label = stringResource(R.string.akademik_summary_total_sks),
                value = summary.totalSks,
                modifier = Modifier.weight(1f),
            )
            SummaryMetric(
                label = stringResource(R.string.akademik_summary_attendance),
                value = summary.averageAttendance,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = stringResource(R.string.akademik_history_readonly_hint),
            style = design.type.subhead,
            color = colors.muted,
            modifier = Modifier.padding(top = design.spacing.tight),
        )
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String?,
    modifier: Modifier = Modifier,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    Column(modifier = modifier) {
        Text(
            text = label,
            style = design.type.subhead,
            color = colors.muted,
        )
        Text(
            text = value ?: "—",
            style = design.type.headline,
            color = colors.ink,
            modifier = Modifier.padding(top = design.spacing.hairline),
        )
    }
}

@Composable
private fun HistoryEmptyCard(titleRes: Int, onSyncSiamik: () -> Unit) {
    EelmooCard {
        EmptyState(
            title = stringResource(titleRes),
            actionLabel = stringResource(R.string.akademik_history_sync),
            onAction = onSyncSiamik,
        )
    }
}

@Composable
private fun KhsCard(semester: KhsSemesterUi) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    EelmooCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(design.spacing.row),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.akademik_history_semester, semester.semester),
                    style = design.type.headline,
                    color = colors.ink,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.akademik_history_ips, semester.ips ?: "—"),
                    style = design.type.calloutMedium,
                    color = colors.accentText,
                )
                Text(
                    text = stringResource(R.string.akademik_history_sks, semester.totalSks),
                    style = design.type.subhead,
                    color = colors.muted,
                )
            }
        }
        semester.rows.forEachIndexed { index, row ->
            if (index > 0) {
                HorizontalDivider(
                    color = colors.separator,
                    modifier = Modifier.padding(vertical = design.spacing.tight),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = design.spacing.tight),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(design.spacing.row),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = row.courseName, style = design.type.bodyMedium, color = colors.ink)
                    Text(
                        text = row.code ?: "—",
                        style = design.type.subhead,
                        color = colors.muted,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    StatusPill(text = row.grade ?: "—", tone = StatusTone.ACCENT)
                    Text(
                        text = stringResource(R.string.akademik_history_sks, row.sks ?: "—"),
                        style = design.type.subhead,
                        color = colors.muted,
                        modifier = Modifier.padding(top = design.spacing.micro),
                    )
                }
            }
        }
    }
}

@Composable
private fun TranscriptCard(row: TranscriptRowUi) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    EelmooCard {
        Text(text = row.courseName, style = design.type.headline, color = colors.ink)
        Text(
            text = stringResource(
                R.string.akademik_history_code_semester,
                row.code ?: "—",
                row.semester,
            ),
            style = design.type.subhead,
            color = colors.muted,
            modifier = Modifier.padding(top = design.spacing.micro),
        )
        Spacer(Modifier.height(design.spacing.tight))
        Text(
            text = stringResource(
                R.string.akademik_history_sks_grade,
                row.sks ?: "—",
                row.grade ?: "—",
            ),
            style = design.type.callout,
            color = colors.ink,
        )
        Text(
            text = stringResource(
                R.string.akademik_history_credit_weighted,
                row.credit ?: "—",
                row.weighted ?: "—",
            ),
            style = design.type.callout,
            color = colors.muted,
            modifier = Modifier.padding(top = design.spacing.micro),
        )
        row.note?.let { note ->
            Text(
                text = stringResource(R.string.akademik_history_note, note),
                style = design.type.subhead,
                color = colors.muted,
                modifier = Modifier.padding(top = design.spacing.tight),
            )
        }
    }
}

@Composable
private fun PresensiCard(row: PresensiRowUi) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    EelmooCard {
        Text(text = row.courseName, style = design.type.headline, color = colors.ink)
        Text(
            text = stringResource(
                R.string.akademik_history_presensi_code_sks,
                row.code ?: "—",
                row.sks ?: "—",
            ),
            style = design.type.subhead,
            color = colors.muted,
            modifier = Modifier.padding(top = design.spacing.micro),
        )
        Spacer(Modifier.height(design.spacing.tight))
        Text(
            text = stringResource(
                R.string.akademik_history_presensi_detail,
                row.className ?: "—",
                row.attendance ?: "—",
            ),
            style = design.type.calloutMedium,
            color = colors.ink,
        )
    }
}
