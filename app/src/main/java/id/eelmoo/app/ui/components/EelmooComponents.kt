package id.eelmoo.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.eelmoo.app.ui.theme.EelmooRadius
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors

@Composable
fun EelmooCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(EelmooSpacing.cardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(EelmooRadius.card),
        color = LocalEelmooColors.current.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun EelmooLargeTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = LocalEelmooColors.current
    Row(
        modifier = modifier.fillMaxWidth().padding(top = EelmooSpacing.row, bottom = EelmooSpacing.micro),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.row),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = EelmooType.largeTitle, color = colors.ink)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = EelmooType.callout,
                    color = colors.muted,
                    modifier = Modifier.padding(top = EelmooSpacing.hairline),
                )
            }
        }
        trailing()
    }
}

@Composable
fun EelmooPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = EelmooSize.touch,
) {
    val colors = LocalEelmooColors.current
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = height),
        enabled = enabled,
        shape = RoundedCornerShape(EelmooRadius.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accentFill,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.toggleOff,
            disabledContentColor = colors.muted,
        ),
        contentPadding = PaddingValues(horizontal = EelmooSpacing.cardPadding, vertical = EelmooSpacing.buttonVertical),
    ) {
        Text(text = text, style = EelmooType.calloutMedium)
    }
}

@Composable
fun EelmooSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = EelmooSize.touch,
) {
    val colors = LocalEelmooColors.current
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = height),
        enabled = enabled,
        shape = RoundedCornerShape(EelmooRadius.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.elevated,
            contentColor = colors.accent,
            disabledContainerColor = colors.elevated,
            disabledContentColor = colors.muted,
        ),
        contentPadding = PaddingValues(horizontal = EelmooSpacing.cardPadding, vertical = EelmooSpacing.buttonVertical),
    ) {
        Text(text = text, style = EelmooType.calloutMedium)
    }
}

@Composable
fun EelmooSwitchRow(
    title: String,
    hint: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalEelmooColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = EelmooSpacing.tight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.row),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = EelmooType.bodyMedium, color = colors.ink)
            if (hint != null) {
                Text(
                    text = hint,
                    style = EelmooType.subhead,
                    color = colors.muted,
                    modifier = Modifier.padding(top = EelmooSpacing.hairline),
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.knob,
                checkedTrackColor = colors.accent,
                checkedBorderColor = colors.accent,
                uncheckedThumbColor = colors.knob,
                uncheckedTrackColor = colors.toggleOff,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
