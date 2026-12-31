package id.eelmoo.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import id.eelmoo.app.domain.model.VisualStyle
import java.util.Locale

/**
 * Pure CSS custom-property bridge for portal WebViews. Worker 1 injects the
 * returned block after a committed allowed URL; no Android/WebView dependency.
 */
object PortalThemeTokens {
    fun toCssVariables(design: EelmooDesignTokens): String {
        val c = design.colors
        val style = if (design.style == VisualStyle.NEO_BRUTALISM) "neo-brutalism" else "apple-like"
        val theme = if (design.isDark) "dark" else "light"
        return buildString {
            append(":root{")
            append("--eelmoo-style:$style;")
            append("--eelmoo-theme:$theme;")
            append("--eelmoo-bg:${c.background.css()};")
            append("--eelmoo-surface:${c.surface.css()};")
            append("--eelmoo-elevated:${c.elevated.css()};")
            append("--eelmoo-ink:${c.ink.css()};")
            append("--eelmoo-muted:${c.muted.css()};")
            append("--eelmoo-border:${design.border.color.css()};")
            append("--eelmoo-border-width:${design.border.width.value}px;")
            append("--eelmoo-accent:${c.accentText.css()};")
            append("--eelmoo-accent-text:${c.accentText.css()};")
            append("--eelmoo-accent-fill:${c.accentFill.css()};")
            append("--eelmoo-on-accent:${c.onAccent.css()};")
            append("--eelmoo-accent-ink:${c.accentInk.css()};")
            append("--eelmoo-success:${c.success.css()};")
            append("--eelmoo-error:${c.error.css()};")
            append("--eelmoo-error-ink:${c.errorInk.css()};")
            append("--eelmoo-on-status:${c.onStatus.css()};")
            append("--eelmoo-segment-bg:${c.segmentBg.css()};")
            append("--eelmoo-segment-active:${c.segmentActive.css()};")
            append("--eelmoo-radius-card:${design.radius.card.value}px;")
            append("--eelmoo-radius-control:${design.radius.button.value}px;")
            append("--eelmoo-shadow-x:${design.shadow.x.value}px;")
            append("--eelmoo-shadow-y:${design.shadow.y.value}px;")
            append("--eelmoo-shadow-color:${design.shadow.color.css()};")
            append("--eelmoo-font-heading:'Space Grotesk',sans-serif;")
            append("--eelmoo-font-mono:'Space Mono',monospace;")
            append("}")
        }
    }

    fun toCssVariables(style: VisualStyle, dark: Boolean): String =
        toCssVariables(EelmooDesigns.forStyle(style, dark))

    private fun Color.css(): String =
        String.format(Locale.US, "#%06X", toArgb() and 0xFFFFFF)
}
