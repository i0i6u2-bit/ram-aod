package com.example.ramaod

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(SimpleAodView(this))
    }

    class SimpleAodView(ctx: Context) : View(ctx) {
        private var x = 300f
        private var y = 400f
        private var vx = 5f
        private var vy = 4f
        private var angle = 0f
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }

        init { setBackgroundColor(Color.BLACK) }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w > 0f && h > 0f) {
                x += vx; y += vy; angle += 1.5f
                val r = 70f
                if (x - r < 0f) { x = r; vx = abs(vx) }
                if (x + r > w) { x = w - r; vx = -abs(vx) }
                if (y - r < 0f) { y = r; vy = abs(vy) }
                if (y + r > h) { y = h - r; vy = -abs(vy) }

                textPaint.textSize = 110f
                textPaint.alpha = 160
                val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                canvas.drawText(time, w / 2f, h / 2f, textPaint)

                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(angle)
                paint.color = Color.WHITE
                canvas.drawCircle(0f, 0f, 55f, paint)
                paint.color = Color.DKGRAY
                canvas.drawCircle(0f, 5f, 32f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(-12f, 0f, 6f, paint)
                canvas.drawCircle(12f, 0f, 6f, paint)
                canvas.restore()
            }
            postInvalidateOnAnimation()
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_MOVE || event.action == MotionEvent.ACTION_DOWN) {
                x = event.x; y = event.y
            }
            return true
        }
    }
}
