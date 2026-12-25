package com.example.ramaod

import android.service.dreams.DreamService

class RamDreamService : DreamService() {
    private lateinit var bounceView: RamBounceView

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        bounceView = RamBounceView(this) { finish() }
        setContentView(bounceView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        bounceView.start()
    }

    override fun onDreamingStopped() {
        super.onDreamingStopped()
        bounceView.stop()
    }
}
