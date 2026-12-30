package com.example.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout: pos(3) + normal(3) + uv(2) = 8 floats per vertex.
 */
class MeshData(
    val vertices: FloatArray,
    val indices: IntArray
)

class GpuMesh(data: MeshData) {
    val vao: Int
    val vbo: Int
    val ibo: Int
    val indexCount: Int = data.indices.size
    private var released = false

    init {
        val vaoArr = IntArray(1)
        val vboArr = IntArray(1)
        val iboArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(1, vboArr, 0)
        GLES30.glGenBuffers(1, iboArr, 0)
        vao = vaoArr[0]
        vbo = vboArr[0]
        ibo = iboArr[0]

        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(data.vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(data.vertices)
                position(0)
            }
        val iBuf: IntBuffer = ByteBuffer.allocateDirect(data.indices.size * 4)
            .order(ByteOrder.nativeOrder()).asIntBuffer().apply {
                put(data.indices)
                position(0)
            }

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, data.indices.size * 4, iBuf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        if (released || indexCount == 0) return
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        if (released) return
        released = true
        GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
        GLES30.glDeleteBuffers(1, intArrayOf(ibo), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
    }
}

object GeometryBuilder {

    private class Builder {
        val verts = ArrayList<Float>(1024)
        val inds = ArrayList<Int>(1024)

        fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float): Int {
            val idx = verts.size / 8
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            verts.add(x); verts.add(y); verts.add(z)
            verts.add(nx / nLen); verts.add(ny / nLen); verts.add(nz / nLen)
            verts.add(u); verts.add(v)
            return idx
        }

        fun addTri(a: Int, b: Int, c: Int) {
            inds.add(a); inds.add(b); inds.add(c)
        }

        fun addQuad(a: Int, b: Int, c: Int, d: Int) {
            addTri(a, b, c)
            addTri(a, c, d)
        }

        fun build(): MeshData = MeshData(verts.toFloatArray(), inds.toIntArray())
    }

