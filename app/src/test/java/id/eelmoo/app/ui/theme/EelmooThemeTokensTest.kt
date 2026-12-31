package id.eelmoo.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.eelmoo.app.domain.model.VisualStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EelmooThemeTokensTest {
    @Test
    fun neoLightUsesFigmaPaletteAndHardBorders() {
        val design = EelmooDesigns.forStyle(VisualStyle.NEO_BRUTALISM, dark = false)

        assertEquals(Color(0xFFF4F4F0), design.colors.background)
        assertEquals(Color(0xFFFFFFFF), design.colors.surface)
        assertEquals(Color(0xFF0D0D0D), design.colors.ink)
        assertEquals(Color(0xFFD9FF00), design.colors.accent)
        assertEquals(Color(0xFF0D0D0D), design.colors.accentText)
        assertEquals(Color(0xFF00D066), design.colors.success)
        assertEquals(Color(0xFFFF5A1F), design.colors.error)
        assertEquals(Color(0xFF8A2A00), design.colors.errorInk)
        assertEquals(0.dp, design.radius.card)
        assertEquals(2.dp, design.border.width)
        assertEquals(4.dp, design.shadow.x)
        assertEquals(4.dp, design.shadow.y)
        assertFalse(design.isDark)
    }

    @Test
    fun neoDarkUsesAccessibleMutedTextAndDarkSurface() {
        val design = EelmooDesigns.forStyle(VisualStyle.NEO_BRUTALISM, dark = true)

        assertEquals(Color(0xFF16171A), design.colors.background)
        assertEquals(Color(0xFF1F2126), design.colors.surface)
        assertEquals(Color(0xFF1A1C20), design.colors.elevated)
        assertEquals(Color(0xFF4A4E58), design.colors.separator)
        assertEquals(Color(0xFFE4E6EB), design.colors.ink)
        assertEquals(Color(0xFF9CA3AF), design.colors.muted)
        assertEquals(Color(0xFFB8CC52), design.colors.accent)
        assertEquals(Color(0xFFD9E88A), design.colors.accentText)
        assertEquals(Color(0xFF4EAD7B), design.colors.success)
        assertEquals(Color(0xFFD97757), design.colors.error)
        assertEquals(Color(0xFFF08A6A), design.colors.errorInk)
        assertEquals(2.dp, design.border.width)
        assertTrue(design.isDark)
    }

    @Test
    fun appleKeepsExistingTokensAndNoHardShadow() {
        val dark = EelmooDesigns.forStyle(VisualStyle.APPLE_LIKE, dark = true)
        val light = EelmooDesigns.forStyle(VisualStyle.APPLE_LIKE, dark = false)

        assertEquals(Color(0xFF000000), dark.colors.background)
        assertEquals(Color(0xFF1C1C1E), dark.colors.surface)
        assertEquals(Color(0xFFF2F2F7), light.colors.background)
        assertEquals(Color(0xFFFFFFFF), light.colors.surface)
        assertEquals(20.dp, dark.radius.card)
        assertEquals(0.dp, dark.border.width)
        assertEquals(0.dp, dark.shadow.x)
        assertFalse(dark.isNeo)
    }

    @Test
    fun portalCssVariablesMatchStyleAndMode() {
        val light = PortalThemeTokens.toCssVariables(
            EelmooDesigns.forStyle(VisualStyle.NEO_BRUTALISM, dark = false),
        )
        val dark = PortalThemeTokens.toCssVariables(
            EelmooDesigns.forStyle(VisualStyle.APPLE_LIKE, dark = true),
        )

        assertTrue(light.contains("--eelmoo-style:neo-brutalism"))
        assertTrue(light.contains("--eelmoo-theme:light"))
        assertTrue(light.contains("--eelmoo-bg:#F4F4F0"))
        assertTrue(light.contains("--eelmoo-border-width:2.0px"))
        assertTrue(light.contains("--eelmoo-shadow-x:4.0px"))
        assertTrue(light.contains("--eelmoo-accent:#0D0D0D"))
        assertTrue(light.contains("--eelmoo-accent-fill:#D9FF00"))
        assertTrue(dark.contains("--eelmoo-style:apple-like"))
        assertTrue(dark.contains("--eelmoo-theme:dark"))
        assertTrue(dark.contains("--eelmoo-bg:#000000"))
        assertTrue(dark.contains("--eelmoo-border-width:0.0px"))
    }
}
