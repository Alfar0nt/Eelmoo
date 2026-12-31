package id.eelmoo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooHardShadow
import id.eelmoo.app.ui.theme.eelmooSurface

@Composable
fun EelmooCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues? = null,
    background: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val design = LocalEelmooDesign.current
    val shape = RoundedCornerShape(design.radius.card)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eelmooSurface(design, background ?: design.colors.surface, shape)
            .padding(contentPadding ?: PaddingValues(design.spacing.cardPadding)),
        content = content,
    )
}

@Composable
fun EelmooLargeTitle(
    title: String,
    eyebrow: String? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(
            top = design.spacing.row,
            bottom = design.spacing.micro,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(design.spacing.row),
    ) {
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
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = design.type.callout,
                    color = colors.muted,
                    modifier = Modifier.padding(top = design.spacing.hairline),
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
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.button)
    Button(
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
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accentFill,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.toggleOff,
            disabledContentColor = colors.muted,
        ),
        contentPadding = PaddingValues(
            horizontal = design.spacing.cardPadding,
            vertical = design.spacing.buttonVertical,
        ),
    ) {
        Text(
            text = if (design.isNeo) text.uppercase(java.util.Locale.ROOT) else text,
            style = design.type.calloutMedium,
        )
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
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.button)
    Button(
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
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.elevated,
            contentColor = if (design.isNeo) colors.ink else colors.accentText,
            disabledContainerColor = colors.elevated,
            disabledContentColor = colors.muted,
        ),
        contentPadding = PaddingValues(
            horizontal = design.spacing.cardPadding,
            vertical = design.spacing.buttonVertical,
        ),
    ) {
        Text(
            text = if (design.isNeo) text.uppercase(java.util.Locale.ROOT) else text,
            style = design.type.calloutMedium,
        )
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
    val design = LocalEelmooDesign.current
    val colors = design.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = design.spacing.tight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(design.spacing.row),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = design.type.bodyMedium, color = colors.ink)
            if (hint != null) {
                Text(
                    text = hint,
                    style = design.type.subhead,
                    color = colors.muted,
                    modifier = Modifier.padding(top = design.spacing.hairline),
                )
            }
        }
        if (design.isNeo) {
            NeoSwitch(checked = checked, enabled = enabled)
        } else {
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.knob,
                    checkedTrackColor = colors.accentFill,
                    checkedBorderColor = colors.accentFill,
                    uncheckedThumbColor = colors.knob,
                    uncheckedTrackColor = colors.toggleOff,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        }
    }
}

@Composable
private fun NeoSwitch(checked: Boolean, enabled: Boolean) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.segment)
    val track = if (checked) colors.segmentActive else colors.toggleOff
    val thumb = if (checked) colors.onAccent else colors.knob
    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.5f)
            .width(52.dp)
            .height(28.dp)
            .clip(shape)
            .background(track, shape)
            .border(design.border.width, design.border.color, shape)
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(thumb, RoundedCornerShape(1.dp)),
        )
    }
}
