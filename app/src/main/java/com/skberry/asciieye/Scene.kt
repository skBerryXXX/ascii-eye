package com.skberry.asciieye

abstract class Scene(val ramp: String = " .:-=+*#%@") {

    var t = 0f
    var dt = 0.016f
    var gx = 0f
    var gy = 0f
    var uHalf = 1f
    var vHalf = 1f
    var cellU = 0.02f
    var cellV = 0.05f

    open fun update() {}

    abstract fun shade(u: Float, v: Float): Float

    protected fun gauss(d: Float, sigma: Float): Float {
        val x = d / sigma
        return kotlin.math.exp(-x * x)
    }

    protected fun smooth(a: Float, b: Float, x: Float): Float {
        var k = (x - a) / (b - a)
        k = k.coerceIn(0f, 1f)
        return k * k * (3f - 2f * k)
    }

    protected fun hash(x: Float, y: Float): Float {
        val n = kotlin.math.sin(x * 127.1f + y * 311.7f) * 43758.5453f
        return n - kotlin.math.floor(n)
    }
}
