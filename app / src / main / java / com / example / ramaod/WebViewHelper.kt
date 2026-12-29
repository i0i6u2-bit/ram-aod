package com.example.ramaod

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast

object WebViewHelper {

    var fileChooserCallback: ValueCallback<Array<Uri>>? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun setup(
        webView: WebView,
        context: Context,
        onOpenFilePicker: ((Intent) -> Unit)? = null
    ) {
        webView.setBackgroundColor(Color.BLACK)
        val s: WebSettings = webView.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.allowFileAccess = true
        s.mediaPlaybackRequiresUserGesture = false
        s.cacheMode = WebSettings.LOAD_DEFAULT

        webView.webViewClient = WebViewClient()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileChooserCallback?.onReceiveValue(null)
                fileChooserCallback = filePathCallback
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
                onOpenFilePicker?.invoke(Intent.createChooser(intent, "Выберите картинки"))
                return true
            }
        }

        webView.addJavascriptInterface(NativeBridge(context, webView), "AndroidBridge")
        webView.loadUrl("file:///android_asset/index.html")
    }

    class NativeBridge(private val context: Context, private val webView: WebView) {

        @JavascriptInterface
        fun vibrate(ms: Int) {
            if (ms <= 0) return
            val duration = ms.toLong().coerceIn(5L, 500L)
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val effect = VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(duration)
                }
            } catch (_: Exception) {}
        }

        @JavascriptInterface
        fun purchasePro() {
            webView.post {
                Toast.makeText(context, "PRO активирован (Демо-мост)", Toast.LENGTH_SHORT).show()
                webView.evaluateJavascript("window.onNativeProUnlocked && window.onNativeProUnlocked()", null)
            }
        }

        @JavascriptInterface
        fun showRewardedAd() {
            webView.post {
                Toast.makeText(context, "Реклама просмотрена: PRO на 24ч", Toast.LENGTH_SHORT).show()
                webView.evaluateJavascript("window.onNativeProUnlocked && window.onNativeProUnlocked()", null)
            }
        }

        @JavascriptInterface
        fun openScreensaverSettings() {
            try {
                context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
                context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}
