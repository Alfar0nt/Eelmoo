package id.eelmoo.app.ui.updates

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import id.eelmoo.app.R
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign

@Composable
fun UpdateDialog(
    state: UpdateUiState,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
) {
    if (!state.visible) return
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val blocking = state.isBlocking
    AlertDialog(
        onDismissRequest = { if (!blocking) onDismiss() },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(
                text = stringResource(
                    if (blocking) R.string.update_blocking_title else R.string.update_optional_title,
                ),
                style = EelmooType.title,
            )
        },
        text = {
            Text(
                text = stringResource(
                    if (blocking) R.string.update_blocking_body else R.string.update_optional_body,
                    state.versionName.orEmpty(),
                    state.changelogId.orEmpty(),
                ),
                style = EelmooType.callout,
                color = colors.muted,
            )
        },
        confirmButton = {
            TextButton(onClick = onOpen, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.update_open),
                    style = EelmooType.calloutMedium,
                    color = colors.accent,
                )
            }
        },
        dismissButton = if (blocking) {
            null
        } else {
            {
                TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = stringResource(R.string.common_cancel),
                        style = EelmooType.calloutMedium,
                        color = colors.muted,
                    )
                }
            }
        },
    )
}
