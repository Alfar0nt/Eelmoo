package id.eelmoo.app.ui.portal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.eelmoo.app.R
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors

@Composable
fun ConsentDialog(
    neverAgain: Boolean,
    onNeverAgainChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onAccept: () -> Unit,
) {
    val colors = LocalEelmooColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.settings_consent_title), style = EelmooType.title)
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.settings_consent_body),
                    style = EelmooType.body,
                    color = colors.muted,
                )
                Row(
                    modifier = Modifier
                        .toggleable(
                            value = neverAgain,
                            role = Role.Checkbox,
                            onValueChange = onNeverAgainChange,
                        )
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = neverAgain, onCheckedChange = null)
                    Text(
                        text = stringResource(R.string.settings_consent_never_again),
                        style = EelmooType.callout,
                        color = colors.ink,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept) {
                Text(
                    text = stringResource(R.string.settings_consent_accept),
                    style = EelmooType.calloutMedium,
                    color = colors.accent,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    style = EelmooType.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}
