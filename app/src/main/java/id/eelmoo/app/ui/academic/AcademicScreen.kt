package id.eelmoo.app.ui.academic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import id.eelmoo.app.ui.components.ProfileAvatarButton
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooScreenPadding

@Composable
fun AcademicRoute(
    container: AppContainer,
    onOpenProfile: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onStartNewSemester: () -> Unit,
    onOpenArchive: () -> Unit,
    onImportKrs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: AcademicViewModel = viewModel(factory = AcademicViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AcademicScreen(
        state = state,
        onOpenProfile = onOpenProfile,
        onOpenRoadmap = onOpenRoadmap,
        onStartNewSemester = onStartNewSemester,
        onOpenArchive = onOpenArchive,
        onImportKrs = onImportKrs,
        onOpenSettings = onOpenSettings,
        onOpenHistory = onOpenHistory,
    )
}

@Composable
fun AcademicScreen(
    state: AcademicUiState,
    onOpenProfile: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onStartNewSemester: () -> Unit,
    onOpenArchive: () -> Unit,
    onImportKrs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = eelmooScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(EelmooSpacing.contentGap),
    ) {
        item(key = "header") {
            EelmooLargeTitle(
                title = stringResource(R.string.akademik_title),
                trailing = {
                    ProfileAvatarButton(
                        name = state.profile?.nama.orEmpty(),
                        onClick = onOpenProfile,
                    )
                },
            )
        }
        if (state.siamikHistory.hasData) {
            item(key = "history_summary_header") {
                SectionHeader(title = stringResource(R.string.akademik_summary_title))
            }
            item(key = "history_summary") {
                AcademicSummaryCards(state.siamikHistory.summary)
            }
        }
        item(key = "history_entry") {
            EelmooCard {
                Text(
                    text = stringResource(R.string.akademik_history_title),
                    style = EelmooType.headline,
                    color = colors.ink,
                )
                Text(
                    text = stringResource(R.string.akademik_history_entry_hint),
                    style = EelmooType.subhead,
                    color = colors.muted,
                    modifier = Modifier.padding(top = EelmooSpacing.micro),
                )
                Spacer(Modifier.height(EelmooSpacing.buttonVertical))
                EelmooSecondaryButton(
                    text = stringResource(R.string.akademik_history_open),
                    onClick = onOpenHistory,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "roadmap") {
            EelmooCard {
                Text(
                    text = stringResource(R.string.akademik_roadmap),
                    style = EelmooType.headline,
                    color = colors.ink,
                )
                Text(
                    text = stringResource(R.string.akademik_roadmap_hint),
                    style = EelmooType.subhead,
                    color = colors.muted,
                    modifier = Modifier.padding(top = EelmooSpacing.micro),
                )
                Spacer(Modifier.height(EelmooSpacing.buttonVertical))
                EelmooSecondaryButton(
                    text = stringResource(R.string.akademik_roadmap),
                    onClick = onOpenRoadmap,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "active_header") {
            SectionHeader(title = stringResource(R.string.akademik_active_semester))
        }
        item(key = "active") {
            EelmooCard {
                val active = state.activeSemester
                if (active == null) {
                    Text(
                        text = stringResource(R.string.akademik_semester_missing),
                        style = EelmooType.callout,
                        color = colors.muted,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.akademik_semester_number, active.number),
                        style = EelmooType.headline,
                        color = colors.ink,
                    )
                    Text(
                        text = "${active.academicYear} · ${active.term.label}",
                        style = EelmooType.callout,
                        color = colors.muted,
                        modifier = Modifier.padding(top = EelmooSpacing.micro),
                    )
                }
                Spacer(Modifier.height(EelmooSpacing.row))
                EelmooPrimaryButton(
                    text = stringResource(R.string.akademik_start_new),
                    onClick = onStartNewSemester,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(EelmooSpacing.tight)) {
                EelmooSecondaryButton(
                    text = stringResource(R.string.akademik_archive),
                    onClick = onOpenArchive,
                    modifier = Modifier.fillMaxWidth(),
                )
                EelmooSecondaryButton(
                    text = stringResource(R.string.akademik_import_krs),
                    onClick = onImportKrs,
                    modifier = Modifier.fillMaxWidth(),
                )
                EelmooSecondaryButton(
                    text = stringResource(R.string.akademik_settings),
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
