package id.eelmoo.app.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.eelmoo.app.domain.model.VisualStyle

data class EelmooBorder(
    val width: Dp,
    val color: Color,
)

data class EelmooShadow(
    val x: Dp,
    val y: Dp,
    val color: Color,
)

data class EelmooTypeTokens(
    val largeTitle: TextStyle,
    val bigTime: TextStyle,
    val title: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val bodyMedium: TextStyle,
    val callout: TextStyle,
    val calloutMedium: TextStyle,
    val subhead: TextStyle,
    val subheadMedium: TextStyle,
    val micro: TextStyle,
)

data class EelmooSpacingTokens(
    val screen: Dp,
    val section: Dp,
    val contentGap: Dp,
    val cardPadding: Dp,
    val row: Dp,
    val tight: Dp,
    val micro: Dp,
    val hairline: Dp,
    val buttonVertical: Dp,
    val top: Dp,
    val bottom: Dp,
)

data class EelmooRadiusTokens(
    val card: Dp,
    val modal: Dp,
    val button: Dp,
    val segment: Dp,
    val segmentThumb: Dp,
    val pill: Dp,
)

data class EelmooDesignTokens(
    val style: VisualStyle,
    val colors: EelmooColors,
    val type: EelmooTypeTokens,
    val spacing: EelmooSpacingTokens,
    val radius: EelmooRadiusTokens,
    val border: EelmooBorder,
    val shadow: EelmooShadow,
) {
    val isNeo: Boolean get() = style == VisualStyle.NEO_BRUTALISM
    val isDark: Boolean get() = colors.background.luminance() < 0.5f

    fun screenPadding(bottom: Dp = spacing.bottom): PaddingValues = PaddingValues(
        start = spacing.screen,
        end = spacing.screen,
        top = spacing.top,
        bottom = bottom,
    )
}

val AppleTypeTokens = EelmooTypeTokens(
    largeTitle = EelmooType.largeTitle,
    bigTime = EelmooType.bigTime,
    title = EelmooType.title,
    headline = EelmooType.headline,
    body = EelmooType.body,
    bodyMedium = EelmooType.bodyMedium,
    callout = EelmooType.callout,
    calloutMedium = EelmooType.calloutMedium,
    subhead = EelmooType.subhead,
    subheadMedium = EelmooType.subheadMedium,
    micro = EelmooType.micro,
)

val AppleSpacingTokens = EelmooSpacingTokens(
    screen = EelmooSpacing.screen,
    section = EelmooSpacing.section,
    contentGap = EelmooSpacing.contentGap,
    cardPadding = EelmooSpacing.cardPadding,
    row = EelmooSpacing.row,
    tight = EelmooSpacing.tight,
    micro = EelmooSpacing.micro,
    hairline = EelmooSpacing.hairline,
    buttonVertical = EelmooSpacing.buttonVertical,
    top = EelmooSpacing.top,
    bottom = EelmooSpacing.bottom,
)

val AppleRadiusTokens = EelmooRadiusTokens(
    card = EelmooRadius.card,
    modal = EelmooRadius.modal,
    button = EelmooRadius.button,
    segment = EelmooRadius.segment,
    segmentThumb = EelmooRadius.segmentThumb,
    pill = EelmooRadius.pill,
)

val NoBorder = EelmooBorder(0.dp, Color.Transparent)
val NoShadow = EelmooShadow(0.dp, 0.dp, Color.Transparent)

val LocalEelmooDesign = staticCompositionLocalOf { EelmooDesigns.AppleDark }

/**
 * Hard offset shadow drawn behind the surface. Unlike Modifier.shadow this has no
 * blur, which is the Neo-Brutalism contract.
 */
fun Modifier.eelmooHardShadow(
    design: EelmooDesignTokens,
    shadow: EelmooShadow = design.shadow,
    shape: Shape,
): Modifier {
    if (shadow.x == 0.dp && shadow.y == 0.dp) return this
    return drawBehind {
        val outline = shape.createOutline(Size(size.width, size.height), layoutDirection, this)
        translate(left = shadow.x.toPx(), top = shadow.y.toPx()) {
            drawOutline(outline, color = shadow.color)
        }
    }
}

/** Background, optional neo border, and hard offset shadow in one reusable modifier. */
fun Modifier.eelmooSurface(
    design: EelmooDesignTokens,
    background: Color,
    shape: Shape,
    border: EelmooBorder = design.border,
    shadow: EelmooShadow = design.shadow,
): Modifier = this
    .eelmooHardShadow(design, shadow, shape)
    .background(background, shape)
    .then(
        if (border.width > 0.dp) Modifier.border(border.width, border.color, shape) else Modifier,
    )
