package id.eelmoo.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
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
import id.eelmoo.app.domain.model.VisualStyle

private fun materialTypography(type: EelmooTypeTokens): Typography = Typography(
    headlineLarge = type.largeTitle,
    headlineMedium = type.title,
    titleLarge = type.title,
    titleMedium = type.headline,
    titleSmall = type.headline,
    bodyLarge = type.body,
    bodyMedium = type.callout,
    bodySmall = type.subhead,
    labelLarge = type.calloutMedium,
    labelMedium = type.subheadMedium,
    labelSmall = type.micro,
)

private fun materialShapes(design: EelmooDesignTokens): Shapes =
    if (design.style == VisualStyle.APPLE_LIKE) {
        EelmooShapes
    } else {
        Shapes(
            extraSmall = RoundedCornerShape(design.radius.segment),
            small = RoundedCornerShape(design.radius.segment),
            medium = RoundedCornerShape(design.radius.button),
            large = RoundedCornerShape(design.radius.card),
            extraLarge = RoundedCornerShape(design.radius.modal),
        )
    }

private fun materialScheme(design: EelmooDesignTokens, dark: Boolean): ColorScheme {
    val c = design.colors
    val base = if (dark) {
        darkColorScheme(
            primary = c.accentFill,
            onPrimary = c.onAccent,
            primaryContainer = c.accentSurface,
            onPrimaryContainer = c.accentInk,
            secondary = c.muted,
            onSecondary = c.onAccent,
            secondaryContainer = c.elevated,
            onSecondaryContainer = c.ink,
            tertiary = c.accentInk,
            onTertiary = c.onAccent,
            background = c.background,
            onBackground = c.ink,
            surface = c.surface,
            onSurface = c.ink,
            surfaceVariant = c.elevated,
            onSurfaceVariant = c.muted,
            outline = c.separator,
            outlineVariant = c.separator,
            error = c.error,
            onError = c.onStatus,
            errorContainer = Color(0xFF4A1414),
            onErrorContainer = Color(0xFFFFDAD6),
            inverseSurface = c.ink,
            inverseOnSurface = c.surface,
            inversePrimary = LightEelmooColors.accent,
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = c.accentFill,
            onPrimary = c.onAccent,
            primaryContainer = c.accentSurface,
            onPrimaryContainer = c.accentInk,
            secondary = c.muted,
            onSecondary = c.onAccent,
            secondaryContainer = c.segmentBg,
            onSecondaryContainer = c.ink,
            tertiary = c.accentInk,
            onTertiary = c.onAccent,
            background = c.background,
            onBackground = c.ink,
            surface = c.surface,
            onSurface = c.ink,
            surfaceVariant = c.segmentBg,
            onSurfaceVariant = c.muted,
            outline = c.separator,
            outlineVariant = c.separator,
            error = c.error,
            onError = c.onStatus,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            inverseSurface = c.ink,
            inverseOnSurface = c.surface,
            inversePrimary = DarkEelmooColors.accent,
            scrim = Color.Black,
        )
    }
    return base.copy(
        surfaceDim = c.background,
        surfaceBright = c.elevated,
        surfaceContainerLowest = c.background,
        surfaceContainerLow = c.surface,
        surfaceContainer = c.surface,
        surfaceContainerHigh = c.elevated,
        surfaceContainerHighest = c.toggleOff,
    )
}

@Composable
fun EelmooTheme(
    style: VisualStyle = VisualStyle.APPLE_LIKE,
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
    val baseDesign = EelmooDesigns.forStyle(style, dark)
    val dynamicScheme = if (
        style == VisualStyle.APPLE_LIKE &&
        dynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
    val appleDynamicColors = if (dynamicScheme != null) {
        baseDesign.colors.copy(
            accent = dynamicScheme.primary,
            accentFill = dynamicScheme.primary,
            onAccent = dynamicScheme.onPrimary,
            accentSurface = dynamicScheme.primaryContainer,
            accentInk = dynamicScheme.onPrimaryContainer,
        )
    } else {
        baseDesign.colors
    }
    val design = if (dynamicScheme != null && style == VisualStyle.APPLE_LIKE) {
        EelmooDesigns.apple(dark, appleDynamicColors)
    } else {
        baseDesign
    }
    val scheme = materialScheme(design, dark).let { base ->
        if (dynamicScheme != null && style == VisualStyle.APPLE_LIKE) {
            base.copy(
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
            base
        }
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

    CompositionLocalProvider(
        LocalEelmooDesign provides design,
        LocalEelmooColors provides design.colors,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = materialTypography(design.type),
            shapes = materialShapes(design),
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
