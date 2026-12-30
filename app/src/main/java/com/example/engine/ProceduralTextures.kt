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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class PbrTextureSet(
    val albedo: Int,
    val normal: Int,
    val roughness: Int
)

/**
 * Generates full procedural PBR texture triplets (color/albedo, tangent-space normal, roughness)
 * completely in code via heightfields + Sobel normal derivation + fBm noise.
 * Zero external image files used. Tracks all GL texture handles for clean release().
 */
class ProceduralTextures {
    private val textures = mutableMapOf<String, Int>()
    private val pbrSets = mutableMapOf<String, PbrTextureSet>()
    private var flatNormalTex = 0
    private var midRoughnessTex = 0

    fun get(key: String): Int = textures[key] ?: textures["wood"] ?: 0

    fun getPbr(key: String): PbrTextureSet {
        return pbrSets[key] ?: PbrTextureSet(get(key), flatNormalTex, midRoughnessTex)
    }

    fun initAll(sizeOverride: Int = 256) {
        release()
        val s = sizeOverride.coerceIn(128, 512)

        flatNormalTex = upload(makeSolidTexture(Color.rgb(128, 128, 255)))
        midRoughnessTex = upload(makeSolidTexture(Color.rgb(160, 160, 160)))

        // Full PBR materials with height-derived normal & roughness maps
        registerPbrWood("wood", s, Color.rgb(78, 50, 30), Color.rgb(34, 21, 13), scratches = true)
        registerPbrWood("wood_dark", s, Color.rgb(46, 30, 19), Color.rgb(16, 10, 7), scratches = true)
        registerPbrFloor("floor", s)
        registerPbrWallpaper("wallpaper", s)
        registerPbrRustMetal("rust_metal", s)
        registerPbrBrass("brass", s)
        registerPbrGlass("fridge_glass", s, Color.rgb(112, 198, 232), Color.rgb(68, 146, 188), alpha = 115)
        registerPbrGlass("door_glass", s, Color.rgb(42, 68, 92), Color.rgb(20, 34, 48), alpha = 120)
        registerPbrFabric("coat_wet", s, Color.rgb(28, 35, 42), wet = true)
        registerPbrFabric("veil_torn", s, Color.rgb(192, 200, 206), wet = true)
        registerPbrFabric("suit_dark", s, Color.rgb(32, 34, 42), wet = false)
        registerPbrFabric("fur_dog", s, Color.rgb(74, 54, 40), wet = false)
        registerPbrFabric("cloth_red", s, Color.rgb(126, 38, 36), wet = false)
        registerPbrSkin("skin_pale", s, Color.rgb(172, 164, 156), Color.rgb(100, 92, 96), cracks = false, roughBase = 0.62f)
        registerPbrSkin("skin_drowned", s, Color.rgb(106, 130, 146), Color.rgb(48, 66, 82), cracks = false, roughBase = 0.34f)
        registerPbrSkin("skin_salt", s, Color.rgb(218, 214, 206), Color.rgb(118, 114, 108), cracks = true, roughBase = 0.88f)
        registerPbrSkin("skin_frost", s, Color.rgb(186, 226, 245), Color.rgb(86, 148, 188), cracks = true, roughBase = 0.25f)
        registerPbrWood("skin_bark", s, Color.rgb(92, 58, 36), Color.rgb(30, 18, 11), scratches = true)
        registerPbrSkin("porcelain", s, Color.rgb(236, 228, 218), Color.rgb(138, 126, 118), cracks = true, roughBase = 0.18f)

        // Graphic & FX textures
        textures["crt_green"] = upload(makeCrtScreenTexture(s))
        textures["neon_sign"] = upload(makeNeonSignTexture(s))
        textures["eye_dark"] = upload(makeEyeIrisTexture(s, Color.rgb(156, 34, 30), Color.rgb(224, 212, 202)))
        textures["eye_cold"] = upload(makeEyeIrisTexture(s, Color.rgb(72, 188, 236), Color.rgb(216, 236, 248)))
        textures["eye_amber"] = upload(makeEyeIrisTexture(s, Color.rgb(228, 154, 40), Color.rgb(238, 228, 206)))
        textures["eye_void"] = upload(makeEyeIrisTexture(s, Color.rgb(16, 12, 22), Color.rgb(138, 130, 138)))
        textures["portrait"] = upload(makeOldPortraitTexture(s))
        textures["label_shelf"] = upload(makeLabelTexture(s, "قفسه"))
        textures["label_soda"] = upload(makeLabelTexture(s, "نوشابه", Color.rgb(168, 24, 30), Color.WHITE))
        textures["label_milk"] = upload(makeLabelTexture(s, "شیر ۱۳۶۷", Color.rgb(228, 234, 238), Color.rgb(22, 48, 88)))
        textures["label_can"] = upload(makeLabelTexture(s, "کنسرو", Color.rgb(152, 86, 46), Color.rgb(245, 232, 202)))
        registerPbrSkin("label_bread", s, Color.rgb(180, 126, 68), Color.rgb(88, 52, 22), cracks = true, roughBase = 0.86f)
        textures["label_battery"] = upload(makeBatteryTexture(s))
        textures["steam"] = upload(makeSoftSmokeTexture(128))
        textures["bloom_halo"] = upload(makeBloomHaloTexture(128))
        textures["rain_streak"] = upload(makeRainStreakTexture(64))
        textures["diary_page"] = upload(makeDiaryPageTexture(s))
        textures["white"] = upload(makeSolidTexture(Color.WHITE))
    }

