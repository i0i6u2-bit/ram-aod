package com.example.ramaod

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val host = "i0i6u2-bit.github.io"
        val url = "https://$host/ram-aod/"

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            putExtra("android.support.customtabs.extra.SESSION", null as android.os.IBinder?)
            putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", 0xFF000000.toInt())
            putExtra("android.support.customtabs.extra.ENABLE_URLBAR_HIDING", true)
        }
        startActivity(intent)
        finish()
    }
}
