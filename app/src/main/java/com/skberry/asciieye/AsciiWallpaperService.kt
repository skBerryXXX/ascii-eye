package com.skberry.asciieye

import android.content.Context
import android.graphics.Canvas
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

abstract class AsciiWallpaperService : WallpaperService() {

    protected abstract fun createScene(): Scene

    override fun onCreateEngine(): Engine = AsciiEngine()

    private inner class AsciiEngine : Engine(), SensorEventListener {

        private val handler = Handler(Looper.getMainLooper())
        private val surface = AsciiSurface()
        private val scene = createScene()

        private var visible = false
        private var wPx = 0
        private var hPx = 0
        private var dpi = 1f

        private var tx = 0f
        private var ty = 0f
        private var gx = 0f
        private var gy = 0f
        private var lastInput = -9999f

        private var startAt = 0L
        private var lastFrameAt = 0L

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
                var dt = (now - lastFrameAt) / 1000f
                lastFrameAt = now
                if (dt <= 0f || dt > 0.5f) dt = 1f / fps
                step(t, dt)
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
                if (wPx > 0 && hPx > 0) resize()
                startAt = SystemClock.uptimeMillis()
                lastFrameAt = startAt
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
            wPx = width
            hPx = height
            resize()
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
            if (command == "android.wallpaper.tap" && x >= 0 && y >= 0) {
                aim(x.toFloat(), y.toFloat())
            }
            return super.onCommand(command, x, y, z, extras, resultRequested)
        }

        private fun currentT(): Float = (SystemClock.uptimeMillis() - startAt).toFloat()

        private fun resize() {
            if (wPx <= 0 || hPx <= 0) return
            dpi = this@AsciiWallpaperService.resources.displayMetrics.density.let { if (it > 0f) it else 1f }
            surface.configure(wPx / dpi, hPx / dpi, density)
            surface.bind(scene)
        }

        private fun aim(px: Float, py: Float) {
            tx = ((px / dpi) / (wPx / dpi) - 0.5f) * 2f
            ty = ((py / dpi) / (hPx / dpi) - 0.5f) * 2f
            lastInput = currentT()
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

        private fun step(t: Float, dt: Float) {
            if (tiltOn) {
                tx = tiltX
                ty = tiltY
                lastInput = t
            }
            if (t - lastInput > 2500f) {
                tx *= 0.97f
                ty *= 0.97f
            }
            tx = tx.coerceIn(-1f, 1f)
            ty = ty.coerceIn(-1f, 1f)
            gx += (tx - gx) * 0.25f
            gy += (ty - gy) * 0.25f

            scene.t = t
            scene.dt = dt
            scene.gx = gx
            scene.gy = gy
            scene.update()
        }

        private fun drawNow(t: Float) {
            if (!visible) return
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas()
                if (canvas != null) surface.draw(canvas, scene, dpi)
            } catch (e: Exception) {
                canvas = null
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas)
                    } catch (e: Exception) {
                        // surface destroyed mid-frame
                    }
                }
            }
        }

        private fun registerSensor() {
            val sm = sensorManager ?: return
            val s = accel ?: return
            try {
                sm.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME)
            } catch (e: Exception) {
                // no accelerometer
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
            if (abs(event.values[2]) > 100f) {
                // ignore bogus samples
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        }
    }
}

class EyeWallpaperService : AsciiWallpaperService() {
    override fun createScene(): Scene = EyeScene()
}

class SpiderWallpaperService : AsciiWallpaperService() {
    override fun createScene(): Scene = SpiderScene()
}

class RainWallpaperService : AsciiWallpaperService() {
    override fun createScene(): Scene = RainScene()
}
