package id.eelmoo.app.portal

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView

class PortalBridge(
    private val webViewProvider: () -> WebView?,
    private val currentGeneration: () -> Int,
    private val onPayload: (PortalPayload) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var injectionGeneration: Int = -1

    fun prepareInjection(generation: Int) {
        injectionGeneration = generation
    }

    fun clearInjection() {
        injectionGeneration = -1
    }

    @JavascriptInterface
    fun onPayload(type: String, json: String) {
        val capturedGeneration = injectionGeneration
        mainHandler.post {
            if (capturedGeneration < 0 || capturedGeneration != currentGeneration()) return@post
            val url = webViewProvider()?.url
            if (!PortalOriginGuard.isAllowed(url)) return@post
            val payload = PortalPayloadValidator.parse(type, json, url) ?: return@post
            onPayload(payload)
        }
    }
}
