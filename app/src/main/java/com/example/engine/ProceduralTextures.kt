package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES30
import android.opengl.GLUtils
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class PbrTextureSet(
    @Volatile var albedo: Int,
    @Volatile var normal: Int,
    @Volatile var roughness: Int
)

private enum class TexSlot {
    GRAPHIC,
    ALBEDO,
    NORMAL,
    ROUGHNESS
}

private class PendingBitmap(
    val epoch: Int,
    val key: String,
    val slot: TexSlot,
    val bitmap: Bitmap
)

/**
 * Generates full procedural PBR texture triplets (color/albedo, tangent-space normal, roughness)
 * completely in code via heightfields + Sobel normal derivation + fBm noise.
 *
 * Uses non-blocking background CPU generation + time-sliced per-frame GL uploads so
 * onSurfaceCreated() completes in < 2ms (eliminating Android SurfaceSyncGroup 1000ms timeouts)
 * and changing graphics quality never stalls the render thread.
 */
class ProceduralTextures {
    private val textures = ConcurrentHashMap<String, Int>()
    private val pbrSets = ConcurrentHashMap<String, PbrTextureSet>()
    private val pendingQueue = ConcurrentLinkedQueue<PendingBitmap>()
    private val epoch = AtomicInteger(0)
    private val workerActive = AtomicBoolean(false)

    @Volatile private var flatNormalTex = 0
    @Volatile private var midRoughnessTex = 0
    @Volatile private var fallbackBaseTex = 0

    fun get(key: String): Int = textures[key] ?: textures["wood"] ?: fallbackBaseTex

    fun getPbr(key: String): PbrTextureSet {
        return pbrSets[key] ?: PbrTextureSet(get(key), flatNormalTex, midRoughnessTex)
    }

    /**
     * Ultra-fast (< 1ms) fallback texture allocation safe for onSurfaceCreated().
     */
    fun initFastFallbacks() {
        if (flatNormalTex != 0 && midRoughnessTex != 0 && fallbackBaseTex != 0) return
        flatNormalTex = upload(makeSolidTexture(Color.rgb(128, 128, 255)))
        midRoughnessTex = upload(makeSolidTexture(Color.rgb(160, 160, 160)))
        fallbackBaseTex = upload(makeSolidTexture(Color.rgb(54, 42, 34)))
        textures.putIfAbsent("white", upload(makeSolidTexture(Color.WHITE)))
    }

