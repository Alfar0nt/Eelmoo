package id.eelmoo.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import id.eelmoo.app.ui.theme.LocalEelmooDesign

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = design.spacing.row),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(design.spacing.tight),
    ) {
        Text(
            text = title,
            style = design.type.bodyMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        if (message != null) {
            Text(
                text = message,
                style = design.type.subhead,
                color = colors.muted,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            EelmooSecondaryButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.padding(top = design.spacing.tight),
            )
        }
    }
}
