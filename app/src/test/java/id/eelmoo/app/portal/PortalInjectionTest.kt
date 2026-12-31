package id.eelmoo.app.portal

import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.ui.theme.PortalThemeTokens
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortalInjectionTest {
    @Test
    fun themeScriptCarriesAllFourStyleModeCombinations() {
        for (style in VisualStyle.entries) {
            for (dark in listOf(false, true)) {
                val css = PortalThemeTokens.toCssVariables(style, dark)
                val script = PortalInjection.themeScript(
                    css = css,
                    rootClass = "eelmoo-siamik-login",
                    styleClass = if (style == VisualStyle.NEO_BRUTALISM) {
                        "eelmoo-neo-brutalism"
                    } else {
                        "eelmoo-apple-like"
                    },
                    modeClass = if (dark) "eelmoo-dark" else "eelmoo-light",
                )
                assertTrue(script.contains("--eelmoo-style:"))
                assertTrue(script.contains("--eelmoo-bg:"))
                assertTrue(script.contains("eelmoo-siamik-login"))
                assertTrue(script.contains(if (dark) "eelmoo-dark" else "eelmoo-light"))
                assertTrue(
                    script.contains(
                        if (style == VisualStyle.NEO_BRUTALISM) {
                            "eelmoo-neo-brutalism"
                        } else {
                            "eelmoo-apple-like"
                        },
                    ),
                )
                assertTrue(script.contains("classList.remove"))
            }
        }
    }

    @Test
    fun themeScriptEscapesCssForJavascriptString() {
        val script = PortalInjection.themeScript("body{content:\"</script>\\n\"}")
        assertTrue(script.contains("\\u003c/script\\u003e"))
        assertFalse(script.contains("\"</script>"))
    }
}
