package id.eelmoo.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import id.eelmoo.app.domain.model.ThemeMode

private val StaticDarkScheme = darkColorScheme(
    primary = DarkEelmooColors.accent,
    onPrimary = DarkEelmooColors.onAccent,
    primaryContainer = DarkEelmooColors.accentSurface,
    onPrimaryContainer = DarkEelmooColors.accentInk,
    secondary = DarkEelmooColors.muted,
    onSecondary = DarkEelmooColors.onAccent,
    secondaryContainer = DarkEelmooColors.elevated,
    onSecondaryContainer = DarkEelmooColors.ink,
    tertiary = DarkEelmooColors.accentInk,
    onTertiary = DarkEelmooColors.onAccent,
    background = DarkEelmooColors.background,
    onBackground = DarkEelmooColors.ink,
    surface = DarkEelmooColors.surface,
    onSurface = DarkEelmooColors.ink,
    surfaceVariant = DarkEelmooColors.elevated,
    onSurfaceVariant = DarkEelmooColors.muted,
    outline = DarkEelmooColors.separator,
    outlineVariant = DarkEelmooColors.separator,
    error = DarkEelmooColors.error,
    onError = DarkEelmooColors.onAccent,
    errorContainer = Color(0xFF4A1414),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = DarkEelmooColors.ink,
    inverseOnSurface = DarkEelmooColors.surface,
    inversePrimary = LightEelmooColors.accent,
    scrim = Color.Black,
).copy(
    surfaceDim = DarkEelmooColors.background,
    surfaceBright = DarkEelmooColors.elevated,
    surfaceContainerLowest = DarkEelmooColors.background,
    surfaceContainerLow = DarkEelmooColors.surface,
    surfaceContainer = DarkEelmooColors.surface,
    surfaceContainerHigh = DarkEelmooColors.elevated,
    surfaceContainerHighest = DarkEelmooColors.toggleOff,
)

private val StaticLightScheme = lightColorScheme(
    primary = LightEelmooColors.accent,
    onPrimary = LightEelmooColors.onAccent,
    primaryContainer = LightEelmooColors.accentSurface,
    onPrimaryContainer = LightEelmooColors.accentInk,
    secondary = LightEelmooColors.muted,
    onSecondary = LightEelmooColors.onAccent,
    secondaryContainer = LightEelmooColors.segmentBg,
    onSecondaryContainer = LightEelmooColors.ink,
    tertiary = LightEelmooColors.accentInk,
    onTertiary = LightEelmooColors.onAccent,
    background = LightEelmooColors.background,
    onBackground = LightEelmooColors.ink,
    surface = LightEelmooColors.surface,
    onSurface = LightEelmooColors.ink,
    surfaceVariant = LightEelmooColors.segmentBg,
    onSurfaceVariant = LightEelmooColors.muted,
    outline = LightEelmooColors.separator,
    outlineVariant = LightEelmooColors.separator,
    error = LightEelmooColors.error,
    onError = DarkEelmooColors.onAccent,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    inverseSurface = LightEelmooColors.ink,
    inverseOnSurface = LightEelmooColors.surface,
    inversePrimary = DarkEelmooColors.accent,
    scrim = Color.Black,
).copy(
    surfaceDim = LightEelmooColors.segmentBg,
    surfaceBright = LightEelmooColors.surface,
    surfaceContainerLowest = LightEelmooColors.surface,
    surfaceContainerLow = LightEelmooColors.surface,
    surfaceContainer = LightEelmooColors.surface,
    surfaceContainerHigh = LightEelmooColors.segmentBg,
    surfaceContainerHighest = LightEelmooColors.separator,
)

@Composable
fun EelmooTheme(
    mode: ThemeMode,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val dynamicScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
    val baseScheme = if (dark) StaticDarkScheme else StaticLightScheme
    val baseColors = if (dark) DarkEelmooColors else LightEelmooColors
    val scheme = if (dynamicScheme != null) {
        baseScheme.copy(
            primary = dynamicScheme.primary,
            onPrimary = dynamicScheme.onPrimary,
            primaryContainer = dynamicScheme.primaryContainer,
            onPrimaryContainer = dynamicScheme.onPrimaryContainer,
            secondary = dynamicScheme.secondary,
            onSecondary = dynamicScheme.onSecondary,
            secondaryContainer = dynamicScheme.secondaryContainer,
            onSecondaryContainer = dynamicScheme.onSecondaryContainer,
            tertiary = dynamicScheme.tertiary,
            onTertiary = dynamicScheme.onTertiary,
        )
    } else {
        baseScheme
    }
    val colors = if (dynamicScheme != null) {
        baseColors.copy(
            accent = dynamicScheme.primary,
            accentFill = dynamicScheme.primary,
            onAccent = dynamicScheme.onPrimary,
            accentSurface = dynamicScheme.primaryContainer,
            accentInk = dynamicScheme.onPrimaryContainer,
        )
    } else {
        baseColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(LocalEelmooColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = EelmooTypography,
            shapes = EelmooShapes,
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
