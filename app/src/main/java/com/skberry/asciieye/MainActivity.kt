package com.skberry.asciieye

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var densityValue: TextView
    private lateinit var fpsValue: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = getSharedPreferences("ascii_eye", MODE_PRIVATE)

        densityValue = findViewById(R.id.density_value)
        fpsValue = findViewById(R.id.fps_value)

        findViewById<Button>(R.id.btn_set).setOnClickListener { openPicker() }

        val densityBar = findViewById<SeekBar>(R.id.density_bar)
        densityBar.max = 100
        densityBar.progress = (((prefs.getFloat("density", 1f) - 0.6f) * 100f).toInt()).coerceIn(0, 100)
        densityValue.text = densityLabel(0.6f + densityBar.progress / 100f)
        densityBar.setOnSeekBarChangeListener(object : SimpleSeek() {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                val d = 0.6f + progress / 100f
                prefs.edit().putFloat("density", d).apply()
                densityValue.text = densityLabel(d)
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

    private fun densityLabel(d: Float): String =
        getString(R.string.density_value, d, (100f / d).toInt())

    private fun openPicker() {
        val component = ComponentName(this, EyeWallpaperService::class.java)
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
        try {
            startActivity(direct)
        } catch (e: Exception) {
            try {
                startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            } catch (e2: Exception) {
                // nothing we can do
            }
        }
    }

    private abstract class SimpleSeek : SeekBar.OnSeekBarChangeListener {
        override fun onStartTrackingTouch(bar: SeekBar?) {}
        override fun onStopTrackingTouch(bar: SeekBar?) {}
    }
}
