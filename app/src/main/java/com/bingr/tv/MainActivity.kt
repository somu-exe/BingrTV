package com.bingr.tv

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {

    private val startUrl = "https://bingr.st/home"

    private val adOffJs = """
        (function () {
          if (window.__adOffDone) return;
          var re = /turn\s*off\s*ads?/i;
          function tryClick() {
            var els = document.querySelectorAll('button,[role=button],[role=switch],a,label,div,span');
            for (var i = 0; i < els.length; i++) {
              var t = (els[i].innerText || '').trim();
              if (t.length > 0 && t.length < 40 && re.test(t)) {
                els[i].click();
                window.__adOffDone = true;
                return true;
              }
            }
            return false;
          }
          if (tryClick()) return;
          var obs = new MutationObserver(function () { if (tryClick()) obs.disconnect(); });
          obs.observe(document.documentElement, { childList: true, subtree: true });
          setTimeout(function () { obs.disconnect(); }, 30000);
        })();
    """.trimIndent()

    private lateinit var web: WebView
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null

    private val chrome = object : WebChromeClient() {
        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            if (customView != null) { callback.onCustomViewHidden(); return }
            customView = view
            customCallback = callback
            (window.decorView as ViewGroup).addView(
                view,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
            web.visibility = View.GONE
        }

        override fun onHideCustomView() {
            customView?.let { (window.decorView as ViewGroup).removeView(it) }
            customView = null
            customCallback?.onCustomViewHidden()
            customCallback = null
            web.visibility = View.VISIBLE
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(web, true)
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val host = request.url.host ?: return true
                return !(host == "bingr.st" || host.endsWith(".bingr.st"))
            }

            override fun onPageFinished(view: WebView, url: String?) {
                view.evaluateJavascript(adOffJs, null)
            }
        }
        web.webChromeClient = chrome
        web.requestFocus()
        web.loadUrl(startUrl)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            customView != null -> chrome.onHideCustomView()
            web.canGoBack() -> web.goBack()
            else -> super.onBackPressed()
        }
    }
}
