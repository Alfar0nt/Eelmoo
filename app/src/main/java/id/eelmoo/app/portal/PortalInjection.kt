package id.eelmoo.app.portal

import android.content.Context

object PortalInjection {
    const val STYLE_ID = "eelmoo-theme"
    const val ILMU2_THEME_ASSET = "portal/ilmu2_theme.css"
    const val SIAMIK_THEME_ASSET = "portal/siamik_theme.css"
    const val ILMU2_EXTRACT_ASSET = "portal/ilmu2_extract.js"
    const val SIAMIK_EXTRACT_ASSET = "portal/siamik_extract.js"

    fun readAsset(context: Context, assetPath: String): String =
        context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }

    fun themeScript(css: String, rootClass: String? = null): String = """
        |(function () {
        |  var style = document.getElementById('$STYLE_ID');
        |  if (!style) {
        |    style = document.createElement('style');
        |    style.id = '$STYLE_ID';
        |    (document.head || document.documentElement).appendChild(style);
        |  }
        |  style.textContent = ${jsString(css)};
        |  var root = document.documentElement;
        |  if (root) {
        |    root.classList.remove('eelmoo-siamik-login');
        |    ${rootClass?.let { "root.classList.add(${jsString(it)});" } ?: ""}
        |  }
        |})();
    """.trimMargin()

    private fun jsString(value: String): String = buildString {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '<' -> append("\\u003c")
                '>' -> append("\\u003e")
                '\u2028' -> append("\\u2028")
                '\u2029' -> append("\\u2029")
                else -> append(ch)
            }
        }
        append('"')
    }
}
