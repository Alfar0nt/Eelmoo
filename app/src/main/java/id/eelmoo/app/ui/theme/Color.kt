package id.eelmoo.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class EelmooColors(
    val background: Color,
    val surface: Color,
    val elevated: Color,
    val separator: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accentFill: Color,
    val onAccent: Color,
    val accentSurface: Color,
    val accentInk: Color,
    val success: Color,
    val error: Color,
    val check: Color,
    val toggleOff: Color,
    val knob: Color,
    val navLine: Color,
    val homeIndicator: Color,
    val segmentBg: Color,
    val segmentActive: Color,
    val onStatus: Color,
    val errorInk: Color,
)

val DarkEelmooColors = EelmooColors(
    background = Color(0xFF000000),
    surface = Color(0xFF1C1C1E),
    elevated = Color(0xFF2C2C2E),
    separator = Color(0xFF38383A),
    ink = Color(0xFFF5F5F7),
    muted = Color(0xFFA1A1A6),
    accent = Color(0xFFFF9F0A),
    accentFill = Color(0xFFFF9F0A),
    onAccent = Color(0xFF1C1C1E),
    accentSurface = Color(0xFF3A2A12),
    accentInk = Color(0xFFFFB340),
    success = Color(0xFF30D158),
    error = Color(0xFFFF453A),
    check = Color(0xFF636366),
    toggleOff = Color(0xFF3A3A3C),
    knob = Color(0xFFFFFFFF),
    navLine = Color(0xFF38383A),
    homeIndicator = Color(0xFF636366),
    segmentBg = Color(0xFF1C1C1E),
    segmentActive = Color(0xFF2C2C2E),
    onStatus = Color(0xFF1C1C1E),
    errorInk = Color(0xFFFF453A),
)

val LightEelmooColors = EelmooColors(
    background = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    elevated = Color(0xFFFFFFFF),
    separator = Color(0xFFD1D1D6),
    ink = Color(0xFF1C1C1E),
    muted = Color(0xFF6C6C70),
    accent = Color(0xFFAD5F00),
    accentFill = Color(0xFFFF9F0A),
    onAccent = Color(0xFF1C1C1E),
    accentSurface = Color(0xFFFFF1DB),
    accentInk = Color(0xFF8A4B00),
    success = Color(0xFF248A3D),
    error = Color(0xFFD70015),
    check = Color(0xFFC7C7CC),
    toggleOff = Color(0xFFD1D1D6),
    knob = Color(0xFFFFFFFF),
    navLine = Color(0xFFD1D1D6),
    homeIndicator = Color(0xFFC7C7CC),
    segmentBg = Color(0xFFE5E5EA),
    segmentActive = Color(0xFFFFFFFF),
    onStatus = Color(0xFF1C1C1E),
    errorInk = Color(0xFFD70015),
)

/** Compatibility alias for the active design's color table until Task 23B migration. */
val LocalEelmooColors = staticCompositionLocalOf { DarkEelmooColors }
