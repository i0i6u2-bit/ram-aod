package com.example.ramaod

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private var bounceView: RamBounceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            copyToClipboard(throwable.stackTraceToString())
        }
        try {
            super.onCreate(savedInstanceState)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
            }
            val view = RamBounceView(this) { finish() }
            bounceView = view
            setContentView(view)
        } catch (t: Throwable) {
            val err = t.stackTraceToString()
            copyToClipboard(err)
            val tv = TextView(this).apply {
                setBackgroundColor(Color.BLACK)
                setTextColor(Color.RED)
                textSize = 14f
                setPadding(40, 80, 40, 40)
                text = "ОШИБКА (скопирована в буфер):\n\n$err"
            }
            setContentView(ScrollView(this).apply { addView(tv) })
        }
    }

    private fun copyToClipboard(text: String) {
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("RamAOD Error", text))
        } catch (_: Throwable) {}
    }

    override fun onResume() {
        super.onResume()
        bounceView?.start()
    }

    override fun onPause() {
        super.onPause()
        bounceView?.stop()
    }
}
