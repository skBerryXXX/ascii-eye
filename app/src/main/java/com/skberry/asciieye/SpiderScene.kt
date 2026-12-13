package com.skberry.asciieye

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

class SpiderScene : Scene() {

    private var sx = 0.03f
    private var sy = 0.02f
    private var heading = -2.0f
    private var phase = 0f
    private var speed = 0f
    private var outB = 0f
    private var outM = 0f

    private val webR = 1.58f
    private val spokes = 12
    private val webRot = 0.26f
    private val r0 = 0.22f
    private val turns = 6f
    private val bb = (ln(webR / r0) / (2f * PI.toFloat() * turns))

    private val legAngle = floatArrayOf(0.34f, 0.96f, 1.86f, 2.44f)

    override fun update() {
        var tx = gx * 0.70f
        var ty = gy * 0.70f
        if (abs(gx) + abs(gy) < 0.06f) {
            tx += 0.10f * sin(t / 4700f)
            ty += 0.08f * sin(t / 6200f + 1.3f)
        }
        val tr = hypot(tx, ty)
        val k = if (tr > 0.86f) 0.86f / tr else 1f
        tx *= k
        ty *= k

        val dx = tx - sx
        val dy = ty - sy
        val dist = hypot(dx, dy)
        val step = min(1f, dt)
        val sp = min(0.5f, dist * 1.5f) * 0.9f * step
        if (dist > 0.008f) {
            val ux = dx / dist
            val uy = dy / dist
            sx += ux * sp
            sy += uy * sp
            var d = atan2(uy, ux) - heading
            while (d > PI) d -= (2 * PI).toFloat()
            while (d < -PI) d += (2 * PI).toFloat()
            heading += d * min(1f, 3.5f * step)
            speed = sp / max(step, 1e-4f)
        } else {
            speed *= 0.9f
        }
        phase += speed * 24f * step
    }

    private fun segDist(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val vx = bx - ax
        val vy = by - ay
        val wx = px - ax
        val wy = py - ay
        val len = vx * vx + vy * vy
        var tt = if (len > 1e-9f) (wx * vx + wy * vy) / len else 0f
        tt = tt.coerceIn(0f, 1f)
        return hypot(px - (ax + vx * tt), py - (ay + vy * tt))
    }

    private fun web(u: Float, v: Float): Float {
        val r = hypot(u, v)
        if (r > webR * 1.05f) return 0f
        val sway = 0.020f * sin(t / 2300f) + 0.009f * sin(t / 1050f)
        val a = atan2(v, u) + webRot + sway
        val stepA = (2 * PI / spokes).toFloat()
        var f = a / stepA
        f -= floor(f)
        val sag = sin(f * PI.toFloat())

        val arc = min(f, 1f - f) * stepA * r
        var b = 0.26f * gauss(arc, 1.05f * cellV) * (1f - 0.12f * r / webR)

        val lnr = ln(max(r, 1e-4f) / r0)
        val kk = round(lnr / bb - a / (2f * PI.toFloat()))
        val rk = r0 * exp(bb * (a + (2 * PI).toFloat() * kk)) - 0.020f * sag
        if (rk > r0 * 1.25f && rk < webR) {
            val d = abs(r - rk) / sqrt(1f + bb * bb)
            val shimmer = 0.82f + 0.18f * sin(a * 5.5f + t / 2600f)
            b = max(b, 0.22f * gauss(d, 1.00f * cellV) * shimmer * (1f - 0.14f * rk / webR))
        }

        if (r > webR * 0.94f && r < webR * 1.18f) {
            val an = 0.5f + 0.5f * cos(a * 6f + 0.7f)
            if (an > 0.88f) {
                val fade = 1f - smooth(webR * 0.99f, webR * 1.18f, r)
                b = max(b, 0.24f * fade * ((an - 0.88f) / 0.12f).pow(2f))
            }
        }

        for (i in 0 until 4) {
            val ai = webRot + hash(i.toFloat(), 3.1f) * 6.283f
            val ri = r0 + 0.30f + (webR - r0 - 0.36f) * hash(i.toFloat(), 7.7f)
            if (abs(r - ri) > 0.10f) continue
            var da = a - ai
            da -= (2f * PI.toFloat()) * round(da / (2f * PI.toFloat()))
            val d2 = hypot(abs(da) * ri, r - ri)
            b = max(b, 0.95f * gauss(d2, 0.95f * cellV))
        }
        return b
    }