    /**
     * Starts procedural generation of all PBR and graphic textures on a background daemon thread.
     * Existing textures remain bound until replaced smoothly one-by-one on the GL thread.
     */
    fun requestBuildAsync(sizeOverride: Int = 256) {
        val myEpoch = epoch.incrementAndGet()
        drainAndRecyclePending()
        val s = sizeOverride.coerceIn(128, 512)
        workerActive.set(true)

        Thread({
            try {
                fun alive(): Boolean = epoch.get() == myEpoch

                fun enqueueSingle(key: String, bitmap: Bitmap) {
                    if (!alive()) {
                        bitmap.recycle()
                        return
                    }
                    pendingQueue.add(PendingBitmap(myEpoch, key, TexSlot.GRAPHIC, bitmap))
                }

                fun enqueuePbr(key: String, albedoBm: Bitmap, heightMap: FloatArray, roughMap: FloatArray, size: Int, normalStrength: Float) {
                    if (!alive()) {
                        albedoBm.recycle()
                        return
                    }
                    pendingQueue.add(PendingBitmap(myEpoch, key, TexSlot.ALBEDO, albedoBm))
                    val normalBm = deriveNormalMap(heightMap, size, normalStrength)
                    if (!alive()) {
                        normalBm.recycle()
                        return
                    }
                    pendingQueue.add(PendingBitmap(myEpoch, key, TexSlot.NORMAL, normalBm))
                    val roughBm = encodeRoughnessMap(roughMap, size)
                    if (!alive()) {
                        roughBm.recycle()
                        return
                    }
                    pendingQueue.add(PendingBitmap(myEpoch, key, TexSlot.ROUGHNESS, roughBm))
                }

                // Core environment surfaces first so shop looks rich almost immediately
                if (alive()) buildWood("wood", s, Color.rgb(78, 50, 30), Color.rgb(34, 21, 13), scratches = true, ::enqueuePbr)
                if (alive()) buildWood("wood_dark", s, Color.rgb(46, 30, 19), Color.rgb(16, 10, 7), scratches = true, ::enqueuePbr)
                if (alive()) buildFloor("floor", s, ::enqueuePbr)
                if (alive()) buildWallpaper("wallpaper", s, ::enqueuePbr)
                if (alive()) buildRustMetal("rust_metal", s, ::enqueuePbr)
                if (alive()) buildBrass("brass", s, ::enqueuePbr)

                // Crisp emissive signs & FX early
                if (alive()) enqueueSingle("crt_green", makeCrtScreenTexture(s))
                if (alive()) enqueueSingle("neon_sign", makeNeonSignTexture(s))
                if (alive()) enqueueSingle("bloom_halo", makeBloomHaloTexture(128))
                if (alive()) enqueueSingle("steam", makeSoftSmokeTexture(128))
                if (alive()) enqueueSingle("rain_streak", makeRainStreakTexture(64))

                // Glass & fabrics
                if (alive()) buildGlass("fridge_glass", s, Color.rgb(112, 198, 232), Color.rgb(68, 146, 188), alpha = 115, ::enqueuePbr)
                if (alive()) buildGlass("door_glass", s, Color.rgb(42, 68, 92), Color.rgb(20, 34, 48), alpha = 120, ::enqueuePbr)
                if (alive()) buildFabric("coat_wet", s, Color.rgb(28, 35, 42), wet = true, ::enqueuePbr)
                if (alive()) buildFabric("veil_torn", s, Color.rgb(192, 200, 206), wet = true, ::enqueuePbr)
                if (alive()) buildFabric("suit_dark", s, Color.rgb(32, 34, 42), wet = false, ::enqueuePbr)
                if (alive()) buildFabric("fur_dog", s, Color.rgb(74, 54, 40), wet = false, ::enqueuePbr)
                if (alive()) buildFabric("cloth_red", s, Color.rgb(126, 38, 36), wet = false, ::enqueuePbr)

                // Monster skins & porcelain
                if (alive()) buildSkin("skin_pale", s, Color.rgb(172, 164, 156), Color.rgb(100, 92, 96), cracks = false, roughBase = 0.62f, ::enqueuePbr)
                if (alive()) buildSkin("skin_drowned", s, Color.rgb(106, 130, 146), Color.rgb(48, 66, 82), cracks = false, roughBase = 0.34f, ::enqueuePbr)
                if (alive()) buildSkin("skin_salt", s, Color.rgb(218, 214, 206), Color.rgb(118, 114, 108), cracks = true, roughBase = 0.88f, ::enqueuePbr)
                if (alive()) buildSkin("skin_frost", s, Color.rgb(186, 226, 245), Color.rgb(86, 148, 188), cracks = true, roughBase = 0.25f, ::enqueuePbr)
                if (alive()) buildWood("skin_bark", s, Color.rgb(92, 58, 36), Color.rgb(30, 18, 11), scratches = true, ::enqueuePbr)
                if (alive()) buildSkin("porcelain", s, Color.rgb(236, 228, 218), Color.rgb(138, 126, 118), cracks = true, roughBase = 0.18f, ::enqueuePbr)
                if (alive()) buildSkin("label_bread", s, Color.rgb(180, 126, 68), Color.rgb(88, 52, 22), cracks = true, roughBase = 0.86f, ::enqueuePbr)

                // Eyes, portraits, labels
                if (alive()) enqueueSingle("eye_dark", makeEyeIrisTexture(s, Color.rgb(156, 34, 30), Color.rgb(224, 212, 202)))
                if (alive()) enqueueSingle("eye_cold", makeEyeIrisTexture(s, Color.rgb(72, 188, 236), Color.rgb(216, 236, 248)))
                if (alive()) enqueueSingle("eye_amber", makeEyeIrisTexture(s, Color.rgb(228, 154, 40), Color.rgb(238, 228, 206)))
                if (alive()) enqueueSingle("eye_void", makeEyeIrisTexture(s, Color.rgb(16, 12, 22), Color.rgb(138, 130, 138)))
                if (alive()) enqueueSingle("portrait", makeOldPortraitTexture(s))
                if (alive()) enqueueSingle("label_shelf", makeLabelTexture(s, "قفسه"))
                if (alive()) enqueueSingle("label_soda", makeLabelTexture(s, "نوشابه", Color.rgb(168, 24, 30), Color.WHITE))
                if (alive()) enqueueSingle("label_milk", makeLabelTexture(s, "شیر ۱۳۶۷", Color.rgb(228, 234, 238), Color.rgb(22, 48, 88)))
                if (alive()) enqueueSingle("label_can", makeLabelTexture(s, "کنسرو", Color.rgb(152, 86, 46), Color.rgb(245, 232, 202)))
                if (alive()) enqueueSingle("label_battery", makeBatteryTexture(s))
                if (alive()) enqueueSingle("diary_page", makeDiaryPageTexture(s))
            } finally {
                if (epoch.get() == myEpoch) {
                    workerActive.set(false)
                }
            }
        }, "SeventhShift-PBR-Gen").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
            start()
        }
    }

    /**
     * Must be called on the GL thread. Uploads up to [maxPerFrame] ready bitmaps so each
     * frame stays fast and responsive.
     */
    fun uploadPending(maxPerFrame: Int = 4): Boolean {
        val currentEpoch = epoch.get()
        var uploaded = 0
        while (uploaded < maxPerFrame) {
            val item = pendingQueue.poll() ?: break
            if (item.epoch != currentEpoch) {
                item.bitmap.recycle()
                continue
            }
            val texId = upload(item.bitmap)
            when (item.slot) {
                TexSlot.GRAPHIC -> {
                    val prev = textures.put(item.key, texId)
                    if (prev != null && prev != 0 && prev != fallbackBaseTex) {
                        deleteTex(prev)
                    }
                }
                TexSlot.ALBEDO -> {
                    val prevTex = textures.put(item.key, texId)
                    val set = pbrSets.getOrPut(item.key) { PbrTextureSet(texId, flatNormalTex, midRoughnessTex) }
                    val oldSetAlbedo = set.albedo
                    set.albedo = texId
                    if (oldSetAlbedo != 0 && oldSetAlbedo != texId && oldSetAlbedo != fallbackBaseTex) {
                        deleteTex(oldSetAlbedo)
                    } else if (prevTex != null && prevTex != 0 && prevTex != texId && prevTex != fallbackBaseTex) {
                        deleteTex(prevTex)
                    }
                }
                TexSlot.NORMAL -> {
                    val set = pbrSets.getOrPut(item.key) { PbrTextureSet(get(item.key), texId, midRoughnessTex) }
                    val old = set.normal
                    set.normal = texId
                    if (old != 0 && old != flatNormalTex && old != texId) {
                        deleteTex(old)
                    }
                }
                TexSlot.ROUGHNESS -> {
                    val set = pbrSets.getOrPut(item.key) { PbrTextureSet(get(item.key), flatNormalTex, texId) }
                    val old = set.roughness
                    set.roughness = texId
                    if (old != 0 && old != midRoughnessTex && old != texId) {
                        deleteTex(old)
                    }
                }
            }
            uploaded++
        }
        return !workerActive.get() && pendingQueue.isEmpty()
    }

    private fun deleteTex(id: Int) {
        GLES30.glDeleteTextures(1, intArrayOf(id), 0)
    }

    private fun drainAndRecyclePending() {
        while (true) {
            val item = pendingQueue.poll() ?: break
            if (!item.bitmap.isRecycled) item.bitmap.recycle()
        }
    }

    private fun deriveNormalMap(height: FloatArray, size: Int, strength: Float): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val ym = (y - 1 + size) % size
            val yp = (y + 1) % size
            val rowOff = y * size
            val upOff = ym * size
            val dnOff = yp * size
            for (x in 0 until size) {
                val xm = (x - 1 + size) % size
                val xp = (x + 1) % size
                val dx = (height[rowOff + xm] - height[rowOff + xp]) * strength
                val dy = (height[upOff + x] - height[dnOff + x]) * strength
                val invLen = 1.0f / sqrt(dx * dx + dy * dy + 1.0f)
                val r = ((dx * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val g = ((dy * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val b = ((invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                pixels[rowOff + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }

    private fun encodeRoughnessMap(rough: FloatArray, size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (i in rough.indices) {
            val v = (rough[i].coerceIn(0.05f, 1f) * 255f).toInt()
            pixels[i] = Color.rgb(v, v, v)
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }

    private fun buildWood(
        key: String, size: Int, base: Int, dark: Int, scratches: Boolean,
        emit: (String, Bitmap, FloatArray, FloatArray, Int, Float) -> Unit
    ) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        val r1 = Color.red(dark); val g1 = Color.green(dark); val b1 = Color.blue(dark)
        val pixels = IntArray(size * size)
        val knotX = size * 0.63f
        val knotY = size * 0.38f
        for (y in 0 until size) {
            val plankBand = (y % (size / 3))
            val bevelSeam = if (plankBand < 2 || plankBand > (size / 3) - 2) 0.35f else 1f
            for (x in 0 until size) {
                val dxK = (x - knotX) * 0.7f
                val dyK = (y - knotY) * 1.9f
                val kDist = sqrt(dxK * dxK + dyK * dyK) / (size * 0.16f)
                val knotWarp = if (kDist < 2.2f) (1f - (kDist / 2.2f)) * 9.5f else 0f
                val n = Math3D.fbm2(x * 0.022f, y * 0.16f, 4, 21)
                val fine = Math3D.fbm2(x * 0.11f, y * 0.55f, 3, 53)
                val ring = 0.5f + 0.5f * sin(y * 0.21f + n * 8.6f + knotWarp)
                val poreStreak = if (fine > 0.62f) -0.18f else 0.06f
                val knotDark = if (kDist < 0.7f) 0.42f + kDist * 0.55f else 1f
                val grain = ((ring * 0.58f + n * 0.26f + fine * 0.16f + poreStreak) * knotDark * bevelSeam).coerceIn(0f, 1f)
                val idx = y * size + x
                h[idx] = grain
                rm[idx] = Math3D.lerp(0.86f, 0.30f, grain).coerceIn(0.24f, 0.94f)
                val warmBoost = if (grain > 0.68f) 1.12f else 1.0f
                pixels[idx] = Color.rgb(
                    (Math3D.lerp(r1.toFloat(), r0.toFloat(), grain) * warmBoost).toInt().coerceIn(0, 255),
                    (Math3D.lerp(g1.toFloat(), g0.toFloat(), grain) * (if (grain > 0.68f) 1.04f else 1f)).toInt().coerceIn(0, 255),
                    Math3D.lerp(b1.toFloat(), b0.toFloat(), grain).toInt().coerceIn(0, 255)
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        if (scratches) {
            val c = Canvas(bm)
            val deep = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(110, 12, 7, 4)
                strokeWidth = 2.0f
            }
            val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(58, 165, 118, 72)
                strokeWidth = 1.0f
            }
            val rng = Random(42)
            repeat(40) {
                val x = rng.nextFloat() * size
                val y = rng.nextFloat() * size
                val ex = x + rng.nextFloat() * 68f - 34f
                val ey = y + rng.nextFloat() * 14f - 7f
                c.drawLine(x, y, ex, ey, deep)
                c.drawLine(x, y + 1.4f, ex, ey + 1.4f, edge)
            }
            val stain = Paint().apply {
                shader = RadialGradient(size * 0.32f, size * 0.64f, size * 0.30f, Color.argb(82, 12, 8, 6), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            c.drawCircle(size * 0.32f, size * 0.64f, size * 0.30f, stain)
        }
        emit(key, bm, h, rm, size, 4.8f)
    }

    private fun buildFloor(
        key: String, size: Int,
        emit: (String, Bitmap, FloatArray, FloatArray, Int, Float) -> Unit
    ) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        val plankH = (size / 4).coerceAtLeast(8)
        for (y in 0 until size) {
            val localY = y % plankH
            val seamDist = minOf(localY, plankH - localY)
            val isHSeam = seamDist < 2
            val plankIdx = y / plankH
            val xJoint = ((plankIdx * 73 + size / 3) % size)
            for (x in 0 until size) {
                val isVSeam = kotlin.math.abs(x - xJoint) < 2
                val isSeam = isHSeam || isVSeam
                val plankVar = 0.84f + ((plankIdx * 37) % 10) * 0.032f
                val n = Math3D.fbm2((x + plankIdx * 43) * 0.028f, y * 0.18f, 4, 31)
                val grain = (0.5f + 0.5f * sin(y * 0.25f + n * 7.2f)) * 0.68f + n * 0.32f
                val wetPatch = Math3D.fbm2(x * 0.022f, y * 0.022f, 4, 91)
                val damp = ((wetPatch - 0.52f) * 3.4f).coerceIn(0f, 1f)
                val nearNail = (localY in 6..9 || localY in (plankH - 9)..(plankH - 6)) &&
                    (kotlin.math.abs(x - ((xJoint + 8) % size)) < 2 || kotlin.math.abs(x - ((xJoint - 8 + size) % size)) < 2)
                val idx = y * size + x
                h[idx] = when {
                    isSeam -> 0.04f
                    nearNail -> 0.18f
                    else -> grain
                }
                rm[idx] = when {
                    isSeam -> 0.96f
                    nearNail -> 0.35f
                    else -> (Math3D.lerp(0.84f, 0.12f, damp) - grain * 0.10f).coerceIn(0.08f, 0.95f)
                }
                val shade = when {
                    isSeam -> 0.18f
                    nearNail -> 0.26f
                    else -> (0.64f + grain * 0.50f) * plankVar * (1f - damp * 0.28f)
                }
                pixels[idx] = Color.rgb(
                    (78 * shade).toInt().coerceIn(0, 255),
                    (52 * shade).toInt().coerceIn(0, 255),
                    (35 * shade).toInt().coerceIn(0, 255)
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        emit(key, bm, h, rm, size, 5.8f)
    }

    private fun buildWallpaper(
        key: String, size: Int,
        emit: (String, Bitmap, FloatArray, FloatArray, Int, Float) -> Unit
    ) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        val stripePeriod = (size / 10).coerceAtLeast(14)
        for (y in 0 until size) {
            val topStain = ((1f - y.toFloat() / size.toFloat()) - 0.55f).coerceAtLeast(0f) * 1.4f
            for (x in 0 until size) {
                val sx = x % stripePeriod
                val stripe = if (sx < stripePeriod * 0.35f) 0.78f else 1.0f
                val damask = 0.5f + 0.5f * sin(x * 0.26f) * sin(y * 0.26f)
                val motif = if (damask > 0.72f) 1.12f else 0.96f
                val damp = Math3D.fbm2(x * 0.028f, y * 0.032f, 4, 77)
                val peelVal = damp + topStain * 0.26f
                val peel = peelVal > 0.69f
                val peelCurl = peelVal in 0.65f..0.69f
                val idx = y * size + x
                h[idx] = when {
                    peel -> 0.14f + Math3D.fbm2(x * 0.25f, y * 0.25f, 2, 11) * 0.22f
                    peelCurl -> 0.98f
                    else -> (0.68f * stripe + damask * 0.16f)
                }
                rm[idx] = if (peel) 0.95f else 0.80f - (if (damp > 0.56f) 0.22f else 0f)
                val r = when {
                    peel -> 108f * (0.68f + damp * 0.30f)
                    peelCurl -> 132f
                    else -> 50f * stripe * motif * (1f - damp * 0.34f - topStain * 0.24f)
                }
                val g = when {
                    peel -> 96f * (0.68f + damp * 0.30f)
                    peelCurl -> 120f
                    else -> 66f * stripe * motif * (1f - damp * 0.30f - topStain * 0.18f)
                }
                val b = when {
                    peel -> 84f * (0.68f + damp * 0.30f)
                    peelCurl -> 102f
                    else -> 60f * stripe * motif * (1f - damp * 0.28f - topStain * 0.26f)
                }
                pixels[idx] = Color.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        emit(key, bm, h, rm, size, 5.2f)
    }

    private fun buildRustMetal(
        key: String, size: Int,
        emit: (String, Bitmap, FloatArray, FloatArray, Int, Float) -> Unit
    ) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val edgeY = minOf(y, size - 1 - y)
            for (x in 0 until size) {
                val edgeX = minOf(x, size - 1 - x)
                val isPlateSeam = edgeX < 2 || edgeY < 2
                val n = Math3D.fbm2(x * 0.048f, y * 0.048f, 4, 71)
                val drip = Math3D.fbm2(x * 0.16f, y * 0.032f, 3, 29)
                val pit = Math3D.fbm2(x * 0.18f, y * 0.18f, 3, 19)
                val rust = ((n * 0.72f + drip * 0.34f) - 0.38f).times(3.1f).coerceIn(0f, 1f)
                val idx = y * size + x
                val rivet = (edgeY in 6..10 || edgeX in 6..10) && ((x + y) % (size / 6).coerceAtLeast(12) < 4)
                h[idx] = when {
                    isPlateSeam -> 0.08f
                    rivet -> 0.96f
                    else -> (1f - rust * 0.58f) * 0.72f + pit * 0.28f
                }
                rm[idx] = Math3D.lerp(0.20f, 0.94f, rust)
                val metalShade = 0.85f + pit * 0.30f
                val r = if (isPlateSeam) 24f else Math3D.lerp(78f * metalShade, 152f, rust)
                val g = if (isPlateSeam) 26f else Math3D.lerp(86f * metalShade, 66f, rust)
                val b = if (isPlateSeam) 30f else Math3D.lerp(96f * metalShade, 34f, rust)
                pixels[idx] = Color.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        emit(key, bm, h, rm, size, 5.6f)
    }

    private fun buildBrass(
        key: String, size: Int,
        emit: (String, Bitmap, FloatArray, FloatArray, Int, Float) -> Unit
    ) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val brush = Math3D.fbm2(x * 0.02f, y * 0.36f, 3, 55)
                val patina = ((Math3D.fbm2(x * 0.055f, y * 0.055f, 4, 101) - 0.60f) * 3.4f).coerceIn(0f, 1f)
                val t = (0.56f + brush * 0.48f).coerceIn(0f, 1f)
                val idx = y * size + x
                h[idx] = brush * (1f - patina * 0.3f)
                rm[idx] = Math3D.lerp(0.16f, 0.72f, patina)
                val r = Math3D.lerp(242f * t, 66f, patina)
                val g = Math3D.lerp(186f * t, 108f, patina)
                val b = Math3D.lerp(82f * t, 76f, patina)
                pixels[idx] = Color.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        emit(key, bm, h, rm, size, 3.2f)
    }

    private fun buildGlass(
        key: String, size: Int, topCol: Int, botCol: Int, alpha: Int,
        emit: (String, Bitmap, FloatArray, FloatArray, Int, Float) -> Unit
    ) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        val g = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            Color.argb(alpha, Color.red(topCol), Color.green(topCol), Color.blue(topCol)),
            Color.argb(alpha + 32, Color.red(botCol), Color.green(botCol), Color.blue(botCol)),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), Paint().apply { shader = g })
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        for (i in h.indices) {
            val x = i % size; val y = i / size
            val n = Math3D.fbm2(x * 0.065f, y * 0.032f, 3, 12)
            h[i] = n * 0.45f
            rm[i] = Math3D.lerp(0.05f, 0.48f, (n - 0.25f).coerceIn(0f, 1f))
        }
        val streakP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(145, 210, 238, 255); strokeWidth = 2.1f }
        val dropP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 230, 248, 255) }
        val rng = Random(123)
        repeat(56) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            val len = 18f + rng.nextFloat() * 34f
            c.drawLine(x, y, x - 2f, y + len, streakP)
            c.drawCircle(x - 2f, y + len, 2.2f + rng.nextFloat() * 1.6f, dropP)
            val ix = x.toInt().coerceIn(0, size - 1)
            val iy = (y + len).toInt().coerceIn(0, size - 1)
            h[iy * size + ix] = 1.0f
            rm[iy * size + ix] = 0.05f
        }
        emit(key, bm, h, rm, size, 2.8f)
    }

    private fun buildFabric(
        key: String, size: Int, base: Int, wet: Boolean,
        emit: (String, Bitmap, FloatArray, FloatArray, Int, Float) -> Unit
    ) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val twill = sin((x + y) * 1.25f) * 0.5f + 0.5f
                val warp = sin(x * 1.8f) * 0.5f + 0.5f
                val weft = sin(y * 1.8f) * 0.5f + 0.5f
                val weave = twill * 0.45f + warp * 0.28f + weft * 0.27f
                val n = Math3D.fbm2(x * 0.055f, y * 0.055f, 4, 17)
                val idx = y * size + x
                h[idx] = weave * 0.65f + n * 0.35f
                rm[idx] = if (wet) Math3D.lerp(0.20f, 0.78f, n) else Math3D.lerp(0.76f, 0.96f, n)
                val m = (0.72f + weave * 0.34f) * (if (wet) 0.68f + n * 0.38f else 0.84f + n * 0.28f)
                pixels[idx] = Color.rgb(
                    (r0 * m).toInt().coerceIn(0, 255),
                    (g0 * m).toInt().coerceIn(0, 255),
                    (b0 * m).toInt().coerceIn(0, 255)
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        emit(key, bm, h, rm, size, 4.4f)
    }

    private fun buildSkin(
        key: String, size: Int, base: Int, vein: Int, cracks: Boolean, roughBase: Float,
        emit: (String, Bitmap, FloatArray, FloatArray, Int, Float) -> Unit
    ) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        val r1 = Color.red(vein); val g1 = Color.green(vein); val b1 = Color.blue(vein)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = Math3D.fbm2(x * 0.042f, y * 0.042f, 4, 33)
                val pore = Math3D.fbm2(x * 0.32f, y * 0.32f, 3, 61)
                val veinNoise = kotlin.math.abs(Math3D.fbm2(x * 0.07f, y * 0.07f, 3, 97) - 0.5f)
                val veinLine = if (veinNoise < 0.025f) 1f else 0f
                val t = (n * 0.9f + pore * 0.1f - veinLine * 0.38f).coerceIn(0f, 1f)
                val idx = y * size + x
                h[idx] = n * 0.55f + pore * 0.35f + veinLine * 0.25f
                rm[idx] = (roughBase + (pore - 0.5f) * 0.28f - veinLine * 0.12f).coerceIn(0.08f, 0.96f)
                pixels[idx] = Color.rgb(
                    Math3D.lerp(r1.toFloat(), r0.toFloat(), t).toInt(),
                    Math3D.lerp(g1.toFloat(), g0.toFloat(), t).toInt(),
                    Math3D.lerp(b1.toFloat(), b0.toFloat(), t).toInt()
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        if (cracks) {
            val c = Canvas(bm)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(185, 24, 18, 18)
                strokeWidth = 2.2f
            }
            val rng = Random(88)
            repeat(24) {
                var cx = rng.nextFloat() * size
                var cy = rng.nextFloat() * size
                repeat(5) {
                    val nx = cx + rng.nextFloat() * 38f - 19f
                    val ny = cy + rng.nextFloat() * 38f - 19f
                    c.drawLine(cx, cy, nx, ny, p)
                    cx = nx; cy = ny
                }
            }
        }
        emit(key, bm, h, rm, size, if (cracks) 5.8f else 4.2f)
    }

    private fun makeSolidTexture(color: Int): Bitmap {
        val bm = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bm.eraseColor(color)
        return bm
    }

    private fun makeCrtScreenTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(4, 18, 10))
        val glow = Paint().apply {
            shader = RadialGradient(size * 0.5f, size * 0.45f, size * 0.65f, Color.argb(95, 42, 232, 128), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), glow)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 255, 162)
            textSize = size * 0.088f
            typeface = Typeface.MONOSPACE
            setShadowLayer(8f, 0f, 0f, Color.rgb(40, 240, 120))
        }
        c.drawText("SHIFT-7 OS", size * 0.08f, size * 0.18f, p)
        c.drawText("> ORDER PIPE", size * 0.08f, size * 0.36f, p)
        c.drawText("> STATUS: ON", size * 0.08f, size * 0.52f, p)
        c.drawText("> DEBT: 7000", size * 0.08f, size * 0.68f, p)
        c.drawText("> _", size * 0.08f, size * 0.84f, p)
        val scan = Paint().apply { color = Color.argb(65, 0, 0, 0) }
        var y = 0
        while (y < size) {
            c.drawRect(0f, y.toFloat(), size.toFloat(), y + 2f, scan)
            y += 5
        }
        // Subtle diagonal glass glare
        c.drawLine(size * 0.08f, size * 0.88f, size * 0.82f, size * 0.10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 220, 255, 235); strokeWidth = size * 0.07f
        })
        return bm
    }

    private fun makeNeonSignTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(12, 8, 16))
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 255, 118, 72)
            style = Paint.Style.STROKE
            strokeWidth = size * 0.085f
        }
        c.drawRect(size * 0.06f, size * 0.16f, size * 0.94f, size * 0.84f, halo)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 146, 98)
            style = Paint.Style.STROKE
            strokeWidth = size * 0.032f
        }
        c.drawRect(size * 0.06f, size * 0.16f, size * 0.94f, size * 0.84f, border)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(128, 248, 255)
            textSize = size * 0.19f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(10f, 0f, 0f, Color.rgb(58, 220, 255))
        }
        c.drawText("شیفت هفتم", size * 0.5f, size * 0.52f, txt)
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 206, 118)
            textSize = size * 0.115f
            textAlign = Paint.Align.CENTER
            setShadowLayer(6f, 0f, 0f, Color.rgb(255, 140, 50))
        }
        c.drawText("باز است", size * 0.5f, size * 0.72f, sub)
        return bm
    }

    private fun makeEyeIrisTexture(size: Int, irisColor: Int, scleraColor: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(scleraColor)
        val cx = size * 0.5f; val cy = size * 0.5f; val irisR = size * 0.25f
        val veinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 168, 38, 38); strokeWidth = 2f }
        for (i in 0 until 14) {
            val a = i * (360.0 / 14.0) * Math.PI / 180.0
            c.drawLine(cx + cos(a).toFloat() * irisR * 1.1f, cy + sin(a).toFloat() * irisR * 1.1f, cx + cos(a).toFloat() * size * 0.46f, cy + sin(a).toFloat() * size * 0.46f, veinPaint)
        }
        val irisGrad = RadialGradient(cx, cy, irisR, irisColor, Color.rgb(Color.red(irisColor) / 3, Color.green(irisColor) / 3, Color.blue(irisColor) / 3), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, irisR, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = irisGrad })
        c.drawCircle(cx, cy, irisR * 0.48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
        c.drawCircle(cx - irisR * 0.34f, cy - irisR * 0.32f, irisR * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        return bm
    }

    private fun makeOldPortraitTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(54, 44, 34))
        val silhouette = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 16, 13) }
        c.drawCircle(size * 0.5f, size * 0.38f, size * 0.16f, silhouette)
        c.drawOval(size * 0.25f, size * 0.54f, size * 0.75f, size * 1.1f, silhouette)
        val eye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(208, 198, 174) }
        c.drawCircle(size * 0.44f, size * 0.37f, size * 0.025f, eye)
        c.drawCircle(size * 0.56f, size * 0.37f, size * 0.025f, eye)
        return bm
    }

    private fun makeLabelTexture(size: Int, text: String, bg: Int = Color.rgb(220, 204, 174), fg: Int = Color.rgb(38, 26, 18)): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(bg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg; textSize = size * 0.22f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText(text, size * 0.5f, size * 0.56f, p)
        return bm
    }

    private fun makeBatteryTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(28, 30, 34))
        c.drawRect(0f, size * 0.25f, size.toFloat(), size * 0.65f, Paint().apply { color = Color.rgb(222, 152, 44) })
        c.drawText("+", size * 0.5f, size * 0.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = size * 0.2f; textAlign = Paint.Align.CENTER
        })
        return bm
    }

    private fun makeSoftSmokeTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.TRANSPARENT)
        val g = RadialGradient(size * 0.5f, size * 0.5f, size * 0.48f, Color.argb(150, 224, 238, 250), Color.argb(0, 224, 238, 250), Shader.TileMode.CLAMP)
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.48f, Paint().apply { shader = g })
        return bm
    }

    private fun makeBloomHaloTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.TRANSPARENT)
        val g = RadialGradient(
            size * 0.5f, size * 0.5f, size * 0.5f,
            intArrayOf(Color.argb(190, 255, 255, 255), Color.argb(85, 255, 235, 195), Color.argb(0, 255, 220, 150)),
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.5f, Paint().apply { shader = g })
        return bm
    }

    private fun makeRainStreakTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.TRANSPARENT)
        val g = LinearGradient(size * 0.5f, 0f, size * 0.5f, size.toFloat(), Color.argb(0, 180, 224, 255), Color.argb(200, 180, 224, 255), Shader.TileMode.CLAMP)
        c.drawRect(size * 0.44f, 0f, size * 0.56f, size.toFloat(), Paint().apply { shader = g })
        return bm
    }

    private fun makeDiaryPageTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(228, 212, 180))
        val line = Paint().apply { color = Color.argb(95, 118, 88, 58); strokeWidth = 2f }
        for (i in 1..7) {
            val y = i * size / 8f
            c.drawLine(size * 0.08f, y, size * 0.92f, y, line)
        }
        return bm
    }

    private fun upload(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bitmap.recycle()
        return id
    }

    fun release() {
        epoch.incrementAndGet()
        workerActive.set(false)
        drainAndRecyclePending()

        val allIds = mutableSetOf<Int>()
        allIds.addAll(textures.values)
        pbrSets.values.forEach {
            allIds.add(it.albedo); allIds.add(it.normal); allIds.add(it.roughness)
        }
        if (flatNormalTex != 0) allIds.add(flatNormalTex)
        if (midRoughnessTex != 0) allIds.add(midRoughnessTex)
        if (fallbackBaseTex != 0) allIds.add(fallbackBaseTex)
        allIds.remove(0)
        if (allIds.isNotEmpty()) {
            val arr = allIds.toIntArray()
            GLES30.glDeleteTextures(arr.size, arr, 0)
        }
        textures.clear()
        pbrSets.clear()
        flatNormalTex = 0
        midRoughnessTex = 0
        fallbackBaseTex = 0
    }
}
