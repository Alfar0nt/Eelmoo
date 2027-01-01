package id.eelmoo.app.ui.portal

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import id.eelmoo.app.core.debug.DebugLog
import id.eelmoo.app.domain.model.VisualStyle
import id.eelmoo.app.portal.PortalBridge
import id.eelmoo.app.portal.PortalInjection
import id.eelmoo.app.portal.PortalOriginGuard
import id.eelmoo.app.portal.PortalPayload
import id.eelmoo.app.portal.PortalTab
import id.eelmoo.app.ui.components.EelmooWebViewSkeleton
import id.eelmoo.app.ui.theme.EelmooDesignTokens
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.PortalThemeTokens
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PortalWebView(
    url: String,
    urlToken: Int,
    reloadSignal: Int,
    onWebViewReady: (WebView) -> Unit = {},
    tab: PortalTab,
    request: PortalRequest,
    onPayload: (PortalPayload) -> Unit,
    onPageVisited: (String?) -> Unit,
    onWebError: (String) -> Unit,
    autofillScriptFor: suspend (String?, String) -> String?,
    autofillEnabled: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val design = LocalEelmooDesign.current
    val currentDesign = rememberUpdatedState(design)
    var pageLoading by remember { mutableStateOf(true) }
    var showSkeleton by remember { mutableStateOf(false) }
    val currentTab = rememberUpdatedState(tab)
    val currentRequest = rememberUpdatedState(request)
    val currentOnPayload = rememberUpdatedState(onPayload)
    val currentOnPageVisited = rememberUpdatedState(onPageVisited)
    val currentOnWebError = rememberUpdatedState(onWebError)
    val currentOnWebViewReady = rememberUpdatedState(onWebViewReady)
    val currentAutofill = rememberUpdatedState(autofillScriptFor)
    val currentAutofillEnabled = rememberUpdatedState(autofillEnabled)

    val portalFonts = remember { PortalInjection.fontFaceCss(context) }
    val ilmu2Theme = remember { PortalInjection.readAsset(context, PortalInjection.ILMU2_THEME_ASSET) }
    val siamikTheme = remember { PortalInjection.readAsset(context, PortalInjection.SIAMIK_THEME_ASSET) }
    val ilmu2Extract = remember { PortalInjection.readAsset(context, PortalInjection.ILMU2_EXTRACT_ASSET) }
    val siamikExtract = remember { PortalInjection.readAsset(context, PortalInjection.SIAMIK_EXTRACT_ASSET) }

    val webView = remember(context) {
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
        WebView(context)
    }
    val generation = remember { AtomicInteger(0) }
    val failedGeneration = remember { AtomicInteger(-1) }
    val bridge = remember(webView) {
        PortalBridge(
            webViewProvider = { webView },
            currentGeneration = { generation.get() },
            onPayload = { currentOnPayload.value(it) },
        )
    }
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var configured by remember { mutableStateOf(false) }
    val fileChooser = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = fileCallback
        fileCallback = null
        callback?.onReceiveValue(
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data),
        )
    }

    LaunchedEffect(webView, bridge) {
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }
        webView.setBackgroundColor(currentDesign.value.colors.background.toArgb())
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = false
            safeBrowsingEnabled = true
        }
        @SuppressLint("JavascriptInterface")
        webView.addJavascriptInterface(bridge, "EelmooBridge")
        webView.webChromeClient = object : WebChromeClient() {
            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult,
            ): Boolean {
                if (MOODLE_PROMPT.containsMatchIn(message.orEmpty())) {
                    result.cancel()
                    return true
                }
                return super.onJsConfirm(view, url, message, result)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = filePathCallback
                val intent = fileChooserParams?.createIntent()
                if (intent == null) {
                    fileCallback = null
                    filePathCallback?.onReceiveValue(null)
                    return false
                }
                return try {
                    fileChooser.launch(intent)
                    true
                } catch (_: ActivityNotFoundException) {
                    fileCallback = null
                    filePathCallback?.onReceiveValue(null)
                    false
                }
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val target = request?.url?.toString() ?: return true
                if (PortalOriginGuard.isNavigationAllowed(target, currentTab.value)) return false
                pageLoading = false
                DebugLog.record("PORTAL", "external nav=${target}")
                openExternal(context, target)
                return true
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                val target = url ?: return true
                if (PortalOriginGuard.isNavigationAllowed(target, currentTab.value)) return false
                pageLoading = false
                DebugLog.record("PORTAL", "external nav=${target}")
                openExternal(context, target)
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                generation.incrementAndGet()
                pageLoading = true
                bridge.clearInjection()
                currentOnPageVisited.value(url)
                DebugLog.record("PORTAL", "page-start url=${url.orEmpty()}")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val page = view ?: return
                val gen = generation.get()
                val currentUrl = page.url ?: url ?: return
                pageLoading = false
                currentOnPageVisited.value(currentUrl)
                DebugLog.record("PORTAL", "page-finish url=${currentUrl.orEmpty()}")
                if (gen <= 0 || failedGeneration.get() == gen) return
                if (!PortalOriginGuard.isAllowed(currentUrl)) return
                if (PortalOriginGuard.isSiamikPath(currentUrl, PortalOriginGuard.SIAMIK_INDEX_PATH)) {
                    page.loadUrl(PortalUrls.SIAMIK_LOGIN)
                    return
                }
                bridge.prepareInjection(gen)
                val isIlmu2 = PortalOriginGuard.isIlmu2(currentUrl)
                val isSiamik = PortalOriginGuard.isSiamik(currentUrl)
                val theme = if (isIlmu2) ilmu2Theme else if (isSiamik) siamikTheme else null
                if (theme != null) {
                    applyPortalTheme(
                        page = page,
                        url = currentUrl,
                        design = currentDesign.value,
                        themeCss = theme,
                        fontsCss = portalFonts,
                        autofillEnabled = currentAutofillEnabled.value,
                    )
                    DebugLog.record(
                        "PORTAL",
                        "theme applied tab=${currentTab.value.name} style=${currentDesign.value.style.name} dark=${currentDesign.value.isDark}",
                    )
                }
                if (isIlmu2) {
                    page.evaluateJavascript(ilmu2Extract, null)
                } else if (isSiamik) {
                    if (PortalOriginGuard.isSiamikLogin(currentUrl)) {
                        val nonce = UUID.randomUUID().toString()
                        scope.launch {
                            val script = runCatching { currentAutofill.value(currentUrl, nonce) }.getOrNull()
                                ?: return@launch
                            withContext(Dispatchers.Main) {
                                if (generation.get() == gen && page.url == currentUrl) {
                                    bridge.prepareInjection(gen)
                                    page.evaluateJavascript(script, null)
                                    DebugLog.record("PORTAL", "autofill applied=true")
                                }
                            }
                        }
                    } else {
                        val wantsSync = currentRequest.value == PortalRequest.SYNC_SIAMIK ||
                            currentRequest.value == PortalRequest.KRS ||
                            currentRequest.value == PortalRequest.PROFILE
                        if (wantsSync &&
                            PortalOriginGuard.isSiamikPath(currentUrl, PortalOriginGuard.SIAMIK_PROFILE_PATH)
                        ) {
                            page.evaluateJavascript("window.__eelmooSiamikSync = true;\n$siamikExtract", null)
                        }
                    }
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?,
            ) {
                if (request?.isForMainFrame == true) {
                    failedGeneration.set(generation.get())
                    pageLoading = false
                    DebugLog.record(
                        "PORTAL",
                        "http-error status=${errorResponse?.statusCode ?: 0} url=${request.url}",
                    )
                    currentOnWebError.value("Halaman gagal dimuat (HTTP ${errorResponse?.statusCode ?: 0}).")
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    failedGeneration.set(generation.get())
                    pageLoading = false
                    DebugLog.record("PORTAL", "load-error url=${request.url}")
                    currentOnWebError.value("Halaman gagal dimuat.")
                }
            }
        }
        configured = true
    }

    LaunchedEffect(url, urlToken, configured) {
        if (!configured) return@LaunchedEffect
        if (webView.url != url) {
            webView.loadUrl(url)
        } else if (urlToken > 0) {
            webView.reload()
        }
    }

    LaunchedEffect(reloadSignal) {
        if (reloadSignal > 0) webView.reload()
    }

    LaunchedEffect(webView) {
        currentOnWebViewReady.value(webView)
    }

    LaunchedEffect(design.colors.background) {
        webView.setBackgroundColor(design.colors.background.toArgb())
    }

    LaunchedEffect(pageLoading) {
        webView.visibility = if (pageLoading) View.INVISIBLE else View.VISIBLE
        if (pageLoading) {
            delay(120)
            showSkeleton = true
        } else {
            showSkeleton = false
        }
    }

    LaunchedEffect(design) {
        if (!configured) return@LaunchedEffect
        val currentUrl = webView.url ?: return@LaunchedEffect
        if (!PortalOriginGuard.isAllowed(currentUrl)) return@LaunchedEffect
        val theme = when {
            PortalOriginGuard.isIlmu2(currentUrl) -> ilmu2Theme
            PortalOriginGuard.isSiamik(currentUrl) -> siamikTheme
            else -> null
        } ?: return@LaunchedEffect
        applyPortalTheme(
            page = webView,
            url = currentUrl,
            design = design,
            themeCss = theme,
            fontsCss = portalFonts,
            autofillEnabled = currentAutofillEnabled.value,
        )
        DebugLog.record(
            "PORTAL",
            "theme changed style=${design.style.name} dark=${design.isDark}",
        )
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize().background(design.colors.background),
        )
        EelmooWebViewSkeleton(
            visible = showSkeleton,
            label = if (tab == PortalTab.ILMU2) "Memuat Ilmu 2…" else "Memuat SIAMIK…",
            modifier = Modifier.matchParentSize(),
        )
    }

    DisposableEffect(webView) {
        onDispose {
            webView.removeJavascriptInterface("EelmooBridge")
            webView.stopLoading()
            webView.destroy()
        }
    }
}

