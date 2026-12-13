package com.skberry.asciieye

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class EyeWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = EyeEngine()

    private inner class EyeEngine : Engine(), SensorEventListener {

        private val handler = Handler(Looper.getMainLooper())
        private val random = Random(System.nanoTime())

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E9E9E9")
            typeface = Typeface.MONOSPACE
            textScaleX = 1f
        }

        private var rowV = FloatArray(512)
        private val line = StringBuilder(512)

        private var visible = false
        private var ready = false

        private var w = 0f
        private var h = 0f
        private var wL = 0f
        private var hL = 0f
        private var dpi = 1f
        private var cols = 100
        private var rows = 40
        private var cwL = 1f
        private var chL = 1f
        private var radiusL = 1f
        private var cxL = 0f
        private var cyL = 0f

        private var tx = 0f
        private var ty = 0f
        private var gx = 0f
        private var gy = 0f
        private var ix = 0f
        private var iy = 0f
        private var o = 1f
        private var sx = 1f
        private var pup = 0.3f
        private var last = -9999f
        private var nextBlink = 2500f
        private var bs = -1f
        private var startAt = 0L

        private var tiltX = 0f
        private var tiltY = 0f
        private var tiltOn = true
        private var density = 1f
        private var fps = 30

        private val sensorManager: SensorManager?
            get() = getSystemService(Context.SENSOR_SERVICE) as? SensorManager

        private val accel: Sensor?
            get() = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        private val loop = object : Runnable {
            override fun run() {
                if (!visible) return
                val now = SystemClock.uptimeMillis()
                val t = (now - startAt).toFloat()
                step(t)
                drawNow(t)
                handler.postDelayed(this, delayMs())
            }
        }

        private fun delayMs(): Long = (1000f / fps.toFloat()).toLong().coerceAtLeast(16L)

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            readPrefs()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                readPrefs()
                if (w > 0f && h > 0f) recalc()
                startAt = SystemClock.uptimeMillis()
                if (tiltOn) registerSensor() else unregisterSensor()
                handler.removeCallbacks(loop)
                handler.post(loop)
            } else {
                handler.removeCallbacks(loop)
                unregisterSensor()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            w = width.toFloat()
            h = height.toFloat()
            recalc()
            if (visible) drawNow(currentT())
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(loop)
            unregisterSensor()
            super.onSurfaceDestroyed(holder)
        }

        override fun onTouchEvent(event: MotionEvent) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE,
                MotionEvent.ACTION_POINTER_DOWN -> aim(event.x, event.y)
            }
        }

        override fun onCommand(
            command: String?,
            x: Int,
            y: Int,
            z: Int,
            extras: Bundle?,
            resultRequested: Boolean
        ): Bundle? {
            if (command == "android.wallpaper.tap") {
                if (x >= 0 && y >= 0) aim(x.toFloat(), y.toFloat())
            }
            return super.onCommand(command, x, y, z, extras, resultRequested)
        }

        private fun currentT(): Float = (SystemClock.uptimeMillis() - startAt).toFloat()

        private fun aim(px: Float, py: Float) {
            tx = (px / dpi - cxL) / (wL / 2f)
            ty = (py / dpi - cyL) / (hL / 2f)
            last = currentT()
        }

        private fun readPrefs() {
            val p = getSharedPreferences("ascii_eye", Context.MODE_PRIVATE)
            density = p.getFloat("density", 1f).coerceIn(0.6f, 1.6f)
            fps = p.getInt("fps", 30).coerceIn(10, 60)
            val wantTilt = p.getBoolean("tilt", true)
            if (wantTilt != tiltOn) {
                tiltOn = wantTilt
                if (visible) {
                    if (tiltOn) registerSensor() else unregisterSensor()
                }
            }
        }

        private fun recalc() {
            if (w <= 0f || h <= 0f) {
                ready = false
                return
            }
            dpi = this@EyeWallpaperService.resources.displayMetrics.density.let { if (it > 0f) it else 1f }
            wL = w / dpi
            hL = h / dpi
            cols = (wL / (3.4f * density)).roundToInt().coerceIn(90, 260)
            cwL = wL / cols.toFloat()
            val textSizeL = cwL / 0.6f
            chL = textSizeL * 1.15f
            paint.textSize = textSizeL * dpi
            val mwL = paint.measureText("M") / dpi
            paint.letterSpacing = (cwL - mwL) / textSizeL
            rows = max(1, floor(hL / chL).toInt()).coerceAtMost(400)
            if (rowV.size < rows) rowV = FloatArray(rows)
            radiusL = wL * 0.38f
            cxL = wL / 2f
            cyL = rows * chL / 2f
            for (r in 0 until rows) rowV[r] = ((r + 0.5f) * chL - cyL) / radiusL
            ready = true
        }

        private fun step(t: Float) {
            if (tiltOn) {
                tx = tiltX
                ty = tiltY
                last = t
            }
            if (t - last > 2500f) {
                tx *= 0.97f
                ty *= 0.97f
            }
            tx = tx.coerceIn(-1f, 1f)
            ty = ty.coerceIn(-1f, 1f)
            gx += (tx - gx) * 0.25f
            gy += (ty - gy) * 0.25f
            ix = gx * 0.5f + 0.004f * sin(t / 140f)
            iy = gy * 0.24f
            sx = 1f - 0.22f * abs(gx)
            pup = 0.3f + 0.03f * sin(t / 1500f)
            if (t > nextBlink) {
                bs = t
                nextBlink = t + 2500f + random.nextFloat() * 4000f
            }
            val bb = (t - bs) / 180f
            o = if (bb >= 0f && bb <= 1f) 0.08f + 0.92f * abs(1f - 2f * bb) else 1f
        }

        private fun sq(x: Float) = x * x

        private fun shade(u: Float, v: Float): Float {
            val s = 1f - u * u
            val sp = if (s > 0f) s.toDouble().pow(0.85).toFloat() else 0f
            val up = -0.38f * sp * o + gy * 0.05f
            val lo = 0.27f * sp * o

            if (s > 0f && v > up && v < lo) {
                val eu = v - up
                val el = lo - v
                var b = 0.8f - 0.42f * u * u
                b *= 1f - 0.65f * exp(-eu * 10f)
                b *= 1f - 0.35f * exp(-el * 14f)
                b -= 0.25f * max(0f, -u - 0.7f) * 3f
                if (abs(u) > 0.45f && sin(u * 40f + v * 90f) * sin(u * 70f - v * 50f) > 0.85f) b -= 0.1f
                if (abs(u) > 0.4f && sin(u * 55f - v * 70f) * sin(u * 33f + v * 40f) > 0.8f) b -= 0.09f
                if (u < -0.8f) b = max(b, 0.35f + 0.3f * exp(-sq((u + 0.9f) / 0.08f)))

                val dx = (u - ix) / (0.3f * sx)
                val dy = (v - iy) / 0.3f
                val rr = hypot(dx, dy)
                if (rr < 1f) {
                    val a = atan2(dy, dx)
                    val f1 = 0.5f + 0.5f * sin(a * 34f + 4f * sin(a * 7f + rr * 5f))
                    val f2 = 0.5f + 0.5f * sin(a * 61f + rr * 9f)
                    b = 0.2f + 0.45f * f1 * f2 + 0.25f * exp(-sq((rr - 0.55f) / 0.12f))
                    b += 0.14f * (hash(floor(a * 18f), floor(rr * 9f)) - 0.5f) * sm(0.3f, 0.7f, rr)
                    b *= 1f - 0.85f * sm(0.8f, 1f, rr)
                    b *= 1f - 0.25f * sm(0.55f, 0.8f, rr) * (0.5f + 0.5f * f1)
                    b *= sm(pup - 0.04f, pup + 0.05f, rr)
                    b *= 1f - 0.7f * exp(-eu * 10f)
                    val hd = hypot(u - (ix - 0.12f), v - (iy - 0.12f))
                    if (hd < 0.055f) {
                        b = 1f
                    } else {
                        b += 0.5f * exp(-sq(hd / 0.1f))
                    }
                    b += 0.18f * exp(-sq(hypot(u - (ix + 0.09f), v - (iy + 0.1f)) / 0.08f))
                }
                return b
            }

            val d = if (s > 0f) (if (v < up) up - v else v - lo) else hypot(abs(u) - 1f, v)
            var b = 0f
            if (d < 0.03f && abs(u) < 1.02f) b = 0.8f
            if (v > lo && s > 0f && d >= 0.03f && d < 0.065f) b = 0.38f
            if (v < up && s > 0f && d >= 0.03f && d < 0.055f) b = max(b, 0.5f)
            if (v > lo && s > 0.05f && d < 0.09f) {
                var k2 = (u + (v - lo) * 0.4f * u) * 34f
                k2 -= floor(k2)
                if (k2 < 0.22f && d > 0.03f) b = max(b, 0.45f * (1f - d / 0.09f))
            }
            if (v < up && s > 0.02f && d < 0.2f) {
                var k = (u - (up - v) * 0.7f * u) * 26f
                k -= floor(k)
                val len = 0.08f + 0.1f * sqrt(sp)
                if (d < len && k < 0.3f) b = max(b, 0.75f * (1f - d / len) + 0.2f)
            }
            return b
        }

        private fun hash(x: Float, y: Float): Float {
            val n = sin(x * 127.1f + y * 311.7f) * 43758.5453f
            return n - floor(n)
        }

        private fun sm(a: Float, b: Float, x: Float): Float {
            var k = (x - a) / (b - a)
            k = min(1f, max(0f, k))
            return k * k * (3f - 2f * k)
        }

        private fun render(canvas: Canvas, t: Float) {
            canvas.drawColor(Color.BLACK)
            if (!ready || rows <= 0 || cols <= 0) return
            val fm = paint.fontMetrics
            val vOffset = (fm.ascent + fm.descent) / 2f
            for (r in 0 until rows) {
                val v = rowV[r]
                line.setLength(0)
                var any = false
                for (c in 0 until cols) {
                    val u = ((c + 0.5f) * cwL - cxL) / radiusL
                    val raw = shade(u, v)
                    val b = min(0.999f, max(0f, raw)).pow(0.85f)
                    val ch2 = RAMP[(b * 10f).toInt().coerceIn(0, 9)]
                    if (ch2 != ' ') any = true
                    line.append(ch2)
                }
                if (!any) continue
                val baseline = (r * chL + chL / 2f) * dpi - vOffset
                canvas.drawText(line, 0, line.length, 0f, baseline, paint)
            }
        }

        private fun drawNow(t: Float) {
            if (!visible) return
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas()
                if (canvas != null) render(canvas, t)
            } catch (e: Exception) {
                canvas = null
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas)
                    } catch (e: Exception) {
                        // surface was destroyed mid-frame
                    }
                }
            }
        }

        private fun registerSensor() {
            val sm2 = sensorManager ?: return
            val s = accel ?: return
            try {
                sm2.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME)
            } catch (e: Exception) {
                // sensor unavailable
            }
        }

        private fun unregisterSensor() {
            try {
                sensorManager?.unregisterListener(this)
            } catch (e: Exception) {
                // ignore
            }
        }

        override fun onSensorChanged(event: SensorEvent) {
            val ax = event.values[0]
            val ay = event.values[1]
            val nx = (-ax / 5f).coerceIn(-1f, 1f)
            val ny = (-ay / 5f).coerceIn(-1f, 1f)
            tiltX += (nx - tiltX) * 0.15f
            tiltY += (ny - tiltY) * 0.15f
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        }
    }

    private companion object {
        const val RAMP = " .:-=+*#%@"
    }
}
