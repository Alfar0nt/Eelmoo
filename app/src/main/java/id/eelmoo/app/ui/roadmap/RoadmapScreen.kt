package id.eelmoo.app.ui.roadmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooScreenPadding

@Composable
fun RoadmapRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: RoadmapViewModel = viewModel(factory = RoadmapViewModel.factory(container)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RoadmapScreen(
        state = state,
        onBack = onBack,
        onOpenProfile = onOpenProfile,
        onRefresh = viewModel::refresh,
    )
}

@Composable
fun RoadmapScreen(
    state: RoadmapUiState,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onRefresh: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = eelmooScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EelmooIconButton(
                    icon = EelmooIcon.BACK,
                    contentDescription = stringResource(R.string.roadmap_back_desc),
                    tint = colors.accentText,
                    onClick = onBack,
                )
                EelmooLargeTitle(
                    title = stringResource(R.string.roadmap_title),
                    eyebrow = stringResource(R.string.eyebrow_roadmap),
                    subtitle = state.prodi.takeIf { it.isNotBlank() },
                    modifier = Modifier.weight(1f),
                    trailing = {
                        EelmooIconButton(
                            icon = EelmooIcon.REFRESH,
                            contentDescription = stringResource(R.string.roadmap_refresh),
                            tint = colors.accentText,
                            onClick = onRefresh,
                            enabled = !state.isRefreshing,
                        )
                    },
                )
            }
        }
        state.error?.let { error ->
            item(key = "error") {
                EelmooCard {
                    Text(text = error, style = design.type.callout, color = colors.errorInk)
                }
            }
        }
        if (state.noProdi) {
            item(key = "no_prodi") {
                EelmooCard {
                    EmptyState(
                        title = stringResource(R.string.roadmap_profile_hint),
                        actionLabel = stringResource(R.string.roadmap_profile_action),
                        onAction = onOpenProfile,
                    )
                }
            }
        } else if (state.unavailable) {
            item(key = "unavailable") {
                EelmooCard {
                    EmptyState(
                        title = stringResource(R.string.roadmap_unavailable),
                        actionLabel = stringResource(R.string.roadmap_refresh),
                        onAction = onRefresh,
                    )
                }
            }
        } else {
            items(
                items = state.milestones,
                key = { "${it.type}-${it.semesterRange}-${it.summary}" },
            ) { milestone ->
                EelmooCard {
                    Text(
                        text = milestone.type,
                        style = design.type.headline,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(R.string.roadmap_semester_range, milestone.semesterRange),
                        style = design.type.subhead,
                        color = colors.accentText,
                        modifier = Modifier.padding(top = design.spacing.micro),
                    )
                    Text(
                        text = milestone.summary,
                        style = design.type.callout,
                        color = colors.muted,
                        modifier = Modifier.padding(top = design.spacing.micro),
                    )
                }
            }
        }
        if (!state.noProdi && !state.unavailable) {
            item(key = "refresh") {
                EelmooSecondaryButton(
                    text = stringResource(R.string.roadmap_refresh),
                    onClick = onRefresh,
                    enabled = !state.isRefreshing,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
