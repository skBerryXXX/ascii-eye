package com.skberry.asciieye

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

class AsciiSurface {

    var cols = 0
        private set
    var rows = 0
        private set
    var uHalf = 1f
        private set
    var vHalf = 1f
        private set
    var cellU = 0.02f
        private set
    var cellV = 0.05f
        private set

    private var cwL = 1f
    private var chL = 1f
    private var radiusL = 1f
    private var cxL = 0f
    private var cyL = 0f
    private var rowV = FloatArray(512)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E9E9E9")
        typeface = Typeface.MONOSPACE
    }
    private val line = StringBuilder(512)

    fun configure(wDp: Float, hDp: Float, densityPref: Float) {
        if (wDp <= 1f || hDp <= 1f) {
            cols = 0
            rows = 0
            return
        }
        cols = (wDp / (3.4f * densityPref)).roundToInt().coerceIn(60, 260)
        cwL = wDp / cols.toFloat()
        chL = cwL / 0.6f * 1.15f
        rows = max(1, floor(hDp / chL).toInt()).coerceAtMost(400)
        if (rowV.size < rows) rowV = FloatArray(rows)
        radiusL = wDp * 0.38f
        cxL = wDp / 2f
        cyL = rows * chL / 2f
        uHalf = (wDp / 2f) / radiusL
        vHalf = (hDp / 2f) / radiusL
        cellU = cwL / radiusL
        cellV = chL / radiusL
        for (r in 0 until rows) rowV[r] = ((r + 0.5f) * chL - cyL) / radiusL
    }

    fun bind(scene: Scene) {
        scene.uHalf = uHalf
        scene.vHalf = vHalf
        scene.cellU = cellU
        scene.cellV = cellV
    }

    fun draw(canvas: Canvas, scene: Scene, pxPerDp: Float) {
        canvas.drawColor(Color.BLACK)
        if (cols <= 0 || rows <= 0) return
        val textSizeL = cwL / 0.6f
        paint.textSize = textSizeL * pxPerDp
        val charW = paint.measureText("M")
        paint.letterSpacing = (cwL * pxPerDp - charW) / paint.textSize
        val fm = paint.fontMetrics
        val vOffset = (fm.ascent + fm.descent) / 2f
        val ramp = scene.ramp
        val n = ramp.length
        for (r in 0 until rows) {
            val v = rowV[r]
            line.setLength(0)
            var any = false
            for (c in 0 until cols) {
                val u = ((c + 0.5f) * cwL - cxL) / radiusL
                val raw = scene.shade(u, v)
                val b = min(0.999f, max(0f, if (raw.isNaN()) 0f else raw)).pow(0.85f)
                val ch = ramp[(b * n).toInt().coerceIn(0, n - 1)]
                if (ch != ' ') any = true
                line.append(ch)
            }
            if (!any) continue
            val baseline = (r * chL + chL / 2f) * pxPerDp - vOffset
            canvas.drawText(line, 0, line.length, 0f, baseline, paint)
        }
    }
}
