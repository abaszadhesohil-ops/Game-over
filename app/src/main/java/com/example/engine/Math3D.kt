package com.example.engine

import android.opengl.Matrix
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
}

object Math3D {
    fun identity(out: FloatArray = FloatArray(16)): FloatArray {
        Matrix.setIdentityM(out, 0)
        return out
    }

    fun copy(src: FloatArray, dst: FloatArray) {
        System.arraycopy(src, 0, dst, 0, 16)
    }

    fun multiply(out: FloatArray, a: FloatArray, b: FloatArray) {
        Matrix.multiplyMM(out, 0, a, 0, b, 0)
    }

    fun translate(m: FloatArray, x: Float, y: Float, z: Float) {
        Matrix.translateM(m, 0, x, y, z)
    }

    fun rotate(m: FloatArray, deg: Float, x: Float, y: Float, z: Float) {
        Matrix.rotateM(m, 0, deg, x, y, z)
    }

    fun scale(m: FloatArray, x: Float, y: Float, z: Float) {
        Matrix.scaleM(m, 0, x, y, z)
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun lerpVec(a: Vec3, b: Vec3, t: Float): Vec3 = Vec3(
        lerp(a.x, b.x, t),
        lerp(a.y, b.y, t),
        lerp(a.z, b.z, t)
    )

    fun smoothStep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun catmullRom(p0: Vec3, p1: Vec3, p2: Vec3, p3: Vec3, t: Float): Vec3 {
        val t2 = t * t
        val t3 = t2 * t
        val x = 0.5f * ((2f * p1.x) + (-p0.x + p2.x) * t + (2f * p0.x - 5f * p1.x + 4f * p2.x - p3.x) * t2 + (-p0.x + 3f * p1.x - 3f * p2.x + p3.x) * t3)
        val y = 0.5f * ((2f * p1.y) + (-p0.y + p2.y) * t + (2f * p0.y - 5f * p1.y + 4f * p2.y - p3.y) * t2 + (-p0.y + 3f * p1.y - 3f * p2.y + p3.y) * t3)
        val z = 0.5f * ((2f * p1.z) + (-p0.z + p2.z) * t + (2f * p0.z - 5f * p1.z + 4f * p2.z - p3.z) * t2 + (-p0.z + 3f * p1.z - 3f * p2.z + p3.z) * t3)
        return Vec3(x, y, z)
    }

    // Deterministic value noise for procedural textures & organic vertex displacement
    fun hash2(ix: Int, iy: Int, seed: Int = 13): Float {
        var n = ix * 374761393 + iy * 668265263 + seed * 1442695041
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff).toFloat() / 2147483647f
    }

    fun valueNoise2(x: Float, y: Float, seed: Int = 13): Float {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val fx = x - ix
        val fy = y - iy
        val u = fx * fx * (3f - 2f * fx)
        val v = fy * fy * (3f - 2f * fy)
        val a = hash2(ix, iy, seed)
        val b = hash2(ix + 1, iy, seed)
        val c = hash2(ix, iy + 1, seed)
        val d = hash2(ix + 1, iy + 1, seed)
        return lerp(lerp(a, b, u), lerp(c, d, u), v)
    }

    fun fbm2(x: Float, y: Float, octaves: Int = 4, seed: Int = 13): Float {
        var sum = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            sum += valueNoise2(x * freq, y * freq, seed + i * 31) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2.02f
        }
        return sum / norm
    }

    fun sphericalVec(theta: Float, phi: Float): Vec3 = Vec3(
        sin(phi) * cos(theta),
        cos(phi),
        sin(phi) * sin(theta)
    )
}
