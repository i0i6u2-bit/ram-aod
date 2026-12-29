package com.example.ramaod

import android.service.dreams.DreamService
import android.webkit.WebView

class RamDreamService : DreamService() {

    private var webView: WebView? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = true

        val wv = WebView(this)
        WebViewHelper.setupWebView(this, wv, null)
        setContentView(wv)
        webView = wv
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        webView?.onResume()
        webView?.loadUrl("file:///android_asset/index.html")
    }

    override fun onDreamingStopped() {
        webView?.onPause()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        webView?.destroy()
        webView = null
        super.onDetachedFromWindow()
    }
}
