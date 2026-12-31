package id.eelmoo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooHardShadow

@Composable
fun EelmooPushedHeader(
    title: String,
    backContentDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
    ) {
        EelmooIconButton(
            icon = EelmooIcon.BACK,
            contentDescription = backContentDescription,
            tint = if (design.isNeo) colors.ink else colors.accentText,
            onClick = onBack,
        )
        Column(modifier = Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(
                    text = if (design.isNeo) eyebrow.uppercase(java.util.Locale.ROOT) else eyebrow,
                    style = design.type.micro,
                    color = colors.accentText,
                    modifier = Modifier.padding(bottom = design.spacing.micro),
                )
            }
            Text(
                text = if (design.isNeo) title.uppercase(java.util.Locale.ROOT) else title,
                style = design.type.largeTitle,
                color = colors.ink,
            )
        }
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
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val contentColor = color ?: if (design.isNeo) colors.ink else colors.accentText
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = contentColor,
            disabledContentColor = colors.muted,
        ),
    ) {
        Text(text = text, style = design.type.calloutMedium)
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
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.segment)
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .eelmooHardShadow(design, shape = shape)
            .defaultMinSize(minHeight = height),
        enabled = enabled,
        shape = shape,
        border = if (design.border.width > 0.dp) {
            BorderStroke(design.border.width, design.border.color)
        } else {
            null
        },
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
    ) {
        Text(text = text, style = design.type.calloutMedium)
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
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.segment)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label, style = design.type.subhead) },
        modifier = modifier.eelmooHardShadow(design, shape = shape),
        enabled = enabled,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        isError = isError,
        shape = shape,
        textStyle = design.type.body,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            disabledTextColor = colors.muted,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            disabledContainerColor = colors.surface,
            cursorColor = colors.accentText,
            focusedBorderColor = if (design.isNeo) colors.separator else colors.accentText,
            unfocusedBorderColor = colors.separator,
            disabledBorderColor = colors.separator,
            errorBorderColor = colors.error,
            focusedLabelColor = if (design.isNeo) colors.ink else colors.accentText,
            unfocusedLabelColor = colors.muted,
            disabledLabelColor = colors.muted,
            errorLabelColor = colors.errorInk,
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
    val design = LocalEelmooDesign.current
    val colors = design.colors
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.eelmooHardShadow(
            design = design,
            shape = RoundedCornerShape(design.radius.modal),
        ),
        shape = RoundedCornerShape(design.radius.modal),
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
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val outerShape = RoundedCornerShape(design.radius.segment)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .eelmooHardShadow(design, shape = outerShape)
            .background(colors.segmentBg, outerShape)
            .then(
                if (design.border.width > 0.dp) {
                    Modifier.border(design.border.width, design.border.color, outerShape)
                } else {
                    Modifier
                },
            )
            .padding(design.spacing.micro),
        horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(EelmooSize.touch)
                    .clip(RoundedCornerShape(design.radius.segmentThumb))
                    .background(if (active) colors.segmentActive else Color.Transparent)
                    .selectable(
                        selected = active,
                        role = role,
                        onClick = { onSelect(value) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (design.isNeo) label.uppercase(java.util.Locale.ROOT) else label,
                    style = if (active) design.type.calloutMedium else design.type.callout,
                    color = if (active) {
                        if (design.isNeo) colors.onAccent else colors.ink
                    } else {
                        colors.muted
                    },
                )
            }
        }
    }
}
