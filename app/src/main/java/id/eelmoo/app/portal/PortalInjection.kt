package id.eelmoo.app.portal

import android.content.Context
import android.util.Base64
import id.eelmoo.app.R

object PortalInjection {
    const val STYLE_ID = "eelmoo-theme"
    const val ILMU2_THEME_ASSET = "portal/ilmu2_theme.css"
    const val SIAMIK_THEME_ASSET = "portal/siamik_theme.css"
    const val ILMU2_EXTRACT_ASSET = "portal/ilmu2_extract.js"
    const val SIAMIK_EXTRACT_ASSET = "portal/siamik_extract.js"

    fun readAsset(context: Context, assetPath: String): String =
        context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }

    /**
     * Injects (or replaces) the Eelmoo theme style and root classes. All previously
     * added `eelmoo-*` classes are removed first so page redirects and theme changes
     * never accumulate stale classes.
     */
    fun themeScript(
        css: String,
        rootClass: String? = null,
        styleClass: String? = null,
        modeClass: String? = null,
    ): String {
        val classes = listOfNotNull(rootClass, styleClass, modeClass)
            .filter { it.isNotBlank() }
            .joinToString(",")
        return """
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
            |    Array.prototype.slice.call(root.classList).forEach(function (name) {
            |      if (name.indexOf('eelmoo-') === 0) root.classList.remove(name);
            |    });
            |    var classes = ${jsString(classes)};
            |    if (classes.length) {
            |      classes.split(',').forEach(function (name) {
            |        if (name) root.classList.add(name);
            |      });
            |    }
            |  }
            |})();
        """.trimMargin()
    }

    /**
     * Bundles the app's Space Grotesk / Space Mono fonts as base64 @font-face rules
     * so injected portal CSS matches the native Neo-Brutalism typography.
     */
    fun fontFaceCss(context: Context): String {
        fun face(family: String, weight: Int, resId: Int): String {
            val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            return "@font-face{font-family:'$family';font-weight:$weight;font-style:normal;" +
                "src:url(data:font/ttf;base64,$encoded) format('truetype');}"
        }
        return listOf(
            face("Space Grotesk", 400, R.font.space_grotesk_regular),
            face("Space Grotesk", 500, R.font.space_grotesk_medium),
            face("Space Grotesk", 700, R.font.space_grotesk_bold),
            face("Space Mono", 400, R.font.space_mono_regular),
            face("Space Mono", 700, R.font.space_mono_bold),
        ).joinToString("\n")
    }

    /**
     * Rebuilds the SIAMIK login DOM into the Figma "Login SIAMIK" layout: notice
     * banner, card header, field labels, captcha code + input row, and submit CTA.
     * Idempotent; the site's own form, input ids (#npm/#pass/#cap) and CAPTCHA stay
     * intact so manual CAPTCHA entry and credential autofill keep working.
     */
    fun siamikLoginDecorScript(autofillEnabled: Boolean): String {
        val flag = if (autofillEnabled) "true" else "false"
        return """
            |(function () {
            |  var root = document.documentElement;
            |  if (!root || String(root.className).indexOf('eelmoo-siamik-login') < 0) return;
            |  var card = document.querySelector('#sizing .card') || document.querySelector('.card');
            |  var block = card && card.querySelector('.card-block');
            |  var form = block && block.querySelector('form');
            |  if (!card || !block || !form) return;
            |  var autofill = $flag;
            |
            |  if (!block.querySelector('.eelmoo-login-head')) {
            |    var head = document.createElement('div');
            |    head.className = 'eelmoo-login-head';
            |    var title = document.createElement('span');
            |    title.className = 'eelmoo-login-title';
            |    title.textContent = 'LOGIN_SIAMIK';
            |    var badge = document.createElement('span');
            |    badge.className = 'eelmoo-login-badge';
            |    badge.textContent = 'UPNVJT';
            |    head.appendChild(title);
            |    head.appendChild(badge);
            |    var semester = block.querySelector('b');
            |    block.insertBefore(head, semester && semester.parentNode === block ? semester : form);
            |  }
            |
            |  if (card.parentNode && !document.getElementById('eelmoo-login-notice')) {
            |    var notice = document.createElement('div');
            |    notice.id = 'eelmoo-login-notice';
            |    notice.className = 'eelmoo-login-notice';
            |    var box = document.createElement('div');
            |    var ntitle = document.createElement('div');
            |    ntitle.className = 'eelmoo-login-notice-title';
            |    ntitle.textContent = autofill
            |      ? 'AUTOFILL AKTIF \u2022 CAPTCHA MANUAL'
            |      : 'AUTOFILL NONAKTIF \u2022 CAPTCHA MANUAL';
            |    var nbody = document.createElement('div');
            |    nbody.className = 'eelmoo-login-notice-body';
            |    nbody.textContent = autofill
            |      ? 'NPM & sandi diisi otomatis dari brankas lokal. Ketik kode CAPTCHA di bawah lalu tekan Masuk.'
            |      : 'Isi NPM & sandi, lalu ketik kode CAPTCHA di bawah dan tekan Masuk.';
            |    box.appendChild(ntitle);
            |    box.appendChild(nbody);
            |    notice.appendChild(box);
            |    card.parentNode.insertBefore(notice, card);
            |  }
            |
            |  function ensureLabel(inputId, text) {
            |    var input = form.querySelector('#' + inputId);
            |    if (!input) return null;
            |    var fieldset = input.closest('fieldset') || input.parentNode;
            |    var label = form.querySelector('.eelmoo-field-label[data-for="' + inputId + '"]');
            |    if (!label) {
            |      label = document.createElement('div');
            |      label.className = 'eelmoo-field-label';
            |      label.setAttribute('data-for', inputId);
            |      label.textContent = text;
            |      if (fieldset && fieldset.parentNode === form) form.insertBefore(label, fieldset);
            |    }
            |    return label;
            |  }
            |
            |  ensureLabel('npm', 'NPM MAHASISWA');
            |  ensureLabel('pass', 'KATA SANDI');
            |  var capLabel = ensureLabel('cap', 'KODE CAPTCHA (KETIK MANUAL)');
            |
            |  var captchaCode = form.querySelector('h2');
            |  var capInput = form.querySelector('#cap');
            |  var capFieldset = capInput && (capInput.closest('fieldset') || capInput.parentNode);
            |  if (captchaCode && capFieldset && !form.querySelector('.eelmoo-captcha-row')) {
            |    var row = document.createElement('div');
            |    row.className = 'eelmoo-captcha-row';
            |    captchaCode.parentNode.insertBefore(row, captchaCode);
            |    row.appendChild(captchaCode);
            |    row.appendChild(capFieldset);
            |    if (capLabel && capLabel.parentNode === form && row.parentNode === form) {
            |      form.insertBefore(capLabel, row);
            |    }
            |  }
            |  if (capInput) capInput.setAttribute('placeholder', 'Ketik kode...');
            |
            |  var button = form.querySelector('button[type="submit"]');
            |  if (button && (button.textContent || '').indexOf('MASUK KE SIAMIK') < 0) {
            |    button.textContent = 'MASUK KE SIAMIK \u2192';
            |  }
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
