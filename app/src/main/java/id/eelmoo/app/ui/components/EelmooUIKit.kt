package id.eelmoo.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import id.eelmoo.app.ui.theme.EelmooRadius
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors

@Composable
fun EelmooPushedHeader(
    title: String,
    backContentDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    val colors = LocalEelmooColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.micro),
    ) {
        EelmooIconButton(
            icon = EelmooIcon.BACK,
            contentDescription = backContentDescription,
            tint = colors.accent,
            onClick = onBack,
        )
        Text(
            text = title,
            style = EelmooType.largeTitle,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
fun EelmooTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color? = null,
) {
    val colors = LocalEelmooColors.current
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = color ?: colors.accent,
            disabledContentColor = colors.muted,
        ),
    ) {
        Text(text = text, style = EelmooType.calloutMedium)
    }
}

@Composable
fun EelmooSelectButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = EelmooSize.touch,
) {
    val colors = LocalEelmooColors.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = height),
        enabled = enabled,
        shape = RoundedCornerShape(EelmooRadius.segment),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
    ) {
        Text(text = text, style = EelmooType.calloutMedium)
    }
}

@Composable
fun EelmooTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    isError: Boolean = false,
) {
    val colors = LocalEelmooColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label, style = EelmooType.subhead) },
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        isError = isError,
        shape = RoundedCornerShape(EelmooRadius.segment),
        textStyle = EelmooType.body,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            disabledTextColor = colors.muted,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            disabledContainerColor = colors.surface,
            cursorColor = colors.accent,
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.separator,
            disabledBorderColor = colors.separator,
            errorBorderColor = colors.error,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.muted,
            disabledLabelColor = colors.muted,
            errorLabelColor = colors.error,
        ),
    )
}

@Composable
fun EelmooDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val colors = LocalEelmooColors.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(EelmooRadius.modal),
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}

@Composable
fun <T> EelmooSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Tab,
) {
    val colors = LocalEelmooColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.segmentBg, RoundedCornerShape(EelmooRadius.segment))
            .padding(EelmooSpacing.micro),
        horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.micro),
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(EelmooSize.touch)
                    .clip(RoundedCornerShape(EelmooRadius.segmentThumb))
                    .background(if (active) colors.segmentActive else Color.Transparent)
                    .selectable(
                        selected = active,
                        role = role,
                        onClick = { onSelect(value) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = if (active) EelmooType.calloutMedium else EelmooType.callout,
                    color = if (active) colors.ink else colors.muted,
                )
            }
        }
    }
}