    /**
     * Rounded / beveled box built from a subdivided cube projected onto a superellipsoid/chamfer envelope.
     * Avoids harsh raw 90-degree cube silhouettes.
     */
    fun beveledBox(
        width: Float,
        height: Float,
        depth: Float,
        bevel: Float = 0.04f,
        segments: Int = 6
    ): MeshData {
        val b = Builder()
        val hw = width * 0.5f
        val hh = height * 0.5f
        val hd = depth * 0.5f
        val r = bevel.coerceIn(0.002f, minOf(hw, hh, hd) * 0.45f)
        val iw = (hw - r).coerceAtLeast(0.001f)
        val ih = (hh - r).coerceAtLeast(0.001f)
        val id = (hd - r).coerceAtLeast(0.001f)

        data class Face(val u: Vec3, val v: Vec3, val n: Vec3)
        val faces = listOf(
            Face(Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, 1f)),
            Face(Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, -1f)),
            Face(Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f)),
            Face(Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f), Vec3(-1f, 0f, 0f)),
            Face(Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f)),
            Face(Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, -1f, 0f))
        )

        val steps = segments.coerceAtLeast(3)
        for (face in faces) {
            val baseIdx = b.verts.size / 8
            for (iy in 0..steps) {
                val ty = iy.toFloat() / steps
                val sy = ty * 2f - 1f
                for (ix in 0..steps) {
                    val tx = ix.toFloat() / steps
                    val sx = tx * 2f - 1f
                    // Clamp correctly across all axes
                    val px = (face.n.x * hw + face.u.x * sx * hw + face.v.x * sy * hw)
                    val py = (face.n.y * hh + face.u.y * sx * hh + face.v.y * sy * hh)
                    val pz = (face.n.z * hd + face.u.z * sx * hd + face.v.z * sy * hd)
                    val cx = px.coerceIn(-iw, iw)
                    val cy = py.coerceIn(-ih, ih)
                    val cz = pz.coerceIn(-id, id)
                    val dx = px - cx
                    val dy = py - cy
                    val dz = pz - cz
                    val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
                    val nx = dx / len
                    val ny = dy / len
                    val nz = dz / len
                    b.addVertex(
                        cx + nx * r,
                        cy + ny * r,
                        cz + nz * r,
                        nx, ny, nz,
                        tx, 1f - ty
                    )
                }
            }
            val row = steps + 1
            for (iy in 0 until steps) {
                for (ix in 0 until steps) {
                    val i0 = baseIdx + iy * row + ix
                    val i1 = i0 + 1
                    val i2 = i0 + row + 1
                    val i3 = i0 + row
                    b.addQuad(i0, i1, i2, i3)
                }
            }
        }
        return b.build()
    }

    /**
     * Exact lathe geometry around Y axis from (radius, y) profile points.
     * Used for bottles, soda, teacup, samovar, bell, pipe flanges, candle drip, lamp shade.
     */
    fun lathe(
        profile: List<Pair<Float, Float>>,
        radialSegments: Int = 20,
        uvScaleY: Float = 1f,
        wobbleAmp: Float = 0f,
        wobbleSeed: Int = 7
    ): MeshData {
        val b = Builder()
        val segs = radialSegments.coerceAtLeast(8)
        val rings = profile.size
        val twoPi = (2.0 * PI).toFloat()

        // Precompute profile tangents for smooth normals
        val normalsRY = ArrayList<Pair<Float, Float>>(rings)
        for (i in 0 until rings) {
            val prev = profile[(i - 1).coerceAtLeast(0)]
            val next = profile[(i + 1).coerceAtMost(rings - 1)]
            val dr = next.first - prev.first
            val dy = next.second - prev.second
            val len = sqrt(dr * dr + dy * dy).coerceAtLeast(1e-5f)
            normalsRY.add(dy / len to -dr / len)
        }

        for (i in 0 until rings) {
            val (rad, y) = profile[i]
            val (nr, ny) = normalsRY[i]
            val v = (i.toFloat() / (rings - 1).coerceAtLeast(1)) * uvScaleY
            for (j in 0..segs) {
                val u = j.toFloat() / segs
                val theta = u * twoPi
                val c = cos(theta)
                val s = sin(theta)
                val wob = if (wobbleAmp > 0f && rad > 0.002f) {
                    (Math3D.fbm2(c * 2.1f + 3f, y * 5f + s * 2.1f, 2, wobbleSeed) - 0.5f) * wobbleAmp
                } else 0f
                val rr = (rad + wob).coerceAtLeast(0.0005f)
                b.addVertex(rr * c, y, rr * s, nr * c, ny, nr * s, u, 1f - v)
            }
        }

        val row = segs + 1
        for (i in 0 until rings - 1) {
            for (j in 0 until segs) {
                val i0 = i * row + j
                val i1 = i0 + 1
                val i2 = i0 + row + 1
                val i3 = i0 + row
                b.addQuad(i0, i3, i2, i1)
            }
        }
        return b.build()
    }

    /**
     * Organic TubeGeometry along a sequence of 3D points with variable radius per point.
     * Used for pipes, tentacles, roots, hair strands, limbs, ribs, fingers, cane.
     */
    fun tubeAlongCurve(
        points: List<Vec3>,
        radii: List<Float>,
        radialSegments: Int = 10,
        capped: Boolean = true
    ): MeshData {
        val b = Builder()
        val nPts = points.size
        if (nPts < 2) return b.build()
        val segs = radialSegments.coerceAtLeast(5)
        val twoPi = (2.0 * PI).toFloat()

        // Parallel transport frame to prevent twisting
        var tangentPrev = (points[1] - points[0]).normalized()
        var normal = if (abs(tangentPrev.y) < 0.9f) Vec3(0f, 1f, 0f).cross(tangentPrev).normalized()
        else Vec3(1f, 0f, 0f).cross(tangentPrev).normalized()
        var binormal = tangentPrev.cross(normal).normalized()

        for (i in 0 until nPts) {
            val pt = points[i]
            val rad = radii[i.coerceAtMost(radii.size - 1)].coerceAtLeast(0.001f)
            val tangent = when (i) {
                0 -> (points[1] - points[0]).normalized()
                nPts - 1 -> (points[nPts - 1] - points[nPts - 2]).normalized()
                else -> (points[i + 1] - points[i - 1]).normalized()
            }
            val dot = tangentPrev.dot(tangent).coerceIn(-1f, 1f)
            if (dot < 0.9999f) {
                val axis = tangentPrev.cross(tangent)
                if (axis.length() > 1e-5f) {
                    val ax = axis.normalized()
                    val proj = normal.dot(ax)
                    normal = (normal - ax * proj).normalized()
                    binormal = tangent.cross(normal).normalized()
                }
            }
            tangentPrev = tangent
            val v = i.toFloat() / (nPts - 1).coerceAtLeast(1)
            for (j in 0..segs) {
                val u = j.toFloat() / segs
                val theta = u * twoPi
                val c = cos(theta)
                val s = sin(theta)
                val nx = normal.x * c + binormal.x * s
                val ny = normal.y * c + binormal.y * s
                val nz = normal.z * c + binormal.z * s
                b.addVertex(pt.x + nx * rad, pt.y + ny * rad, pt.z + nz * rad, nx, ny, nz, u, v)
            }
        }

        val row = segs + 1
        for (i in 0 until nPts - 1) {
            for (j in 0 until segs) {
                val i0 = i * row + j
                val i1 = i0 + 1
                val i2 = i0 + row + 1
                val i3 = i0 + row
                b.addQuad(i0, i1, i2, i3)
            }
        }

        if (capped) {
            val startPt = points.first()
            val startN = (points[0] - points[1]).normalized()
            val startCenter = b.addVertex(startPt.x, startPt.y, startPt.z, startN.x, startN.y, startN.z, 0.5f, 0.5f)
            for (j in 0 until segs) b.addTri(startCenter, j + 1, j)

            val endPt = points.last()
            val endN = (points[nPts - 1] - points[nPts - 2]).normalized()
            val endCenter = b.addVertex(endPt.x, endPt.y, endPt.z, endN.x, endN.y, endN.z, 0.5f, 0.5f)
            val lastRow = (nPts - 1) * row
            for (j in 0 until segs) b.addTri(endCenter, lastRow + j, lastRow + j + 1)
        }
        return b.build()
    }

    /**
     * Sculpted high-density displaced head sphere with brow ridge, eye sockets, cheekbones,
     * nose bridge, elongated jaw/chin, and subtle organic asymmetry for horror realism.
     */
    fun displacedHead(
        rx: Float = 0.14f,
        ry: Float = 0.18f,
        rz: Float = 0.155f,
        elongation: Float = 1.0f,
        jawWidth: Float = 0.85f,
        socketDepth: Float = 0.025f,
        cheekPop: Float = 0.018f,
        noseSize: Float = 0.028f,
        noiseAmp: Float = 0.008f,
        seed: Int = 19,
        latSegs: Int = 24,
        lonSegs: Int = 28
    ): MeshData {
        val b = Builder()
        val pos = ArrayList<Vec3>((latSegs + 1) * (lonSegs + 1))

        for (i in 0..latSegs) {
            val v = i.toFloat() / latSegs
            val phi = v * PI.toFloat()
            val sinP = sin(phi)
            val cosP = cos(phi)
            for (j in 0..lonSegs) {
                val u = j.toFloat() / lonSegs
                val theta = u * 2f * PI.toFloat() - PI.toFloat() // 0 = +Z front face?
                val nx = sinP * sin(theta)
                val ny = cosP
                val nz = sinP * cos(theta)

                var x = nx * rx
                var y = ny * ry * elongation
                var z = nz * rz

                // Taper lower jaw & pull chin slightly forward
                if (ny < -0.1f) {
                    val jawT = ((-ny - 0.1f) / 0.9f).coerceIn(0f, 1f)
                    x *= Math3D.lerp(1f, jawWidth, jawT)
                    if (nz > 0.25f) z += jawT * 0.025f
                }

                // Cheekbones
                val cheekMask = gaussian2(abs(nx), ny, 0.52f, -0.05f, 0.24f) * (nz.coerceAtLeast(0f))
                x += (if (nx >= 0) 1f else -1f) * cheekMask * cheekPop
                z += cheekMask * cheekPop * 0.65f

                // Brow ridge
                val browMask = gaussian1(ny, 0.30f, 0.12f) * gaussian1(nx, 0f, 0.65f) * (nz.coerceAtLeast(0f))
                z += browMask * 0.022f

                // Recessed eye sockets
                val eyeMask = gaussian2(abs(nx), ny, 0.34f, 0.14f, 0.14f) * (if (nz > 0.2f) 1f else 0f)
                z -= eyeMask * socketDepth

                // Nose bridge & tip
                val noseMask = gaussian1(nx, 0f, 0.12f) * gaussian1(ny, -0.06f, 0.20f) * (if (nz > 0.3f) 1f else 0f)
                z += noseMask * noseSize

                // Mouth furrow / smile crease
                val mouthMask = gaussian1(nx, 0f, 0.42f) * gaussian1(ny, -0.44f, 0.09f) * (if (nz > 0.35f) 1f else 0f)
                z -= mouthMask * 0.015f

                // Cranium subtle surface noise
                val n = (Math3D.fbm2(nx * 3.1f + 4f, ny * 3.1f + nz * 2.2f, 3, seed) - 0.5f) * noiseAmp
                x += nx * n
                y += ny * n
                z += nz * n

                pos.add(Vec3(x, y, z))
            }
        }

        val row = lonSegs + 1
        // Compute vertex normals from neighboring positions
        for (i in 0..latSegs) {
            for (j in 0..lonSegs) {
                val p = pos[i * row + j]
                val pL = pos[i * row + (j - 1).coerceAtLeast(0)]
                val pR = pos[i * row + (j + 1).coerceAtMost(lonSegs)]
                val pU = pos[(i - 1).coerceAtLeast(0) * row + j]
                val pD = pos[(i + 1).coerceAtMost(latSegs) * row + j]
                val n = (pR - pL).cross(pU - pD).normalized()
                b.addVertex(p.x, p.y, p.z, n.x, n.y, n.z, j.toFloat() / lonSegs, i.toFloat() / latSegs)
            }
        }
        for (i in 0 until latSegs) {
            for (j in 0 until lonSegs) {
                val i0 = i * row + j
                val i1 = i0 + 1
                val i2 = i0 + row + 1
                val i3 = i0 + row
                b.addQuad(i0, i3, i2, i1)
            }
        }
        return b.build()
    }

    /**
     * Pleated torn cloth garment skirt/veil/coat hem.
     */
    fun tornClothSkirt(
        topRadius: Float,
        bottomRadius: Float,
        height: Float,
        pleats: Int = 9,
        tearAmp: Float = 0.08f,
        radialSegs: Int = 36,
        heightSegs: Int = 10,
        seed: Int = 41
    ): MeshData {
        val b = Builder()
        val twoPi = (2.0 * PI).toFloat()
        for (i in 0..heightSegs) {
            val v = i.toFloat() / heightSegs
            for (j in 0..radialSegs) {
                val u = j.toFloat() / radialSegs
                val theta = u * twoPi
                val pleatWave = sin(theta * pleats) * 0.045f * v
                val r = Math3D.lerp(topRadius, bottomRadius, v) + pleatWave
                val tear = if (v > 0.65f) {
                    val t = (v - 0.65f) / 0.35f
                    (Math3D.fbm2(cos(theta) * 4f, sin(theta) * 4f, 2, seed) - 0.3f) * tearAmp * t
                } else 0f
                val y = -v * height + tear
                val x = cos(theta) * r
                val z = sin(theta) * r
                val nx = cos(theta)
                val nz = sin(theta)
                b.addVertex(x, y, z, nx, 0.15f, nz, u, v)
            }
        }
        val row = radialSegs + 1
        for (i in 0 until heightSegs) {
            for (j in 0 until radialSegs) {
                val i0 = i * row + j
                val i1 = i0 + 1
                val i2 = i0 + row + 1
                val i3 = i0 + row
                b.addQuad(i0, i3, i2, i1)
            }
        }
        return b.build()
    }

    /**
     * Single crooked uneven tooth (slightly tapered prism cone along +Y or -Y).
     */
    fun tooth(width: Float = 0.012f, height: Float = 0.026f): MeshData {
        return lathe(
            profile = listOf(
                width * 0.1f to 0f,
                width * 0.55f to height * 0.25f,
                width * 0.42f to height * 0.72f,
                0.001f to height
            ),
            radialSegments = 7,
            wobbleAmp = width * 0.12f
        )
    }

    /**
     * Textured quad centered at origin facing +Z.
     */
    fun plane(width: Float, height: Float, uvX: Float = 1f, uvY: Float = 1f): MeshData {
        val b = Builder()
        val hw = width * 0.5f
        val hh = height * 0.5f
        val i0 = b.addVertex(-hw, -hh, 0f, 0f, 0f, 1f, 0f, uvY)
        val i1 = b.addVertex(hw, -hh, 0f, 0f, 0f, 1f, uvX, uvY)
        val i2 = b.addVertex(hw, hh, 0f, 0f, 0f, 1f, uvX, 0f)
        val i3 = b.addVertex(-hw, hh, 0f, 0f, 0f, 1f, 0f, 0f)
        b.addQuad(i0, i1, i2, i3)
        return b.build()
    }

    /**
     * Double-sided floor/wall slab with subtle bevel thickness.
     */
    fun slab(width: Float, thickness: Float, depth: Float): MeshData =
        beveledBox(width, thickness, depth, bevel = minOf(width, thickness, depth) * 0.06f, segments = 3)

    private fun gaussian1(x: Float, mean: Float, sigma: Float): Float {
        val d = (x - mean) / sigma
        return kotlin.math.exp(-0.5f * d * d)
    }

    private fun gaussian2(x: Float, y: Float, mx: Float, my: Float, sigma: Float): Float {
        val dx = (x - mx) / sigma
        val dy = (y - my) / sigma
        return kotlin.math.exp(-0.5f * (dx * dx + dy * dy))
    }
}
