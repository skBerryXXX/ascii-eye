package com.skberry.asciieye

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class EyeScene : Scene() {

    private var ix = 0f
    private var iy = 0f
    private var o = 1f
    private var sxx = 1f
    private var pup = 0.3f
    private var nextBlink = 2500f
    private var bs = -1f
    private val random = Random(System.nanoTime())

    override fun update() {
        ix = gx * 0.5f + 0.004f * sin(t / 140f)
        iy = gy * 0.24f
        sxx = 1f - 0.22f * abs(gx)
        pup = 0.3f + 0.03f * sin(t / 1500f)
        if (t > nextBlink) {
            bs = t
            nextBlink = t + 2500f + random.nextFloat() * 4000f
        }
        val bb = (t - bs) / 180f
        o = if (bb >= 0f && bb <= 1f) 0.08f + 0.92f * abs(1f - 2f * bb) else 1f
    }

    private fun sq(x: Float) = x * x

    override fun shade(u: Float, v: Float): Float {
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

            val dx = (u - ix) / (0.3f * sxx)
            val dy = (v - iy) / 0.3f
            val rr = hypot(dx, dy)
            if (rr < 1f) {
                val a = atan2(dy, dx)
                val f1 = 0.5f + 0.5f * sin(a * 34f + 4f * sin(a * 7f + rr * 5f))
                val f2 = 0.5f + 0.5f * sin(a * 61f + rr * 9f)
                b = 0.2f + 0.45f * f1 * f2 + 0.25f * exp(-sq((rr - 0.55f) / 0.12f))
                b += 0.14f * (hash(floor(a * 18f), floor(rr * 9f)) - 0.5f) * smooth(0.3f, 0.7f, rr)
                b *= 1f - 0.85f * smooth(0.8f, 1f, rr)
                b *= 1f - 0.25f * smooth(0.55f, 0.8f, rr) * (0.5f + 0.5f * f1)
                b *= smooth(pup - 0.04f, pup + 0.05f, rr)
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
}
