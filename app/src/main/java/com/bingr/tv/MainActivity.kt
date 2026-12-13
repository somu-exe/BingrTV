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

    // Taps the "Ads on" pill, then taps "Turn off" in the popup.
    private val adOffJs = """
        (function () {
          if (window.__adOffRunning) return;
          window.__adOffRunning = true;
          var SEL = 'button,[role=button],[role=switch],label,a,span,div,p';
          var stage = 0, tries = 0, sinceClick = 0;
          function txt(e) { return ((e.innerText || e.textContent || '') + '').trim().toLowerCase(); }
          function find(re) {
            var els = document.querySelectorAll(SEL), best = null;
            for (var i = 0; i < els.length; i++) { if (re.test(txt(els[i]))) best = els[i]; }
            return best;
          }
          function clickIt(el) {
            var t = el.closest('button,[role=button],[role=switch],label') || el;
            t.click();
          }
          var timer = setInterval(function () {
            tries++;
            if (tries > 100) { clearInterval(timer); window.__adOffRunning = false; return; }
            if (stage === 0) {
              if (find(/^ads off$/)) { clearInterval(timer); return; }
              var toggle = find(/^ads on$/);
              if (toggle) { clickIt(toggle); stage = 1; sinceClick = 0; }
            } else {
              sinceClick++;
              var btn = find(/^turn off$/);
              if (btn) { clickIt(btn); clearInterval(timer); }
              else if (sinceClick > 10) { stage = 0; }
            }
          }, 300);
        })();
    """.trimIndent()

    private lateinit var web: WebView
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null

    private val chrome = object : WebChromeClient() {
        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            if (customView != null) {
                callback.onCustomViewHidden()
                return
            }
            customView = view
            customCallback = callback
            (window.decorView as ViewGroup).addView(
                view,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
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

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.settings.javaScriptCanOpenWindowsAutomatically = false
        web.settings.setSupportMultipleWindows(false)

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val host = request.url.host ?: return true
                return !host.endsWith("bingr.st")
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
        if (customView != null) {
            chrome.onHideCustomView()
        } else if (web.canGoBack()) {
            web.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
