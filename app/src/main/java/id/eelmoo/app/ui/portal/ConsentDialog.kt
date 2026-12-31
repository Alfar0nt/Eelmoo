package id.eelmoo.app.ui.portal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.eelmoo.app.R
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign

@Composable
fun ConsentDialog(
    neverAgain: Boolean,
    onNeverAgainChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onAccept: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(text = stringResource(R.string.settings_consent_title), style = design.type.title)
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.settings_consent_body),
                    style = design.type.body,
                    color = colors.muted,
                )
                Row(
                    modifier = Modifier
                        .toggleable(
                            value = neverAgain,
                            role = Role.Checkbox,
                            onValueChange = onNeverAgainChange,
                        )
                        .padding(top = design.spacing.row),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = neverAgain,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accentFill,
                            checkmarkColor = colors.onAccent,
                            uncheckedColor = colors.check,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.settings_consent_never_again),
                        style = design.type.callout,
                        color = colors.ink,
                        modifier = Modifier.padding(start = design.spacing.tight),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.settings_consent_accept),
                    style = design.type.calloutMedium,
                    color = if (design.isNeo) colors.ink else colors.accentInk,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    style = design.type.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}
