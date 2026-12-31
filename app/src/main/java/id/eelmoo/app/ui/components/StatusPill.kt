package id.eelmoo.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.eelmoo.app.ui.theme.EelmooRadius
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors

enum class StatusTone { ACCENT, SUCCESS, ERROR, NEUTRAL }

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: StatusTone = StatusTone.ACCENT,
) {
    val colors = LocalEelmooColors.current
    val background = when (tone) {
        StatusTone.ACCENT -> colors.accentSurface
        StatusTone.SUCCESS -> colors.success.copy(alpha = 0.16f)
        StatusTone.ERROR -> colors.error.copy(alpha = 0.16f)
        StatusTone.NEUTRAL -> colors.elevated
    }
    val foreground = when (tone) {
        StatusTone.ACCENT -> colors.accentInk
        StatusTone.SUCCESS -> colors.success
        StatusTone.ERROR -> colors.error
        StatusTone.NEUTRAL -> colors.muted
    }
    Text(
        text = text,
        style = EelmooType.micro,
        color = foreground,
        modifier = modifier
            .background(background, RoundedCornerShape(EelmooRadius.pill))
            .padding(horizontal = EelmooSpacing.tight, vertical = EelmooSpacing.micro),
    )
}
