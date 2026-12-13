package com.skberry.asciieye

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.min

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var densityValue: TextView
    private lateinit var fpsValue: TextView

    private class Entry(
        val labelRes: Int,
        val service: Class<out AsciiWallpaperService>,
        val scene: () -> Scene
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = getSharedPreferences("ascii_eye", MODE_PRIVATE)

        densityValue = findViewById(R.id.density_value)
        fpsValue = findViewById(R.id.fps_value)

        buildCards()
        buildSettings()
    }

    private fun entries(): List<Entry> = listOf(
        Entry(R.string.wp_eye, EyeWallpaperService::class.java) { EyeScene() },
        Entry(R.string.wp_spider, SpiderWallpaperService::class.java) { SpiderScene() },
        Entry(R.string.wp_rain, RainWallpaperService::class.java) { RainScene() }
    )

    private fun buildCards() {
        val container = findViewById<LinearLayout>(R.id.cards)
        val dm = resources.displayMetrics
        val wDp = dm.widthPixels / dm.density - 40f
        val hDp = wDp * 0.78f
        for (e in entries()) {
            val item = layoutInflater.inflate(R.layout.item_wallpaper, container, false)
            item.findViewById<TextView>(R.id.title).setText(e.labelRes)
            val preview = item.findViewById<ImageView>(R.id.preview)
            preview.setImageBitmap(renderPreview(e, wDp, hDp))
            item.findViewById<Button>(R.id.apply).setOnClickListener { openPicker(e.service) }
            container.addView(item)
        }
    }

    private fun renderPreview(e: Entry, wDp: Float, hDp: Float): Bitmap {
        val scale = min(2.2f, 720f / wDp)
        val bw = (wDp * scale).toInt().coerceAtLeast(1)
        val bh = (hDp * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val surface = AsciiSurface()
        surface.configure(wDp, hDp, 1.75f)
        val scene = e.scene()
        scene.dt = 0.05f
        scene.t = 3400f
        surface.bind(scene)
        repeat(12) {
            scene.t += 50f
            scene.update()
        }
        surface.draw(Canvas(bmp), scene, scale)
        return bmp
    }

    private fun buildSettings() {
        val densityBar = findViewById<SeekBar>(R.id.density_bar)
        densityBar.max = 100
        densityBar.progress = ((prefs.getFloat("density", 1f) - 0.6f) * 100f).toInt().coerceIn(0, 100)
        densityValue.text = getString(R.string.density_value, 0.6f + densityBar.progress / 100f)
        densityBar.setOnSeekBarChangeListener(object : SimpleSeek() {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                val d = 0.6f + progress / 100f
                prefs.edit().putFloat("density", d).apply()
                densityValue.text = getString(R.string.density_value, d)
            }
        })

        val fpsBar = findViewById<SeekBar>(R.id.fps_bar)
        fpsBar.max = 50
        fpsBar.progress = (prefs.getInt("fps", 30) - 10).coerceIn(0, 50)
        fpsValue.text = getString(R.string.fps_value, prefs.getInt("fps", 30))
        fpsBar.setOnSeekBarChangeListener(object : SimpleSeek() {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                val f = progress + 10
                prefs.edit().putInt("fps", f).apply()
                fpsValue.text = getString(R.string.fps_value, f)
            }
        })

        val tilt = findViewById<CheckBox>(R.id.tilt_check)
        tilt.isChecked = prefs.getBoolean("tilt", true)
        tilt.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("tilt", checked).apply()
        }
    }

    private fun openPicker(service: Class<out AsciiWallpaperService>) {
        val component = ComponentName(this, service)
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
        try {
            startActivity(direct)
        } catch (e: Exception) {
            try {
                startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            } catch (e2: Exception) {
                // nothing else we can do
            }
        }
    }

    private abstract class SimpleSeek : SeekBar.OnSeekBarChangeListener {
        override fun onStartTrackingTouch(bar: SeekBar?) {}
        override fun onStopTrackingTouch(bar: SeekBar?) {}
    }
}
