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
import androidx.compose.ui.unit.dp
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalEelmooColors.current
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = EelmooSpacing.row),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EelmooSpacing.tight),
    ) {
        Text(
            text = title,
            style = EelmooType.bodyMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        if (message != null) {
            Text(
                text = message,
                style = EelmooType.subhead,
                color = colors.muted,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            EelmooSecondaryButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.padding(top = EelmooSpacing.tight),
            )
        }
    }
}
