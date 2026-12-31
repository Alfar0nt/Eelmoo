package id.eelmoo.app.ui.announcements

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.eelmoo.app.R
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign

@Composable
fun AnnouncementDialog(
    announcement: AnnouncementEntity,
    onStartNewSemester: () -> Unit,
    onLater: () -> Unit,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    AlertDialog(
        onDismissRequest = onLater,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(text = announcement.title, style = EelmooType.title)
        },
        text = {
            Text(text = announcement.body, style = EelmooType.callout, color = colors.muted)
        },
        confirmButton = {
            TextButton(onClick = onStartNewSemester, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.announcement_start_semester),
                    style = EelmooType.calloutMedium,
                    color = colors.accent,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onLater, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.announcement_later),
                    style = EelmooType.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}

@Composable
fun AnnouncementDetailDialog(
    announcement: AnnouncementEntity,
    onDismiss: () -> Unit,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(text = announcement.title, style = EelmooType.title)
        },
        text = {
            Text(text = announcement.body, style = EelmooType.callout, color = colors.muted)
        },
        confirmButton = {
            TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.common_close),
                    style = EelmooType.calloutMedium,
                    color = colors.accent,
                )
            }
        },
    )
}

@Composable
fun AnnouncementBanner(
    announcement: AnnouncementEntity,
    onStartNewSemester: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalEelmooDesign.current; val colors = design.colors
    EelmooCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = announcement.title, style = EelmooType.headline, color = colors.ink)
                Spacer(Modifier.height(EelmooSpacing.micro))
                Text(text = announcement.body, style = EelmooType.subhead, color = colors.muted)
            }
        }
        Spacer(Modifier.height(EelmooSpacing.buttonVertical))
        EelmooPrimaryButton(
            text = stringResource(R.string.announcement_start_semester),
            onClick = onStartNewSemester,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
