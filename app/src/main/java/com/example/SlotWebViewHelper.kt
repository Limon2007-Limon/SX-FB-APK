package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

private const val DESKTOP_USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

private const val IPHONE_USER_AGENT =
  "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1"

enum class UserAgentMode(val label: String) {
  ANDROID("Android"),
  IPHONE("iPhone"),
  DESKTOP("Desktop")
}

private fun resolveUserAgent(context: Context, mode: UserAgentMode): String {
  return when (mode) {
    UserAgentMode.ANDROID -> WebSettings.getDefaultUserAgent(context)
    UserAgentMode.IPHONE -> IPHONE_USER_AGENT
    UserAgentMode.DESKTOP -> DESKTOP_USER_AGENT
  }
}

fun normalizeHttpUrl(rawInput: String): String? {
  val trimmed = rawInput.trim()
  if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
  val lower = trimmed.lowercase()
  if (
    lower.startsWith("javascript:") ||
    lower.startsWith("data:") ||
    lower.startsWith("vbscript:") ||
    lower.startsWith("file:") ||
    lower.startsWith("content:") ||
    lower.startsWith("intent:")
  ) {
    return null
  }
  val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
  val uri = android.net.Uri.parse(candidate)
  val scheme = uri.scheme?.lowercase()
  val host = uri.host
  val isValidHost = !host.isNullOrBlank() &&
    (host.contains('.') || host.equals("localhost", ignoreCase = true))
  return if ((scheme == "http" || scheme == "https") && isValidHost) {
    candidate
  } else {
    null
  }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
fun createInteractiveWebView(
  context: Context,
  initialUrl: String,
  userAgentMode: UserAgentMode = UserAgentMode.ANDROID,
  language: AppLanguage = LanguageManager.DEFAULT_LANGUAGE,
  shouldAutoHandleDialogs: () -> Boolean = { false },
  onUserTouch: () -> Unit = {},
  onStatusChange: (String, Boolean) -> Unit
): WebView {
  return WebView(context).apply {
    layoutParams = ViewGroup.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
    )
    isEnabled = true
    isFocusable = true
    isFocusableInTouchMode = true
    isClickable = true
    isLongClickable = true
    isVerticalScrollBarEnabled = true
    isHorizontalScrollBarEnabled = true
    scrollBarStyle = android.view.View.SCROLLBARS_INSIDE_OVERLAY
    overScrollMode = android.view.View.OVER_SCROLL_IF_CONTENT_SCROLLS
    isNestedScrollingEnabled = false

    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.useWideViewPort = true
    settings.loadWithOverviewMode = true
    settings.loadsImagesAutomatically = true
    settings.allowContentAccess = true
    settings.javaScriptCanOpenWindowsAutomatically = true
    settings.setSupportZoom(true)
    settings.builtInZoomControls = true
    settings.displayZoomControls = false
    settings.textZoom = 100
    settings.cacheMode = WebSettings.LOAD_DEFAULT
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    settings.userAgentString = resolveUserAgent(context, userAgentMode)

    val webViewInstance = this
    CookieManager.getInstance().apply {
      setAcceptCookie(true)
      setAcceptThirdPartyCookies(webViewInstance, true)
    }

    webChromeClient = object : WebChromeClient() {
      override fun onJsAlert(
        view: WebView?,
        url: String?,
        message: String?,
        result: JsResult?
      ): Boolean {
        if (shouldAutoHandleDialogs()) {
          result?.confirm()
          return true
        }
        return super.onJsAlert(view, url, message, result)
      }

      override fun onJsConfirm(
        view: WebView?,
        url: String?,
        message: String?,
        result: JsResult?
      ): Boolean {
        if (shouldAutoHandleDialogs()) {
          val lower = message?.lowercase() ?: ""
          val isDistraction = lower.contains("open app") ||
            lower.contains("open in app") ||
            lower.contains("download app") ||
            lower.contains("install app") ||
            lower.contains("save password")
          if (isDistraction) {
            result?.cancel()
          } else {
            result?.confirm()
          }
          return true
        }
        return super.onJsConfirm(view, url, message, result)
      }
    }
    webViewClient = object : WebViewClient() {
      private var lastAuthSignature: String? = null

      override fun shouldOverrideUrlLoading(
        view: WebView?,
        request: WebResourceRequest?
      ): Boolean {
        val scheme = request?.url?.scheme?.lowercase()
        return scheme != "http" && scheme != "https"
      }

      override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        lastAuthSignature = null
        onStatusChange("Loading...", true)
      }

      override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        val label =
          when {
            url?.contains("limited.facebook.com") == true -> "Ltd"
            url?.contains("facebook.com") == true -> "FB"
            else -> "Ready"
          }
        onStatusChange(label, true)
      }

      override fun onReceivedHttpAuthRequest(
        view: WebView?,
        handler: HttpAuthHandler?,
        host: String?,
        realm: String?
      ) {
        val proxy = ProxyManager.activeSettings
        if (proxy.enabled && proxy.username.isNotBlank() && proxy.password.isNotEmpty()) {
          val signature = "$host|$realm|${proxy.username}|${proxy.password}"
          if (lastAuthSignature != signature) {
            lastAuthSignature = signature
            handler?.proceed(proxy.username, proxy.password)
            return
          }
        }
        super.onReceivedHttpAuthRequest(view, handler, host, realm)
      }

      override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?
      ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true) {
          onStatusChange("Error", false)
        }
      }
    }

    setOnTouchListener { view, event ->
      val isSynthetic = AutomationManager.isDispatchingSyntheticTouch(webViewInstance)
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_MOVE -> {
          // Walk up the parent chain so Compose verticalScroll never steals scroll/tap from WebView
          var ancestor = view.parent
          while (ancestor != null) {
            ancestor.requestDisallowInterceptTouchEvent(true)
            ancestor = ancestor.parent
          }
          if (!isSynthetic) {
            onUserTouch()
          }
          if (event.actionMasked == MotionEvent.ACTION_DOWN && !isSynthetic && !view.hasFocus()) {
            view.requestFocusFromTouch()
          }
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          if (!isSynthetic) {
            onUserTouch()
          }
          var ancestor = view.parent
          while (ancestor != null) {
            ancestor.requestDisallowInterceptTouchEvent(false)
            ancestor = ancestor.parent
          }
        }
      }
      false
    }

    loadUrlWithLanguage(this, initialUrl, language)
  }
}

fun loadUrlWithLanguage(webView: WebView, url: String, language: AppLanguage) {
  val localizedUrl = LanguageManager.applyLanguageToUrl(url, language)
  webView.loadUrl(localizedUrl, LanguageManager.headersForLanguage(language))
}

fun applyUserAgentMode(webView: WebView, context: Context, mode: UserAgentMode) {
  webView.settings.apply {
    userAgentString = resolveUserAgent(context, mode)
    useWideViewPort = true
    loadWithOverviewMode = true
    domStorageEnabled = true
    setSupportZoom(true)
    builtInZoomControls = true
    displayZoomControls = false
    textZoom = 100
  }
  webView.isVerticalScrollBarEnabled = true
  webView.isHorizontalScrollBarEnabled = true
  webView.requestLayout()
}

fun detachFromParent(webView: WebView): WebView {
  (webView.parent as? ViewGroup)?.removeView(webView)
  webView.isEnabled = true
  webView.isVerticalScrollBarEnabled = true
  webView.isHorizontalScrollBarEnabled = true
  return webView
}
