package com.example.ramaod

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager

class MainActivity : Activity() {
    private var bounceView: RamBounceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val view = RamBounceView(this) { finish() }
        bounceView = view
        setContentView(view)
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
