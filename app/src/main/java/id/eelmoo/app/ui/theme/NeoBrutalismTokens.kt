package id.eelmoo.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.eelmoo.app.domain.model.VisualStyle

val NeoLightEelmooColors = EelmooColors(
    background = Color(0xFFF4F4F0),
    surface = Color(0xFFFFFFFF),
    elevated = Color(0xFFFFFFFF),
    separator = Color(0xFF0D0D0D),
    ink = Color(0xFF0D0D0D),
    muted = Color(0xFF3D3D38),
    accent = Color(0xFFD9FF00),
    accentText = Color(0xFF0D0D0D),
    accentFill = Color(0xFFD9FF00),
    onAccent = Color(0xFF0D0D0D),
    accentSurface = Color(0xFFD9FF00),
    accentInk = Color(0xFF0D0D0D),
    success = Color(0xFF00D066),
    error = Color(0xFFFF5A1F),
    check = Color(0xFF0D0D0D),
    toggleOff = Color(0xFFEAEAE2),
    knob = Color(0xFF0D0D0D),
    navLine = Color(0xFF0D0D0D),
    homeIndicator = Color(0xFF0D0D0D),
    segmentBg = Color(0xFFEAEAE2),
    segmentActive = Color(0xFFD9FF00),
    onStatus = Color(0xFF0D0D0D),
    errorInk = Color(0xFF8A2A00),
)

val NeoDarkEelmooColors = EelmooColors(
    background = Color(0xFF16171A),
    surface = Color(0xFF1F2126),
    elevated = Color(0xFF1A1C20),
    separator = Color(0xFF4A4E58),
    ink = Color(0xFFE4E6EB),
    muted = Color(0xFF9CA3AF),
    accent = Color(0xFFB8CC52),
    accentText = Color(0xFFD9E88A),
    accentFill = Color(0xFFB8CC52),
    onAccent = Color(0xFF16171A),
    accentSurface = Color(0xFF2F3418),
    accentInk = Color(0xFFD9E88A),
    success = Color(0xFF4EAD7B),
    error = Color(0xFFD97757),
    check = Color(0xFFE4E6EB),
    toggleOff = Color(0xFF4A4E58),
    knob = Color(0xFFE4E6EB),
    navLine = Color(0xFF4A4E58),
    homeIndicator = Color(0xFF4A4E58),
    segmentBg = Color(0xFF1F2126),
    segmentActive = Color(0xFFB8CC52),
    onStatus = Color(0xFF16171A),
    errorInk = Color(0xFFF08A6A),
)

val NeoTypeTokens = EelmooTypeTokens(
    largeTitle = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.5).sp,
    ),
    bigTime = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.8).sp,
    ),
    title = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    headline = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    body = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    callout = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    calloutMedium = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    subhead = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    subheadMedium = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    micro = TextStyle(
        fontFamily = SpaceMono,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
)

val NeoSpacingTokens = EelmooSpacingTokens(
    screen = 16.dp,
    section = 24.dp,
    contentGap = 16.dp,
    cardPadding = 16.dp,
    row = 12.dp,
    tight = 8.dp,
    micro = 4.dp,
    hairline = 2.dp,
    buttonVertical = 12.dp,
    top = 8.dp,
    bottom = 28.dp,
)

val NeoRadiusTokens = EelmooRadiusTokens(
    card = 0.dp,
    modal = 0.dp,
    button = 0.dp,
    segment = 2.dp,
    segmentThumb = 0.dp,
    pill = 2.dp,
)

val NeoBorder = EelmooBorder(2.dp, NeoLightEelmooColors.separator)
val NeoShadow = EelmooShadow(4.dp, 4.dp, NeoLightEelmooColors.separator)

val AppleDarkDesign = EelmooDesignTokens(
    style = VisualStyle.APPLE_LIKE,
    colors = DarkEelmooColors,
    type = AppleTypeTokens,
    spacing = AppleSpacingTokens,
    radius = AppleRadiusTokens,
    border = NoBorder,
    shadow = NoShadow,
)

val AppleLightDesign = EelmooDesignTokens(
    style = VisualStyle.APPLE_LIKE,
    colors = LightEelmooColors,
    type = AppleTypeTokens,
    spacing = AppleSpacingTokens,
    radius = AppleRadiusTokens,
    border = NoBorder,
    shadow = NoShadow,
)

val NeoLightDesign = EelmooDesignTokens(
    style = VisualStyle.NEO_BRUTALISM,
    colors = NeoLightEelmooColors,
    type = NeoTypeTokens,
    spacing = NeoSpacingTokens,
    radius = NeoRadiusTokens,
    border = NeoBorder,
    shadow = NeoShadow,
)

val NeoDarkDesign = EelmooDesignTokens(
    style = VisualStyle.NEO_BRUTALISM,
    colors = NeoDarkEelmooColors,
    type = NeoTypeTokens,
    spacing = NeoSpacingTokens,
    radius = NeoRadiusTokens,
    border = EelmooBorder(2.dp, NeoDarkEelmooColors.separator),
    shadow = EelmooShadow(4.dp, 4.dp, NeoDarkEelmooColors.separator),
)

object EelmooDesigns {
    val AppleDark = AppleDarkDesign
    val AppleLight = AppleLightDesign
    val NeoDark = NeoDarkDesign
    val NeoLight = NeoLightDesign

    fun forStyle(style: VisualStyle, dark: Boolean): EelmooDesignTokens = when (style) {
        VisualStyle.NEO_BRUTALISM -> if (dark) NeoDark else NeoLight
        VisualStyle.APPLE_LIKE -> if (dark) AppleDark else AppleLight
    }

    fun apple(dark: Boolean, colors: EelmooColors): EelmooDesignTokens =
        (if (dark) AppleDark else AppleLight).copy(colors = colors)
}
