package com.example.ramaod

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.*
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.*
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*
import kotlin.random.Random

class KineticCanvasView(
    context: Context,
    private val onRequestGallery: () -> Unit
) : View(context), SensorEventListener {

    data class Ghost(val x: Float, val y: Float, val angle: Float, val color: Int)

    data class Entity(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var angle: Float = 0f,
        var vAngle: Float = 0.8f,
        var bitmap: Bitmap,
        var boostColor: Int? = null,
        val ghosts: MutableList<Ghost> = mutableListOf()
    )

    data class EdgeFlash(val side: Int, val pos: Float, val color: Int, var alpha: Float = 1f)
    data class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int)

    private val rainbow = intArrayOf(
        Color.parseColor("#FF2A55"),
        Color.parseColor("#FF8A00"),
        Color.parseColor("#FFE600"),
        Color.parseColor("#00E676"),
        Color.parseColor("#00E5FF"),
        Color.parseColor("#2979FF"),
        Color.parseColor("#D500F9")
    )

    private val baseSpeed = 4.2f
    private val boostThreshold = 6.5f

    private var showClock = true
    private var dynamicClock = false
    private var showMeta = true
    private var fxEnabled = true
    private var vibrateMs = 28L
    private var objSizeDp = 76f
    private var edgePadPx = 6f

    private var clockX = 0f
    private var clockY = 0f
    private var clockVx = 3.8f
    private var clockVy = 3.2f
    private var clockAngle = 0f
    private var clockVAngle = 0.6f
    private var clockOffsetX = 0f
    private var clockOffsetY = 0f
    private var clockBoostColor: Int? = null
    private var lastShiftTime = 0L

    private val entities = mutableListOf<Entity>()
    private val edgeFlashes = mutableListOf<EdgeFlash>()
    private val sparks = mutableListOf<Spark>()

    private var draggedEntity: Entity? = null
    private var draggingClock = false
    private var magnetActive = false
    private var magnetX = 0f
    private var magnetY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var throwVx = 0f
    private var throwVy = 0f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }
    private val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GRAY
        textAlign = Paint.Align.CENTER
    }
    private val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            showSettingsDialog()
            return true
        }
    })

    private var lastShakeTime = 0L

    init {
        setBackgroundColor(Color.BLACK)
        isKeepScreenOn = true
        addBuiltInCharacter(0)

        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private fun dpToPx(dp: Float): Float = dp * resources.displayMetrics.density

    private fun createVectorBitmap(type: Int): Bitmap {
        val size = 220
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = size / 2f
        val cy = size / 2f

        when (type) {
            0 -> {
                p.color = Color.WHITE
                c.drawCircle(cx, cy + 5f, 56f, p)
                c.drawCircle(cx - 38f, cy - 25f, 28f, p)
                c.drawCircle(cx + 38f, cy - 25f, 28f, p)
                c.drawCircle(cx - 42f, cy + 25f, 26f, p)
                c.drawCircle(cx + 42f, cy + 25f, 26f, p)
                c.drawCircle(cx, cy - 45f, 28f, p)
                p.color = Color.parseColor("#2A2A32")
                c.drawOval(RectF(cx - 32f, cy - 28f, cx + 32f, cy + 48f), p)
                c.drawRect(cx - 26f, cy + 56f, cx - 14f, cy + 86f, p)
                c.drawRect(cx + 14f, cy + 56f, cx + 26f, cy + 86f, p)
                p.color = Color.WHITE
                c.drawCircle(cx - 12f, cy + 2f, 6f, p)
                c.drawCircle(cx + 12f, cy + 2f, 6f, p)
            }
            1 -> {
                p.color = Color.parseColor("#00E5FF")
                p.style = Paint.Style.STROKE
                p.strokeWidth = 8f
                c.drawRoundRect(RectF(18f, 48f, size - 18f, size - 48f), 26f, 26f, p)
                p.style = Paint.Style.FILL
                p.textSize = 54f
                p.textAlign = Paint.Align.CENTER
                p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                c.drawText("DVD", cx, cy + 16f, p)
            }
            2 -> {
                p.color = Color.parseColor("#FF2A85")
                p.style = Paint.Style.STROKE
                p.strokeWidth = 8f
                c.drawCircle(cx, cy + 10f, 66f, p)
                val path = Path().apply {
                    moveTo(cx - 56f, cy - 25f); lineTo(cx - 46f, cy - 82f); lineTo(cx - 12f, cy - 50f)
                    moveTo(cx + 56f, cy - 25f); lineTo(cx + 46f, cy - 82f); lineTo(cx + 12f, cy - 50f)
                }
                c.drawPath(path, p)
                p.style = Paint.Style.FILL
                p.color = Color.parseColor("#00E5FF")
                c.drawCircle(cx - 24f, cy + 4f, 10f, p)
                c.drawCircle(cx + 24f, cy + 4f, 10f, p)
            }
            else -> {
                p.color = Color.parseColor("#00E5FF")
                c.drawArc(RectF(cx - 42f, cy - 55f, cx + 42f, cy + 15f), 180f, 180f, true, p)
                p.color = Color.parseColor("#A855F7")
                c.drawOval(RectF(16f, cy - 22f, size - 16f, cy + 28f), p)
            }
        }
        return trimTransparent(bmp)
    }
    private fun trimTransparent(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var minX = w; var minY = h; var maxX = 0; var maxY = 0; var found = false
        for (y in 0 until h) {
            for (x in 0 until w) {
                if ((pixels[y * w + x] ushr 24) > 20) {
                    if (x < minX) minX = x; if (x > maxX) maxX = x
                    if (y < minY) minY = y; if (y > maxY) maxY = y
                    found = true
                }
            }
        }
        if (!found) return src
        return Bitmap.createBitmap(src, minX, minY, max(1, maxX - minX + 1), max(1, maxY - minY + 1))
    }

    fun addBuiltInCharacter(type: Int) {
        if (entities.size >= 6) entities.removeAt(0)
        val a = Random.nextFloat() * 2f * PI.toFloat()
        entities.add(Entity(max(120f, width * 0.5f), max(120f, height * 0.4f), cos(a) * baseSpeed, sin(a) * baseSpeed, bitmap = createVectorBitmap(type)))
    }

    fun addCustomBitmap(raw: Bitmap) {
        if (entities.size >= 6) entities.removeAt(0)
        val scale = 240f / max(raw.width, raw.height)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true) else raw
        val a = Random.nextFloat() * 2f * PI.toFloat()
        entities.add(Entity(max(120f, width * 0.5f), max(120f, height * 0.4f), cos(a) * baseSpeed, sin(a) * baseSpeed, bitmap = trimTransparent(scaled)))
    }

    private fun pickUniqueRainbow(exclude: Any?): Int {
        val used = mutableSetOf<Int>()
        for (e in entities) if (e !== exclude && e.boostColor != null) used.add(e.boostColor!!)
        if (exclude !== "clock" && clockBoostColor != null) used.add(clockBoostColor!!)
        return (rainbow.filter { it !in used }.ifEmpty { rainbow.toList() }).random()
    }

    private fun doVibrate(ms: Long) {
        if (ms <= 0L) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_ALARM).build()
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE), attrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Exception) {}
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        clockX = w / 2f; clockY = h / 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        try {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) {
                postInvalidateOnAnimation()
                return
            }

            // 1. Edge flashes
            val fIt = edgeFlashes.iterator()
            while (fIt.hasNext()) {
                val f = fIt.next()
                val fx = when (f.side) { 0 -> 0f; 1 -> w; else -> f.pos }
                val fy = when (f.side) { 2 -> 0f; 3 -> h; else -> f.pos }
                flashPaint.shader = RadialGradient(fx, fy, dpToPx(90f), f.color, Color.TRANSPARENT, Shader.TileMode.CLAMP)
                flashPaint.alpha = (f.alpha * 210).toInt().coerceIn(0, 255)
                canvas.drawCircle(fx, fy, dpToPx(90f), flashPaint)
                f.alpha -= 0.055f
                if (f.alpha <= 0f) fIt.remove()
            }

            // 2. Magnet field
            if (magnetActive) {
                paint.shader = null
                paint.colorFilter = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.argb(90, 0, 229, 255)
                canvas.drawCircle(magnetX, magnetY, dpToPx(85f), paint)
                paint.style = Paint.Style.FILL
            }

            // 3. Static Clock
            if (showClock && !dynamicClock) {
                if (System.currentTimeMillis() - lastShiftTime > 25000L) {
                    lastShiftTime = System.currentTimeMillis()
                    clockOffsetX = (Random.nextFloat() - 0.5f) * dpToPx(18f)
                    clockOffsetY = (Random.nextFloat() - 0.5f) * dpToPx(18f)
                }
                drawClock(canvas, w / 2f + clockOffsetX, h / 2f + clockOffsetY, 0f, 150)
            }

            // 4. Update & Draw Entities
            val targetSize = dpToPx(objSizeDp)
            for (e in entities) {
                val ratio = e.bitmap.width.toFloat() / e.bitmap.height.toFloat()
                val ew = if (ratio >= 1f) targetSize else targetSize * ratio
                val eh = if (ratio >= 1f) targetSize / ratio else targetSize

                if (e !== draggedEntity) {
                    if (magnetActive) {
                        val dx = magnetX - e.x
                        val dy = magnetY - e.y
                        val d = hypot(dx, dy).coerceAtLeast(1f)
                        e.vx += (dx / d) * 0.65f
                        e.vy += (dy / d) * 0.65f
                        e.vx *= 0.94f
                        e.vy *= 0.94f
                    }
                    e.x += e.vx
                    e.y += e.vy
                    e.angle += e.vAngle

                    val spd = hypot(e.vx, e.vy)
                    if (!magnetActive) {
                        if (spd > baseSpeed) {
                            val next = max(baseSpeed, spd * 0.986f)
                            e.vx = (e.vx / spd) * next
                            e.vy = (e.vy / spd) * next
                            if (next <= boostThreshold) e.boostColor = null
                        } else if (spd < baseSpeed && spd > 0.01f) {
                            e.vx = (e.vx / spd) * baseSpeed
                            e.vy = (e.vy / spd) * baseSpeed
                        }
                    }

                    val rad = Math.toRadians(e.angle.toDouble())
                    val cosA = abs(cos(rad)).toFloat()
                    val sinA = abs(sin(rad)).toFloat()
                    val hw = (ew * cosA + eh * sinA) / 2f
                    val hh = (ew * sinA + eh * cosA) / 2f

                    var hitX = false
                    var hitY = false
                    if (e.x - hw < edgePadPx) { e.x = edgePadPx + hw; e.vx = abs(e.vx); hitX = true; addFlash(0, e.y, e.boostColor) }
                    else if (e.x + hw > w - edgePadPx) { e.x = w - edgePadPx - hw; e.vx = -abs(e.vx); hitX = true; addFlash(1, e.y, e.boostColor) }

                    if (e.y - hh < edgePadPx) { e.y = edgePadPx + hh; e.vy = abs(e.vy); hitY = true; addFlash(2, e.x, e.boostColor) }
                    else if (e.y + hh > h - edgePadPx) { e.y = h - edgePadPx - hh; e.vy = -abs(e.vy); hitY = true; addFlash(3, e.x, e.boostColor) }

                    if (hitX || hitY) {
                        e.vAngle = (Random.nextFloat() - 0.5f) * 3.5f
                        if (hitX && hitY) {
                            spawnSparks(e.x, e.y)
                            doVibrate(vibrateMs * 2)
                        } else {
                            doVibrate(vibrateMs)
                        }
                    }
                }
                val spdNow = hypot(e.vx, e.vy)
                if (fxEnabled && e.boostColor != null && spdNow > boostThreshold) {
                    e.ghosts.add(Ghost(e.x, e.y, e.angle, e.boostColor!!))
                    if (e.ghosts.size > 9) e.ghosts.removeAt(0)
                } else if (e.ghosts.isNotEmpty()) {
                    e.ghosts.removeAt(0)
                }

                paint.shader = null
                for (i in e.ghosts.indices) {
                    val g = e.ghosts[i]
                    paint.alpha = (((i + 1).toFloat() / e.ghosts.size) * 85).toInt()
                    paint.colorFilter = PorterDuffColorFilter(g.color, PorterDuff.Mode.SRC_ATOP)
                    drawRotatedBitmap(canvas, e.bitmap, g.x, g.y, ew, eh, g.angle, paint)
                }

                paint.alpha = 255
                paint.colorFilter = null
                drawRotatedBitmap(canvas, e.bitmap, e.x, e.y, ew, eh, e.angle, paint)
            }

            // Entity collisions
            for (i in 0 until entities.size) {
                for (j in i + 1 until entities.size) {
                    val a = entities[i]
                    val b = entities[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = targetSize * 0.85f
                    if (dist > 0f && dist < minDist) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = (minDist - dist) / 2f
                        if (a !== draggedEntity) { a.x -= nx * overlap; a.y -= ny * overlap }
                        if (b !== draggedEntity) { b.x += nx * overlap; b.y += ny * overlap }
                        val dvx = b.vx - a.vx
                        val dvy = b.vy - a.vy
                        val dot = dvx * nx + dvy * ny
                        if (dot < 0f) {
                            a.vx += dot * nx; a.vy += dot * ny
                            b.vx -= dot * nx; b.vy -= dot * ny
                            if (hypot(a.vx, a.vy) > boostThreshold && a.boostColor == null) a.boostColor = pickUniqueRainbow(a)
                            if (hypot(b.vx, b.vy) > boostThreshold && b.boostColor == null) b.boostColor = pickUniqueRainbow(b)
                            doVibrate((vibrateMs * 0.7f).toLong())
                        }
                    }
                }
            }

            // 5. Dynamic Clock
            if (showClock && dynamicClock) {
                if (!draggingClock) {
                    if (magnetActive) {
                        val dx = magnetX - clockX
                        val dy = magnetY - clockY
                        val d = hypot(dx, dy).coerceAtLeast(1f)
                        clockVx += (dx / d) * 0.6f
                        clockVy += (dy / d) * 0.6f
                        clockVx *= 0.94f; clockVy *= 0.94f
                    }
                    clockX += clockVx
                    clockY += clockVy
                    clockAngle += clockVAngle
                    val cSpd = hypot(clockVx, clockVy)
                    if (!magnetActive && cSpd > baseSpeed) {
                        val next = max(baseSpeed, cSpd * 0.986f)
                        clockVx = (clockVx / cSpd) * next
                        clockVy = (clockVy / cSpd) * next
                        if (next <= boostThreshold) clockBoostColor = null
                    }
                    val cw = dpToPx(165f)
                    val ch = dpToPx(72f)
                    val rad = Math.toRadians(clockAngle.toDouble())
                    val hw = (cw * abs(cos(rad)).toFloat() + ch * abs(sin(rad)).toFloat()) / 2f
                    val hh = (cw * abs(sin(rad)).toFloat() + ch * abs(cos(rad)).toFloat()) / 2f
                    if (clockX - hw < edgePadPx) { clockX = edgePadPx + hw; clockVx = abs(clockVx); addFlash(0, clockY, clockBoostColor); doVibrate(vibrateMs) }
                    else if (clockX + hw > w - edgePadPx) { clockX = w - edgePadPx - hw; clockVx = -abs(clockVx); addFlash(1, clockY, clockBoostColor); doVibrate(vibrateMs) }
                    if (clockY - hh < edgePadPx) { clockY = edgePadPx + hh; clockVy = abs(clockVy); addFlash(2, clockX, clockBoostColor); doVibrate(vibrateMs) }
                    else if (clockY + hh > h - edgePadPx) { clockY = h - edgePadPx - hh; clockVy = -abs(clockVy); addFlash(3, clockX, clockBoostColor); doVibrate(vibrateMs) }
                }
                drawClock(canvas, clockX, clockY, clockAngle, 180)
            }

            // 6. Sparks
            paint.shader = null
            paint.colorFilter = null
            val sIt = sparks.iterator()
            while (sIt.hasNext()) {
                val s = sIt.next()
                paint.color = s.color
                paint.alpha = (s.life * 255).toInt().coerceIn(0, 255)
                canvas.drawCircle(s.x, s.y, dpToPx(3f), paint)
                s.x += s.vx; s.y += s.vy; s.life -= 0.03f
                if (s.life <= 0f) sIt.remove()
            }

            postInvalidateOnAnimation()
        } catch (t: Throwable) {
            paint.shader = null
            paint.colorFilter = null
            paint.color = Color.YELLOW
            paint.textSize = 36f
            paint.alpha = 255
            val lines = t.stackTraceToString().lines().take(12)
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, 30f, 120f + idx * 44f, paint)
            }
        }
    }
    private fun drawRotatedBitmap(canvas: Canvas, bmp: Bitmap, cx: Float, cy: Float, w: Float, h: Float, angle: Float, p: Paint) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(angle)
        canvas.drawBitmap(bmp, null, RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), p)
        canvas.restore()
    }

    private fun drawClock(canvas: Canvas, cx: Float, cy: Float, angle: Float, alpha: Int) {
        val now = Date()
        val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(angle)
        clockPaint.textSize = dpToPx(52f)
        clockPaint.alpha = alpha
        canvas.drawText(timeStr, 0f, if (showMeta) -dpToPx(6f) else dpToPx(16f), clockPaint)

        if (showMeta) {
            val dateStr = SimpleDateFormat("EEE, d MMM", Locale("ru")).format(now)
            val bat = getBatteryLevel()
            val meta = if (bat >= 0) "$dateStr • ⚡$bat%" else dateStr
            metaPaint.textSize = dpToPx(14f)
            metaPaint.alpha = (alpha * 0.85f).toInt()
            canvas.drawText(meta, 0f, dpToPx(24f), metaPaint)
        }
        canvas.restore()
    }

    private fun getBatteryLevel(): Int {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) (level * 100) / scale else -1
        } catch (_: Exception) { -1 }
    }

    private fun addFlash(side: Int, pos: Float, color: Int?) {
        if (!fxEnabled) return
        edgeFlashes.add(EdgeFlash(side, pos, color ?: Color.parseColor("#00E5FF")))
    }

    private fun spawnSparks(x: Float, y: Float) {
        if (!fxEnabled) return
        for (i in 0 until 22) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 4f + Random.nextFloat() * 10f
            sparks.add(Spark(x, y, cos(a) * spd, sin(a) * spd, 1f, rainbow[i % rainbow.size]))
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        val x = event.x
        val y = event.y

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = x; lastTouchY = y; throwVx = 0f; throwVy = 0f
                val hitRad = dpToPx(objSizeDp * 0.7f)
                for (i in entities.indices.reversed()) {
                    if (hypot(x - entities[i].x, y - entities[i].y) <= hitRad) {
                        draggedEntity = entities[i]
                        draggedEntity?.vx = 0f; draggedEntity?.vy = 0f
                        return true
                    }
                }
                if (showClock && dynamicClock && hypot(x - clockX, y - clockY) <= dpToPx(85f)) {
                    draggingClock = true
                    clockVx = 0f; clockVy = 0f
                    return true
                }
                magnetActive = true
                magnetX = x; magnetY = y
            }
            MotionEvent.ACTION_MOVE -> {
                throwVx = x - lastTouchX
                throwVy = y - lastTouchY
                lastTouchX = x; lastTouchY = y
                draggedEntity?.let { it.x = x; it.y = y }
                if (draggingClock) { clockX = x; clockY = y }
                if (magnetActive) { magnetX = x; magnetY = y }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                draggedEntity?.let { e ->
                    if (hypot(throwVx, throwVy) > 2f) {
                        e.vx = throwVx.coerceIn(-35f, 35f)
                        e.vy = throwVy.coerceIn(-35f, 35f)
                        if (hypot(e.vx, e.vy) > boostThreshold) e.boostColor = pickUniqueRainbow(e)
                    } else {
                        val a = Random.nextFloat() * 2f * PI.toFloat()
                        e.vx = cos(a) * baseSpeed; e.vy = sin(a) * baseSpeed
                    }
                }
                if (draggingClock) {
                    if (hypot(throwVx, throwVy) > 2f) {
                        clockVx = throwVx.coerceIn(-35f, 35f)
                        clockVy = throwVy.coerceIn(-35f, 35f)
                        if (hypot(clockVx, clockVy) > boostThreshold) clockBoostColor = pickUniqueRainbow("clock")
                    } else {
                        val a = Random.nextFloat() * 2f * PI.toFloat()
                        clockVx = cos(a) * baseSpeed; clockVy = sin(a) * baseSpeed
                    }
                }
                if (magnetActive) {
                    for (e in entities) {
                        val dx = e.x - magnetX; val dy = e.y - magnetY
                        val d = hypot(dx, dy).coerceAtLeast(1f)
                        if (d < dpToPx(160f)) {
                            e.vx = (dx / d) * 18f; e.vy = (dy / d) * 18f
                            e.boostColor = pickUniqueRainbow(e)
                        }
                    }
                    doVibrate(vibrateMs)
                }
                draggedEntity = null
                draggingClock = false
                magnetActive = false
            }
        }
        return true
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val v = event?.values ?: return
        val mag = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        if (mag > 22f && System.currentTimeMillis() - lastShakeTime > 700L) {
            lastShakeTime = System.currentTimeMillis()
            for (e in entities) {
                val a = Random.nextFloat() * 2f * PI.toFloat()
                val spd = 16f + Random.nextFloat() * 10f
                e.vx = cos(a) * spd; e.vy = sin(a) * spd
                e.boostColor = pickUniqueRainbow(e)
            }
            if (dynamicClock) {
                val a = Random.nextFloat() * 2f * PI.toFloat()
                clockVx = cos(a) * 18f; clockVy = sin(a) * 18f
                clockBoostColor = pickUniqueRainbow("clock")
            }
            doVibrate(45L)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun showSettingsDialog() {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 36, 50, 20)
        }
        fun addBtn(title: String, action: () -> Unit) {
            layout.addView(Button(context).apply { text = title; setOnClickListener { action() } })
        }
        addBtn("🐑 Добавить Барашка") { addBuiltInCharacter(0) }
        addBtn("📀 Добавить DVD") { addBuiltInCharacter(1) }
        addBtn("🐱 Добавить Неон-Кота") { addBuiltInCharacter(2) }
        addBtn("🛸 Добавить НЛО") { addBuiltInCharacter(3) }
        addBtn("🖼️ Загрузить своё фото из галереи") { onRequestGallery() }
        addBtn("🧹 Оставить только 1 персонажа") {
            while (entities.size > 1) entities.removeAt(entities.size - 1)
        }
        layout.addView(Switch(context).apply {
            text = "Показывать часы"; isChecked = showClock
            setOnCheckedChangeListener { _, checked -> showClock = checked }
        })
        layout.addView(Switch(context).apply {
            text = "Подвижные часы (летают и крутятся)"; isChecked = dynamicClock
            setOnCheckedChangeListener { _, checked -> dynamicClock = checked }
        })
        layout.addView(Switch(context).apply {
            text = "Дата и заряд батареи"; isChecked = showMeta
            setOnCheckedChangeListener { _, checked -> showMeta = checked }
        })
        layout.addView(Switch(context).apply {
            text = "Неон-вспышки и радужный шлейф"; isChecked = fxEnabled
            setOnCheckedChangeListener { _, checked -> fxEnabled = checked }
        })
        AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Настройки OLED Kinetic AOD")
            .setView(ScrollView(context).apply { addView(layout) })
            .setPositiveButton("Готово", null)
            .show()
    }
}
