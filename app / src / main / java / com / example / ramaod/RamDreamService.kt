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

        webView = WebView(this).also {
            setContentView(it)
            WebViewHelper.setup(it, this, null)
        }
    }

    override fun onDreamingStopped() {
        webView?.destroy()
        webView = null
        super.onDreamingStopped()
    }
}
