package com.skberry.asciieye

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin

class SpiderScene : Scene() {

    private var sx = 0f
    private var sy = 0f
    private var heading = 1.2f
    private var phase = 0f
    private var speed = 0f
    private var outB = 0f
    private var outM = 0f

    private val webSpokes = 10
    private val webRot = 0.314f
    private val webR = 1.55f

    override fun update() {
        var tx = gx * 0.80f
        var ty = gy * 0.80f
        if (abs(gx) + abs(gy) < 0.06f) {
            tx += 0.10f * sin(t / 4600f)
            ty += 0.08f * sin(t / 6100f + 1.3f)
        }
        val tr = hypot(tx, ty)
        val k = if (tr > 0.95f) 0.95f / tr else 1f
        tx *= k
        ty *= k

        val dx = tx - sx
        val dy = ty - sy
        val dist = hypot(dx, dy)
        val step = min(1f, dt)
        val sp = min(0.5f, dist * 1.6f) * 0.9f * step
        if (dist > 0.008f) {
            val ux = dx / dist
            val uy = dy / dist
            sx += ux * sp
            sy += uy * sp
            var d = atan2(uy, ux) - heading
            while (d > PI) d -= (2 * PI).toFloat()
            while (d < -PI) d += (2 * PI).toFloat()
            heading += d * min(1f, 4f * step)
            speed = sp / max(step, 1e-4f)
        } else {
            speed *= 0.9f
        }
        phase += speed * 26f * step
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
        if (r > webR * 1.02f) return 0f
        val sway = 0.02f * sin(t / 2100f) + 0.01f * sin(t / 900f)
        val a = atan2(v, u) + webRot + sway
        val stepA = (2 * PI / webSpokes).toFloat()
        var f = a / stepA
        f -= floor(f)
        val spokeDist = min(f, 1f - f) * stepA * r
        var b = 0.40f * gauss(spokeDist, 0.62f * cellV) * (1f - 0.18f * r)

        val rings = 4f
        val ringPos = r / webR * rings
        val ringDist = abs(ringPos - round(ringPos)) / rings * webR
        if (r > 0.17f) {
            b = max(b, 0.34f * gauss(ringDist, 0.58f * cellV) * (1f - 0.16f * r))
        }
        return b
    }

    private fun spider(u: Float, v: Float) {
        val bx = u - sx
        val by = v - sy
        if (abs(bx) > 0.95f || abs(by) > 0.95f) {
            outB = 0f
            outM = 0f
            return
        }
        val ch = cos(heading)
        val sh = sin(heading)
        val fx = bx * ch + by * sh
        val fy = -bx * sh + by * ch
        val sigL = 0.78f * cellV

        var b = 0f
        var m = 0f
        for (i in 0 until 4) {
            for (q2 in 0..1) {
                val side = if (q2 == 0) 1f else -1f
                val sw = 0.15f * sin(phase + i * 1.9f + if (side > 0f) 0f else Math.PI.toFloat())
                val a1 = side * (0.42f + i * 0.56f) + sw
                val l1 = 0.30f + (if (i < 2) 0.05f else 0f) + 0.03f * cos(phase + i * 1.6f)
                val axx = cos(a1) * 0.06f
                val ayy = sin(a1) * 0.06f
                val ex = axx + cos(a1) * l1
                val ey = ayy + sin(a1) * l1
                val a2 = a1 - side * 0.16f
                val l2 = 0.25f + (if (i < 2) 0.04f else 0f) + 0.03f * sin(phase + i * 2.4f)
                val hx = ex + cos(a2) * l2
                val hy = ey + sin(a2) * l2
                val d = min(
                    segDist(fx, fy, axx, ayy, ex, ey),
                    segDist(fx, fy, ex, ey, hx, hy)
                )
                val g = gauss(d, sigL)
                b = max(b, 0.62f * g + 0.30f * gauss(d, sigL * 2.6f))
                m = max(m, gauss(d, sigL * 1.5f))
                val kd = hypot(fx - ex, fy - ey)
                if (kd < 0.06f) {
                    b = max(b, 0.80f * gauss(kd, 0.045f))
                    m = max(m, 0.9f * gauss(kd, 0.06f))
                }
            }
        }

        for (pi in 0..1) {
            val sd = if (pi == 0) 1f else -1f
            val pa = -0.34f * sd + 0.05f * sin(phase * 0.9f + pi)
            val pax = cos(pa) * 0.10f
            val pay = sin(pa) * 0.10f
            val pex = cos(pa - 0.40f * sd) * 0.25f
            val pey = sin(pa - 0.40f * sd) * 0.25f
            val pd = segDist(fx, fy, pax, pay, pex, pey)
            b = max(b, 0.58f * gauss(pd, sigL * 0.9f))
            m = max(m, gauss(pd, sigL * 1.4f))
        }

        val abx = fx + 0.125f
        val q = sq(abx / 0.170f) + sq(fy / 0.118f)
        if (q < 2.2f) {
            val core = exp(-q * 1.6f)
            val rim = exp(-sq((q - 0.80f) / 0.28f))
            b = max(b, 0.20f + 0.55f * core + 0.42f * rim)
            m = max(m, 1f - max(0f, q - 1.05f))
        }

        val qh = sq((fx - 0.05f) / 0.082f) + sq(fy / 0.068f)
        if (qh < 1.8f) {
            val core2 = exp(-qh * 1.5f)
            b = max(b, 0.30f + 0.52f * core2)
            m = max(m, 1f - max(0f, qh - 0.95f))
        }

        val ed = hypot(fx - 0.09f, fy + 0.035f)
        b = max(b, 0.95f * gauss(ed, 0.028f))
        m = max(m, 0.9f * gauss(ed, 0.035f))

        outB = b
        outM = m
    }

    private fun sq(x: Float) = x * x

    override fun shade(u: Float, v: Float): Float {
        val w = web(u, v)
        spider(u, v)
        val m = outM.coerceIn(0f, 1f)
        return w * (1f - m) + outB * m
    }
}