    private fun storePbr(key: String, albedoBm: Bitmap, heightMap: FloatArray, roughMap: FloatArray, size: Int, normalStrength: Float) {
        val albedoId = upload(albedoBm)
        val normalBm = deriveNormalMap(heightMap, size, normalStrength)
        val roughBm = encodeRoughnessMap(roughMap, size)
        val normalId = upload(normalBm)
        val roughId = upload(roughBm)
        textures[key] = albedoId
        pbrSets[key] = PbrTextureSet(albedoId, normalId, roughId)
    }

    private fun deriveNormalMap(height: FloatArray, size: Int, strength: Float): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val ym = (y - 1 + size) % size
            val yp = (y + 1) % size
            for (x in 0 until size) {
                val xm = (x - 1 + size) % size
                val xp = (x + 1) % size
                val hL = height[y * size + xm]
                val hR = height[y * size + xp]
                val hD = height[yp * size + x]
                val hU = height[ym * size + x]
                val dx = (hL - hR) * strength
                val dy = (hU - hD) * strength
                val dz = 1.0f
                val invLen = 1.0f / sqrt(dx * dx + dy * dy + dz * dz)
                val r = ((dx * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val g = ((dy * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val b = ((dz * invLen * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        return bm
    }

    private fun encodeRoughnessMap(rough: FloatArray, size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (i in rough.indices) {
            val v = (rough[i].coerceIn(0.05f, 1f) * 255f).toInt()
            pixels[i] = Color.rgb(v, v, v)
        }
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        return bm
    }

    private fun registerPbrWood(key: String, size: Int, base: Int, dark: Int, scratches: Boolean) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        val r1 = Color.red(dark); val g1 = Color.green(dark); val b1 = Color.blue(dark)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = Math3D.fbm2(x * 0.025f, y * 0.14f, 4, 21)
                val fine = Math3D.fbm2(x * 0.09f, y * 0.45f, 2, 53)
                val ring = 0.5f + 0.5f * sin((y * 0.18f + n * 7.8f))
                val grain = (ring * 0.6f + n * 0.25f + fine * 0.15f).coerceIn(0f, 1f)
                val idx = y * size + x
                h[idx] = grain
                rm[idx] = (0.78f - grain * 0.28f).coerceIn(0.32f, 0.92f)
                pixels[idx] = Color.rgb(
                    Math3D.lerp(r1.toFloat(), r0.toFloat(), grain).toInt(),
                    Math3D.lerp(g1.toFloat(), g0.toFloat(), grain).toInt(),
                    Math3D.lerp(b1.toFloat(), b0.toFloat(), grain).toInt()
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        if (scratches) {
            val c = Canvas(bm)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(72, 18, 10, 6)
                strokeWidth = 1.6f
            }
            val rng = Random(42)
            repeat(34) {
                val x = rng.nextFloat() * size
                val y = rng.nextFloat() * size
                c.drawLine(x, y, x + rng.nextFloat() * 54f - 27f, y + rng.nextFloat() * 14f - 7f, p)
            }
            val stain = Paint().apply {
                shader = RadialGradient(size * 0.34f, size * 0.62f, size * 0.28f, Color.argb(64, 14, 10, 8), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            c.drawCircle(size * 0.34f, size * 0.62f, size * 0.28f, stain)
        }
        storePbr(key, bm, h, rm, size, normalStrength = 3.2f)
    }

    private fun registerPbrFloor(key: String, size: Int) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        val plankH = size / 4
        for (y in 0 until size) {
            val seamDist = minOf(y % plankH, plankH - (y % plankH))
            val isSeam = seamDist < 2
            val plankIdx = y / plankH
            for (x in 0 until size) {
                val n = Math3D.fbm2((x + plankIdx * 37) * 0.03f, y * 0.16f, 4, 31)
                val grain = (0.5f + 0.5f * sin(y * 0.22f + n * 6.5f)) * 0.7f + n * 0.3f
                val wetPatch = Math3D.fbm2(x * 0.025f, y * 0.025f, 3, 91)
                val damp = ((wetPatch - 0.58f) * 3f).coerceIn(0f, 1f)
                val idx = y * size + x
                h[idx] = if (isSeam) 0.05f else grain
                rm[idx] = (Math3D.lerp(0.84f, 0.22f, damp) - grain * 0.12f).coerceIn(0.16f, 0.95f)
                val shade = if (isSeam) 0.22f else (0.65f + grain * 0.45f) * (1f - damp * 0.25f)
                pixels[idx] = Color.rgb(
                    (66 * shade).toInt().coerceIn(0, 255),
                    (46 * shade).toInt().coerceIn(0, 255),
                    (32 * shade).toInt().coerceIn(0, 255)
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        storePbr(key, bm, h, rm, size, normalStrength = 4.6f)
    }

    private fun registerPbrWallpaper(key: String, size: Int) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val stripe = if (x % 24 < 9) 0.85f else 1.0f
                val damp = Math3D.fbm2(x * 0.03f, y * 0.035f, 4, 77)
                val peel = if (damp > 0.68f) 1f else 0f
                val idx = y * size + x
                h[idx] = if (peel > 0.5f) 0.2f else 0.72f * stripe + damp * 0.12f
                rm[idx] = if (peel > 0.5f) 0.95f else 0.82f
                val r = if (peel > 0.5f) (92 * (0.7f + damp * 0.3f)) else (44 * stripe * (1f - damp * 0.32f))
                val g = if (peel > 0.5f) (84 * (0.7f + damp * 0.3f)) else (56 * stripe * (1f - damp * 0.28f))
                val b = if (peel > 0.5f) (76 * (0.7f + damp * 0.3f)) else (52 * stripe * (1f - damp * 0.25f))
                pixels[idx] = Color.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        storePbr(key, bm, h, rm, size, normalStrength = 3.8f)
    }

    private fun registerPbrRustMetal(key: String, size: Int) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = Math3D.fbm2(x * 0.055f, y * 0.055f, 4, 71)
                val pit = Math3D.fbm2(x * 0.14f, y * 0.14f, 3, 19)
                val rust = ((n - 0.38f) * 3.1f).coerceIn(0f, 1f)
                val idx = y * size + x
                h[idx] = (1f - rust * 0.55f) * 0.7f + pit * 0.3f
                rm[idx] = Math3D.lerp(0.28f, 0.92f, rust) // bare steel shiny, rust rough!
                pixels[idx] = Color.rgb(
                    Math3D.lerp(72f, 138f, rust).toInt(),
                    Math3D.lerp(78f, 62f, rust).toInt(),
                    Math3D.lerp(86f, 36f, rust).toInt()
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        storePbr(key, bm, h, rm, size, normalStrength = 4.4f)
    }

    private fun registerPbrBrass(key: String, size: Int) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val brush = Math3D.fbm2(x * 0.025f, y * 0.28f, 3, 55)
                val patina = ((Math3D.fbm2(x * 0.05f, y * 0.05f, 3, 101) - 0.62f) * 3.2f).coerceIn(0f, 1f)
                val t = (0.48f + brush * 0.52f).coerceIn(0f, 1f)
                val idx = y * size + x
                h[idx] = brush
                rm[idx] = Math3D.lerp(0.22f, 0.68f, patina)
                val r = Math3D.lerp(226f * t, 78f, patina)
                val g = Math3D.lerp(170f * t, 96f, patina)
                val b = Math3D.lerp(76f * t, 64f, patina)
                pixels[idx] = Color.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        storePbr(key, bm, h, rm, size, normalStrength = 2.4f)
    }

    private fun registerPbrGlass(key: String, size: Int, topCol: Int, botCol: Int, alpha: Int) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        val g = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            Color.argb(alpha, Color.red(topCol), Color.green(topCol), Color.blue(topCol)),
            Color.argb(alpha + 24, Color.red(botCol), Color.green(botCol), Color.blue(botCol)),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), Paint().apply { shader = g })
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 200, 232, 255); strokeWidth = 2f }
        val rng = Random(123)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        for (i in h.indices) {
            val x = i % size; val y = i / size
            val n = Math3D.fbm2(x * 0.08f, y * 0.04f, 3, 12)
            h[i] = n * 0.4f
            rm[i] = Math3D.lerp(0.06f, 0.42f, (n - 0.3f).coerceIn(0f, 1f))
        }
        repeat(42) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            c.drawLine(x, y, x - 3f, y + 18f + rng.nextFloat() * 24f, p)
        }
        storePbr(key, bm, h, rm, size, normalStrength = 1.6f)
    }

    private fun registerPbrFabric(key: String, size: Int, base: Int, wet: Boolean) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val pixels = IntArray(size * size)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val warp = sin(x * 1.4f) * 0.5f + 0.5f
                val weft = sin(y * 1.4f) * 0.5f + 0.5f
                val weave = (warp * 0.5f + weft * 0.5f)
                val n = Math3D.fbm2(x * 0.06f, y * 0.06f, 3, 17)
                val idx = y * size + x
                h[idx] = weave * 0.7f + n * 0.3f
                rm[idx] = if (wet) Math3D.lerp(0.28f, 0.78f, n) else 0.90f
                val m = (0.78f + weave * 0.28f) * (if (wet) 0.74f + n * 0.32f else 0.88f + n * 0.22f)
                pixels[idx] = Color.rgb(
                    (r0 * m).toInt().coerceIn(0, 255),
                    (g0 * m).toInt().coerceIn(0, 255),
                    (b0 * m).toInt().coerceIn(0, 255)
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        storePbr(key, bm, h, rm, size, normalStrength = 3.0f)
    }

    private fun registerPbrSkin(key: String, size: Int, base: Int, vein: Int, cracks: Boolean, roughBase: Float) {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val h = FloatArray(size * size)
        val rm = FloatArray(size * size)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        val r1 = Color.red(vein); val g1 = Color.green(vein); val b1 = Color.blue(vein)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = Math3D.fbm2(x * 0.045f, y * 0.045f, 4, 33)
                val pore = Math3D.fbm2(x * 0.28f, y * 0.28f, 2, 61)
                val t = n.coerceIn(0f, 1f)
                val idx = y * size + x
                h[idx] = n * 0.65f + pore * 0.35f
                rm[idx] = (roughBase + (pore - 0.5f) * 0.22f).coerceIn(0.1f, 0.96f)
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
                color = Color.argb(155, 34, 26, 24)
                strokeWidth = 2.0f
            }
            val rng = Random(88)
            repeat(18) {
                var cx = rng.nextFloat() * size
                var cy = rng.nextFloat() * size
                repeat(4) {
                    val nx = cx + rng.nextFloat() * 34f - 17f
                    val ny = cy + rng.nextFloat() * 34f - 17f
                    c.drawLine(cx, cy, nx, ny, p)
                    cx = nx; cy = ny
                }
            }
        }
        storePbr(key, bm, h, rm, size, normalStrength = if (cracks) 4.2f else 2.6f)
    }

    private fun makeSolidTexture(color: Int): Bitmap {
        val bm = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bm.eraseColor(color)
        return bm
    }

    private fun makeCrtScreenTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(6, 24, 14))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(80, 248, 148)
            textSize = size * 0.085f
            typeface = Typeface.MONOSPACE
        }
        c.drawText("SHIFT-7 OS", size * 0.08f, size * 0.18f, p)
        c.drawText("> ORDER PIPE", size * 0.08f, size * 0.36f, p)
        c.drawText("> STATUS: ON", size * 0.08f, size * 0.52f, p)
        c.drawText("> DEBT: 7000", size * 0.08f, size * 0.68f, p)
        c.drawText("> _", size * 0.08f, size * 0.84f, p)
        val scan = Paint().apply { color = Color.argb(55, 0, 0, 0) }
        var y = 0
        while (y < size) {
            c.drawRect(0f, y.toFloat(), size.toFloat(), y + 2f, scan)
            y += 5
        }
        return bm
    }

    private fun makeNeonSignTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(14, 10, 18))
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 122, 86)
            style = Paint.Style.STROKE
            strokeWidth = size * 0.045f
        }
        c.drawRect(size * 0.06f, size * 0.16f, size * 0.94f, size * 0.84f, border)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 238, 255)
            textSize = size * 0.18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText("شیفت هفتم", size * 0.5f, size * 0.52f, txt)
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 186, 94)
            textSize = size * 0.11f
            textAlign = Paint.Align.CENTER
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
        val allIds = mutableSetOf<Int>()
        allIds.addAll(textures.values)
        pbrSets.values.forEach {
            allIds.add(it.albedo); allIds.add(it.normal); allIds.add(it.roughness)
        }
        if (flatNormalTex != 0) allIds.add(flatNormalTex)
        if (midRoughnessTex != 0) allIds.add(midRoughnessTex)
        allIds.remove(0)
        if (allIds.isNotEmpty()) {
            val arr = allIds.toIntArray()
            GLES30.glDeleteTextures(arr.size, arr, 0)
        }
        textures.clear()
        pbrSets.clear()
        flatNormalTex = 0
        midRoughnessTex = 0
    }
}
