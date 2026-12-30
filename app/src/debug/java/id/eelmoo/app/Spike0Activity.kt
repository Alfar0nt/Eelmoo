package id.eelmoo.app

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView

/** Debug-only Spike 0 probe for Ilmu2 SSO. Never logs credentials or cookies. */
class Spike0Activity : Activity() {
    private lateinit var web: WebView
    private lateinit var urlView: TextView
    private lateinit var httpView: TextView
    private lateinit var errorView: TextView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        urlView = status("URL: loading…")
        httpView = status("HTTP: —")
        errorView = status("Error: —")
        listOf(urlView, httpView, errorView).forEach(root::addView)

        web = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(web)
        setContentView(root)

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(web, true)
        }
        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = false
            // Default Android WebView UA for Experiment 1.
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                Log.i(TAG, "console[${m.messageLevel()}] ${sanitize(m.message())} (${m.sourceId()}:${m.lineNumber()})")
                return true
            }
        }
        web.webViewClient = client()
        web.loadUrl(START_URL)
        Log.i(TAG, "spike-start url=$START_URL")
    }

    private fun client() = object : WebViewClient() {
        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            urlView.text = "URL: ${safeUrl(url)}"
            httpView.text = "HTTP: loading…"
            errorView.text = "Error: —"
            Log.i(TAG, "page-start url=${safeUrl(url)}")
        }

        override fun onPageFinished(view: WebView, url: String) {
            urlView.text = "URL: ${safeUrl(url)}"
            if (httpView.text == "HTTP: loading…") httpView.text = "HTTP: document finished"
            Log.i(TAG, "page-finish url=${safeUrl(url)} title=${sanitize(view.title.orEmpty())}")
        }

        override fun onReceivedHttpError(view: WebView, req: WebResourceRequest, resp: WebResourceResponse) {
            if (req.isForMainFrame) {
                val status = "${resp.statusCode} ${resp.reasonPhrase.orEmpty()}".trim()
                httpView.text = "HTTP: $status"
                Log.w(TAG, "http-error status=$status url=${safeUrl(req.url.toString())}")
            }
        }

        override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) {
            if (req.isForMainFrame) {
                val detail = "${err.errorCode} ${err.description}"
                errorView.text = "Error: $detail"
                Log.w(TAG, "page-error error=$detail url=${safeUrl(req.url.toString())}")
            }
        }
    }

    private fun status(text: String) = TextView(this).apply {
        setTextColor(Color.WHITE)
        textSize = 12f
        setPadding(24, 8, 24, 8)
        this.text = text
    }

    private fun safeUrl(raw: String): String {
        // Preserve exact scheme/host/path; redact credential-like query values.
        return try {
            val uri = Uri.parse(raw)
            val query = uri.encodedQuery ?: return raw.substringBefore('#')
            val redacted = query.split('&').joinToString("&") { pair ->
                val key = pair.substringBefore('=')
                if (SENSITIVE_KEY.containsMatchIn(key)) "$key=<redacted>" else pair
            }
            "${raw.substringBefore('?').substringBefore('#')}?$redacted"
        } catch (_: Exception) {
            raw.substringBefore('?').substringBefore('#')
        }
    }

    private fun sanitize(text: String) =
        text.replace(SENSITIVE_VALUE, "$1=<redacted>").replace('\n', ' ').take(600)

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "EelmooSpike0"
        const val START_URL = "https://ilmu2.upnjatim.ac.id/login/index.php"
        val SENSITIVE_KEY = Regex(
            "(token|ticket|code|session|sid|saml|relay|state|password|pass|npm|username|user|email|auth|sig|signature|assertion|credential)",
            RegexOption.IGNORE_CASE,
        )
        val SENSITIVE_VALUE = Regex(
            "((?:token|ticket|code|session|password|pass|npm|username|email|auth)\\s*[=:]\\s*)([^\\s&,;]+)",
            RegexOption.IGNORE_CASE,
        )
    }
}
