package com.skberry.asciieye

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

class RainScene : Scene() {

    private var wind = 0f

    private val step = intArrayOf(1, 1, 2)
    private val dens = floatArrayOf(0.22f, 0.17f, 0.13f)
    private val amp = floatArrayOf(0.28f, 0.52f, 0.85f)
    private val speedArr = floatArrayOf(1.1f, 1.6f, 2.2f)
    private val lenArr = floatArrayOf(0.20f, 0.34f, 0.55f)

    override fun update() {
        wind += (gx * 0.25f - wind) * 0.05f
    }

    override fun shade(u: Float, v: Float): Float {
        val x = u - wind
        val col = floor((x + uHalf) / cellU).toInt()
        var b = 0.012f
        for (li in 0 until 3) {
            val st = step[li]
            if (((col % st) + st) % st != 0) continue
            val h = hash(col * 0.77f, li * 13.1f)
            if (h > dens[li]) continue
            val sp = speedArr[li] * (0.75f + 0.5f * hash(col * 1.31f, li * 3.3f + 1f))
            val per = 2.0f / sp
            val tt = t / 1000f / per + h * 10f
            val yp = tt - floor(tt)
            val head = -vHalf + yp * 2f * (vHalf * 1.05f)
            val d = head - v
            if (d >= 0f && d < lenArr[li]) {
                val fade = (1f - d / lenArr[li]).pow(1.3f)
                b = max(b, amp[li] * fade)
            }
        }
        return b
    }
}