    private fun spider(u: Float, v: Float) {
        val bx = u - sx
        val by = v - sy
        if (abs(bx) > 1.05f || abs(by) > 1.05f) {
            outB = 0f
            outM = 0f
            return
        }
        val ch = cos(heading)
        val sh = sin(heading)
        val fx = bx * ch + by * sh
        val fy = -bx * sh + by * ch
        val sigL = 1.45f * cellV

        var b = 0f
        var m = 0f
        for (i in 0 until 4) {
            for (q in 0..1) {
                val side = if (q == 0) 1f else -1f
                val front = i < 2
                val sw = 0.09f * sin(phase + i * 1.9f + if (side > 0f) 0f else PI.toFloat())
                val a1 = side * legAngle[i] + sw
                val fem = (if (front) 0.30f else 0.25f) + 0.014f * cos(phase + i * 1.6f)
                val tib = (if (front) 0.25f else 0.21f) + 0.016f * sin(phase + i * 2.4f)
                val ax = cos(a1) * 0.075f
                val ay = sin(a1) * 0.075f
                val ex = ax + cos(a1) * fem
                val ey = ay + sin(a1) * fem
                val a2 = a1 - side * (if (front) 1.05f else 0.85f)
                val hx = ex + cos(a2) * tib
                val hy = ey + sin(a2) * tib
                val d = min(
                    segDist(fx, fy, ax, ay, ex, ey),
                    segDist(fx, fy, ex, ey, hx, hy)
                )
                b = max(b, 0.62f * gauss(d, sigL))
                m = max(m, gauss(d, sigL * 1.4f))
                val kd = hypot(fx - ex, fy - ey)
                if (kd < 0.08f) {
                    b = max(b, 0.78f * gauss(kd, 0.055f))
                    m = max(m, gauss(kd, 0.08f))
                }
            }
        }

        val ccx = 0.02f
        val crx = 0.135f
        val cry = 0.110f
        val qh = (fx - ccx) * (fx - ccx) / (crx * crx) + fy * fy / (cry * cry)
        if (qh < 1.6f) {
            var cb = 0.34f + 0.08f * (1f - min(1f, qh))
            cb = max(cb, 0.50f * exp(-((qh - 0.80f) / 0.12f).pow(2f)))
            b = max(b, cb)
            m = max(m, 1f - max(0f, qh - 1.02f))
        }

        val acx = 0.33f
        val arx = 0.250f
        val ary = 0.235f
        val q = (fx - acx) * (fx - acx) / (arx * arx) + fy * fy / (ary * ary)
        if (q < 1.7f) {
            var ab = 0.34f + 0.08f * (1f - min(1f, q))
            val axn = (fx - acx) / arx
            val ayn = fy / ary
            if (abs(axn) < 0.96f) {
                val w = 0.10f + 0.58f * (abs(axn) / 0.96f)
                val hg = (1f - smooth(w * 0.70f, w, abs(ayn))) *
                    smooth(0.03f, 0.12f, abs(axn)) *
                    smooth(0.03f, 0.12f, 1f - abs(axn))
                ab = max(ab, 0.28f + 0.44f * hg)
            }
            ab = max(ab, 0.44f * exp(-((q - 0.90f) / 0.09f).pow(2f)))
            val sp2 = hypot(fx - (acx - 0.10f), fy + 0.125f)
            ab = max(ab, 0.86f * gauss(sp2, 0.070f))
            b = max(b, ab)
            m = max(m, 1f - max(0f, q - 1.02f))
        }

        for (e in 0 until 4) {
            val ex2 = ccx - 0.085f + 0.014f * e
            val ey2 = (if (e % 2 == 0) -1f else 1f) * (0.020f + 0.012f * floor(e / 2f))
            val d = hypot((fx - ex2) / 0.9f, fy - ey2)
            b = max(b, 0.95f * gauss(d, 0.024f))
        }

        outB = b
        outM = m
    }

    override fun shade(u: Float, v: Float): Float {
        val w = web(u, v)
        spider(u, v)
        val m = outM.coerceIn(0f, 1f)
        return w * (1f - m) + outB * m
    }
}
