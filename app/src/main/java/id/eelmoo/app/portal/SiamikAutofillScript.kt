package id.eelmoo.app.portal

object SiamikAutofillSelectors {
    const val NPM = "#npm"
    const val PASSWORD = "#pass"
    const val CAPTCHA = "#cap"
    val ALL: Map<String, String> = mapOf(
        "npm" to NPM,
        "pass" to PASSWORD,
        "cap" to CAPTCHA,
    )
}

object SiamikAutofillScript {
    fun build(npm: String, password: String, nonce: String): String {
        val selectors = SiamikAutofillSelectors.ALL.entries.joinToString(",") { (key, value) ->
            "${jsString(key)}:${jsString(value)}"
        }
        return """
            |(function () {
            |  var nonce = ${jsString(nonce)};
            |  var selectors = {$selectors};
            |  var root = document.documentElement;
            |  if (!root) { return; }
            |  if (root.getAttribute('data-eelmoo-autofill-nonce') === nonce) { return; }
            |  var npm = document.querySelector(selectors.npm);
            |  var pass = document.querySelector(selectors.pass);
            |  var cap = document.querySelector(selectors.cap);
            |  if (!npm || !pass) { return; }
            |  function setValue(el, value) {
            |    el.value = value;
            |    el.dispatchEvent(new Event('input', { bubbles: true }));
            |    el.dispatchEvent(new Event('change', { bubbles: true }));
            |  }
            |  setValue(npm, ${jsString(npm)});
            |  setValue(pass, ${jsString(password)});
            |  root.setAttribute('data-eelmoo-autofill-nonce', nonce);
            |  if (cap) { cap.focus(); }
            |})();
        """.trimMargin()
    }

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
