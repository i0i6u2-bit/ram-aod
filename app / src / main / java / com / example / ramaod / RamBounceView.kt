package com.example.ramaod

import android.content.Context
import android.graphics.*
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.hypot

class RamBounceView(context: Context, private val onExit: () -> Unit) : View(context), SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var x = 200f
    private var y = 400f
    private var vx = 8f
    private var vy = 10f
    private var tiltX = 0f
    private var tiltY = 0f

    private val ramPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 140f
        textAlign = Paint.Align.CENTER
    }

    private val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.LTGRAY
        textSize = 100f
        textAlign = Paint.Align.CENTER
    }

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            onExit()
            return true
        }
    })

    init {
        setBackgroundColor(Color.BLACK)
    }

    fun start() {
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            tiltX = -event.values[0] * 0.15f
            tiltY = event.values[1] * 0.15f
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width > 0 && height > 0) {
            vx += tiltX
            vy += tiltY

            val speed = hypot(vx, vy)
            if (speed > 26f) {
                vx = (vx / speed) * 26f
                vy = (vy / speed) * 26f
            } else if (speed < 6f) {
                vx = (vx / speed) * 6f
                vy = (vy / speed) * 6f
            }

            x += vx
            y += vy

            val r = 70f
            if (x - r <= 0f) { x = r; vx = -vx }
            if (x + r >= width) { x = width - r; vx = -vx }
            if (y - r <= 0f) { y = r; vy = -vy }
            if (y + r >= height) { y = height - r; vy = -vy }

            canvas.drawText(timeFormat.format(Date()), width / 2f, height * 0.22f, clockPaint)
            canvas.drawText("🐏", x, y + 50f, ramPaint)
        }
        postInvalidateDelayed(16L)
    }
}
