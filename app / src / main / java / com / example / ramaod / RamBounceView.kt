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

    private var ramBitmap: Bitmap? = null
    private var errorText: String? = null

    private var x = 150f
    private var y = 300f
    private var vx = 7f
    private var vy = 9f

    private var tiltX = 0f
    private var tiltY = 0f

    private val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 230, 230, 230)
        textSize = 100f
        textAlign = Paint.Align.CENTER
    }

    private val errorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.RED
        textSize = 36f
        textAlign = Paint.Align.LEFT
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
        try {
            ramBitmap = loadSafeRamBitmap()
        } catch (t: Throwable) {
            errorText = "INIT ERR: ${t.javaClass.simpleName}: ${t.message}"
        }
    }

    private fun loadSafeRamBitmap(): Bitmap {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, R.drawable.ram, options)

        var sampleSize = 1
        while (options.outWidth / sampleSize > 500 || options.outHeight / sampleSize > 500) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeResource(resources, R.drawable.ram, decodeOptions)

        return if (raw != null && raw.width > 0 && raw.height > 0) {
            val targetWidth = 220
            val ratio = raw.height.toFloat() / raw.width.toFloat()
            val scaled = Bitmap.createScaledBitmap(raw, targetWidth, (targetWidth * ratio).toInt().coerceAtLeast(1), true)
            removeWhiteBackground(scaled)
        } else {
            createFallbackBitmap()
        }
    }

    private fun createFallbackBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawCircle(80f, 80f, 70f, p)
        return bmp
    }

    private fun removeWhiteBackground(src: Bitmap): Bitmap {
        val result = src.copy(Bitmap.Config.ARGB_8888, true) ?: return src
        val width = result.width
        val height = result.height
        val pixels = IntArray(width * height)
        result.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val c = pixels[i]
            if (Color.red(c) > 235 && Color.green(c) > 235 && Color.blue(c) > 235) {
                pixels[i] = Color.TRANSPARENT
            }
        }
        result.setPixels(pixels, 0, width, 0, 0, width, height)
        return result
    }

    fun start() {
        try {
            accelerometer?.let {
                sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        } catch (t: Throwable) {
            errorText = "SENSOR ERR: ${t.message}"
        }
    }

    fun stop() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Throwable) {}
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
        try {
            errorText?.let { err ->
                canvas.drawText(err, 40f, 200f, errorPaint)
                return
            }

            val bmp = ramBitmap ?: return
            if (width > 0 && height > 0) {
                vx += tiltX
                vy += tiltY

                val speed = hypot(vx, vy)
                if (speed > 26f) {
                    vx = (vx / speed) * 26f
                    vy = (vy / speed) * 26f
                } else if (speed < 6f && speed > 0.01f) {
                    vx = (vx / speed) * 6f
                    vy = (vy / speed) * 6f
                }

                x += vx
                y += vy

                if (x <= 0f) {
                    x = 0f
                    vx = -vx * 0.95f
                } else if (x + bmp.width >= width) {
                    x = (width - bmp.width).toFloat()
                    vx = -vx * 0.95f
                }

                if (y <= 0f) {
                    y = 0f
                    vy = -vy * 0.95f
                } else if (y + bmp.height >= height) {
                    y = (height - bmp.height).toFloat()
                    vy = -vy * 0.95f
                }

                canvas.drawText(timeFormat.format(Date()), width / 2f, height * 0.22f, clockPaint)
                canvas.drawBitmap(bmp, x, y, null)
            }
            postInvalidateDelayed(16L)
        } catch (t: Throwable) {
            errorText = "DRAW ERR: ${t.javaClass.simpleName}: ${t.message}"
            invalidate()
        }
    }
}
