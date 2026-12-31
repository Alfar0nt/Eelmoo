package id.eelmoo.app.ui.krs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import id.eelmoo.app.R
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import kotlin.math.roundToInt

@Composable
fun KrsPairingDialog(
    suggestions: List<PairingSuggestionUi>,
    onConfirm: (Set<Long>) -> Unit,
    onSkip: () -> Unit,
) {
    if (suggestions.isEmpty()) return
    val design = LocalEelmooDesign.current
    val colors = design.colors
    var selected by remember(suggestions) { mutableStateOf(suggestions.map { it.courseId }.toSet()) }
    AlertDialog(
        onDismissRequest = onSkip,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = {
            Text(text = stringResource(R.string.krs_pairing_title), style = design.type.title)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(design.spacing.buttonVertical),
            ) {
                Text(
                    text = stringResource(R.string.krs_pairing_body),
                    style = design.type.callout,
                    color = colors.muted,
                )
                suggestions.forEach { suggestion ->
                    val checked = suggestion.courseId in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checked,
                                role = Role.Checkbox,
                                onValueChange = { value ->
                                    selected = if (value) selected + suggestion.courseId else selected - suggestion.courseId
                                },
                            )
                            .padding(vertical = design.spacing.micro),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.accentFill,
                                checkmarkColor = colors.onAccent,
                                uncheckedColor = colors.check,
                            ),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.krs_pairing_local, suggestion.courseName),
                                style = design.type.bodyMedium,
                                color = colors.ink,
                            )
                            Text(
                                text = stringResource(R.string.krs_pairing_remote, suggestion.ilmu2Title),
                                style = design.type.subhead,
                                color = colors.muted,
                            )
                            Text(
                                text = stringResource(
                                    R.string.krs_pairing_confidence,
                                    (suggestion.confidence * 100).roundToInt(),
                                ),
                                style = design.type.micro,
                                color = colors.accentInk,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected) },
                enabled = selected.isNotEmpty(),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = stringResource(R.string.krs_pairing_confirm),
                    style = design.type.calloutMedium,
                    color = if (selected.isNotEmpty()) colors.accent else colors.muted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip, shape = MaterialTheme.shapes.small) {
                Text(
                    text = stringResource(R.string.krs_pairing_skip),
                    style = design.type.calloutMedium,
                    color = colors.muted,
                )
            }
        },
    )
}
