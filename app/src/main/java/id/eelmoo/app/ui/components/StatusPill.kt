package id.eelmoo.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.NoShadow
import id.eelmoo.app.ui.theme.eelmooSurface
import java.util.Locale

enum class StatusTone { ACCENT, SUCCESS, ERROR, NEUTRAL }

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: StatusTone = StatusTone.ACCENT,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val background: androidx.compose.ui.graphics.Color
    val foreground: androidx.compose.ui.graphics.Color
    if (design.isNeo) {
        when (tone) {
            StatusTone.ACCENT -> {
                background = colors.accentSurface
                foreground = colors.accentInk
            }
            StatusTone.SUCCESS -> {
                background = colors.success
                foreground = colors.onStatus
            }
            StatusTone.ERROR -> {
                background = colors.error
                foreground = colors.onStatus
            }
            StatusTone.NEUTRAL -> {
                background = colors.elevated
                foreground = colors.muted
            }
        }
    } else {
        background = when (tone) {
            StatusTone.ACCENT -> colors.accentSurface
            StatusTone.SUCCESS -> colors.success.copy(alpha = 0.16f)
            StatusTone.ERROR -> colors.error.copy(alpha = 0.16f)
            StatusTone.NEUTRAL -> colors.elevated
        }
        foreground = when (tone) {
            StatusTone.ACCENT -> colors.accentInk
            StatusTone.SUCCESS -> colors.success
            StatusTone.ERROR -> colors.error
            StatusTone.NEUTRAL -> colors.muted
        }
    }
    val shape = RoundedCornerShape(design.radius.pill)
    Text(
        text = if (design.isNeo) text.uppercase(Locale.ROOT) else text,
        style = design.type.micro,
        color = foreground,
        modifier = modifier
            .eelmooSurface(
                design = design,
                background = background,
                shape = shape,
                border = design.border,
                shadow = NoShadow,
            )
            .padding(horizontal = design.spacing.tight, vertical = design.spacing.micro),
    )
}
