package id.eelmoo.app.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Direction B layout tokens from design/eelmoo-ui-b/tokens.md. */
object EelmooSpacing {
    val screen: Dp = 20.dp
    val section: Dp = 24.dp
    val contentGap: Dp = 14.dp
    val cardPadding: Dp = 18.dp
    val row: Dp = 12.dp
    val tight: Dp = 8.dp
    val micro: Dp = 4.dp
    val hairline: Dp = 2.dp
    val buttonVertical: Dp = 10.dp
    val top: Dp = 8.dp
    val bottom: Dp = 28.dp
}

object EelmooRadius {
    val card: Dp = 20.dp
    val modal: Dp = 28.dp
    val button: Dp = 14.dp
    val segment: Dp = 12.dp
    val segmentThumb: Dp = 9.dp
    val pill: Dp = 50.dp
}

object EelmooSize {
    val touch: Dp = 48.dp
    val icon: Dp = 24.dp
    val offlineDot: Dp = 6.dp
    val avatar: Dp = 36.dp
    val bottomBar: Dp = 64.dp
}

fun eelmooScreenPadding(bottom: Dp = EelmooSpacing.bottom): PaddingValues =
    PaddingValues(
        start = EelmooSpacing.screen,
        end = EelmooSpacing.screen,
        top = EelmooSpacing.top,
        bottom = bottom,
    )