private fun applyPortalTheme(
    page: WebView,
    url: String,
    design: EelmooDesignTokens,
    themeCss: String,
    fontsCss: String,
    autofillEnabled: Boolean,
) {
    val isIlmu2 = PortalOriginGuard.isIlmu2(url)
    val isSiamik = PortalOriginGuard.isSiamik(url)
    val rootClass = when {
        isSiamik && PortalOriginGuard.isSiamikLogin(url) -> "eelmoo-siamik-login"
        isSiamik -> "eelmoo-siamik"
        isIlmu2 && isIlmu2Login(url) -> "eelmoo-ilmu2-login"
        else -> "eelmoo-ilmu2"
    }
    val styleClass = if (design.style == VisualStyle.NEO_BRUTALISM) {
        "eelmoo-neo-brutalism"
    } else {
        "eelmoo-apple-like"
    }
    val modeClass = if (design.isDark) "eelmoo-dark" else "eelmoo-light"
    val css = fontsCss + "\n" + themeCss + "\n" + PortalThemeTokens.toCssVariables(design)
    val script = buildString {
        append(PortalInjection.themeScript(css, rootClass, styleClass, modeClass))
        if (isSiamik && PortalOriginGuard.isSiamikLogin(url)) {
            append('\n')
            append(PortalInjection.siamikLoginDecorScript(autofillEnabled))
        }
    }
    page.evaluateJavascript(script, null)
}

private fun isIlmu2Login(url: String): Boolean =
    url.contains("/login/index.php") || url.contains("/login/")

private fun openExternal(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}

private val MOODLE_PROMPT = Regex(
    pattern = "(already logged|another tab|logged in from|sudah login|tab lain|logout|keluar)",
    option = RegexOption.IGNORE_CASE,
)
