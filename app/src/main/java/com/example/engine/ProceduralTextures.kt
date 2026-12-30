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
import kotlin.random.Random

/**
 * Generates every single surface texture procedurally via Android Canvas + fBm noise.
 * Zero external PNG/JPG assets used. Tracks all GL texture handles for clean release().
 */
class ProceduralTextures {
    private val textures = mutableMapOf<String, Int>()

    fun get(key: String): Int = textures[key] ?: textures["wood"] ?: 0

    fun initAll(qualityMultiplier: Float = 1f) {
        release()
        val s = (256 * qualityMultiplier).toInt().coerceIn(128, 256)
        textures["wood"] = upload(makeWoodTexture(s, base = Color.rgb(74, 48, 30), dark = Color.rgb(38, 24, 15), scratches = true))
        textures["wood_dark"] = upload(makeWoodTexture(s, base = Color.rgb(42, 28, 19), dark = Color.rgb(18, 11, 8), scratches = true))
        textures["wallpaper"] = upload(makeWallpaperTexture(s))
        textures["floor"] = upload(makeFloorPlanksTexture(s))
        textures["rust_metal"] = upload(makeRustMetalTexture(s))
        textures["brass"] = upload(makeBrassTexture(s))
        textures["crt_green"] = upload(makeCrtScreenTexture(s))
        textures["fridge_glass"] = upload(makeFrostedGlassTexture(s))
        textures["neon_sign"] = upload(makeNeonSignTexture(s))
        textures["skin_pale"] = upload(makeSkinTexture(s, Color.rgb(168, 162, 154), Color.rgb(104, 96, 98), cracks = false))
        textures["skin_drowned"] = upload(makeSkinTexture(s, Color.rgb(108, 128, 142), Color.rgb(54, 72, 86), cracks = false))
        textures["skin_salt"] = upload(makeSkinTexture(s, Color.rgb(212, 208, 200), Color.rgb(122, 118, 112), cracks = true))
        textures["skin_frost"] = upload(makeSkinTexture(s, Color.rgb(185, 224, 242), Color.rgb(92, 152, 190), cracks = true))
        textures["skin_bark"] = upload(makeWoodTexture(s, base = Color.rgb(88, 56, 36), dark = Color.rgb(34, 20, 12), scratches = true))
        textures["porcelain"] = upload(makeSkinTexture(s, Color.rgb(232, 224, 214), Color.rgb(142, 130, 122), cracks = true))
        textures["coat_wet"] = upload(makeFabricTexture(s, Color.rgb(28, 34, 40), wet = true))
        textures["veil_torn"] = upload(makeFabricTexture(s, Color.rgb(188, 198, 204), wet = true))
        textures["suit_dark"] = upload(makeFabricTexture(s, Color.rgb(32, 34, 42), wet = false))
        textures["fur_dog"] = upload(makeFabricTexture(s, Color.rgb(72, 54, 40), wet = false))
        textures["cloth_red"] = upload(makeFabricTexture(s, Color.rgb(124, 40, 38), wet = false))
        textures["eye_dark"] = upload(makeEyeIrisTexture(s, Color.rgb(148, 36, 32), Color.rgb(220, 210, 200)))
        textures["eye_cold"] = upload(makeEyeIrisTexture(s, Color.rgb(76, 178, 224), Color.rgb(215, 232, 245)))
        textures["eye_amber"] = upload(makeEyeIrisTexture(s, Color.rgb(216, 148, 42), Color.rgb(235, 226, 204)))
        textures["eye_void"] = upload(makeEyeIrisTexture(s, Color.rgb(18, 14, 22), Color.rgb(140, 132, 138)))
        textures["portrait"] = upload(makeOldPortraitTexture(s))
        textures["label_shelf"] = upload(makeLabelTexture(s, "قفسه"))
        textures["label_soda"] = upload(makeLabelTexture(s, "نوشابه", Color.rgb(160, 26, 32), Color.WHITE))
        textures["label_milk"] = upload(makeLabelTexture(s, "شیر ۱۳۶۷", Color.rgb(226, 232, 236), Color.rgb(24, 52, 92)))
        textures["label_can"] = upload(makeLabelTexture(s, "کنسرو", Color.rgb(148, 86, 48), Color.rgb(242, 228, 198)))
        textures["label_bread"] = upload(makeSkinTexture(s, Color.rgb(176, 124, 68), Color.rgb(92, 56, 24), cracks = true))
        textures["label_battery"] = upload(makeBatteryTexture(s))
        textures["steam"] = upload(makeSoftSmokeTexture(128))
        textures["rain_streak"] = upload(makeRainStreakTexture(64))
        textures["diary_page"] = upload(makeDiaryPageTexture(s))
        textures["door_glass"] = upload(makeRainyGlassTexture(s))
        textures["white"] = upload(makeSolidTexture(Color.WHITE))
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

    private fun makeSolidTexture(color: Int): Bitmap {
        val bm = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bm.eraseColor(color)
        return bm
    }

    private fun makeWoodTexture(size: Int, base: Int, dark: Int, scratches: Boolean): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        val r1 = Color.red(dark); val g1 = Color.green(dark); val b1 = Color.blue(dark)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = Math3D.fbm2(x * 0.025f, y * 0.14f, 4, 21)
                val ring = 0.5f + 0.5f * sin((y * 0.18f + n * 7.5f))
                val grain = (ring * 0.65f + n * 0.35f).coerceIn(0f, 1f)
                val r = Math3D.lerp(r1.toFloat(), r0.toFloat(), grain).toInt()
                val g = Math3D.lerp(g1.toFloat(), g0.toFloat(), grain).toInt()
                val b = Math3D.lerp(b1.toFloat(), b0.toFloat(), grain).toInt()
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        if (scratches) {
            val c = Canvas(bm)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(65, 22, 12, 8)
                strokeWidth = 1.5f
            }
            val rng = Random(42)
            repeat(28) {
                val x = rng.nextFloat() * size
                val y = rng.nextFloat() * size
                c.drawLine(x, y, x + rng.nextFloat() * 48f - 24f, y + rng.nextFloat() * 14f - 7f, p)
            }
            // Faint damp stain
            val stain = Paint().apply {
                shader = RadialGradient(size * 0.3f, size * 0.65f, size * 0.25f, Color.argb(55, 16, 12, 10), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            c.drawCircle(size * 0.3f, size * 0.65f, size * 0.25f, stain)
        }
        return bm
    }

    private fun makeFloorPlanksTexture(size: Int): Bitmap {
        val bm = makeWoodTexture(size, Color.rgb(58, 40, 28), Color.rgb(24, 16, 11), scratches = true)
        val c = Canvas(bm)
        val seam = Paint().apply { color = Color.argb(180, 12, 8, 6); strokeWidth = 3f }
        for (i in 1 until 4) {
            val y = i * (size / 4f)
            c.drawLine(0f, y, size.toFloat(), y, seam)
        }
        return bm
    }

    private fun makeWallpaperTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(46, 56, 52))
        val stripe = Paint().apply { color = Color.rgb(36, 44, 41) }
        var x = 0f
        while (x < size) {
            c.drawRect(x, 0f, x + 10f, size.toFloat(), stripe)
            x += 26f
        }
        // Water stains & peeling damp patches
        val rng = Random(99)
        repeat(16) {
            val px = rng.nextFloat() * size
            val py = rng.nextFloat() * size
            val rad = 18f + rng.nextFloat() * 44f
            val stain = Paint().apply {
                shader = RadialGradient(px, py, rad, Color.argb(90, 28, 22, 18), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            c.drawCircle(px, py, rad, stain)
        }
        // Torn peel corner revealing plaster
        val plaster = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(88, 82, 74) }
        c.drawRect(size * 0.65f, 0f, size * 0.92f, size * 0.22f, plaster)
        return bm
    }

    private fun makeRustMetalTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = Math3D.fbm2(x * 0.055f, y * 0.055f, 4, 71)
                val rust = ((n - 0.42f) * 3.0f).coerceIn(0f, 1f)
                val r = Math3D.lerp(64f, 128f, rust).toInt()
                val g = Math3D.lerp(70f, 64f, rust).toInt()
                val b = Math3D.lerp(76f, 38f, rust).toInt()
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        return bm
    }

    private fun makeBrassTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = Math3D.fbm2(x * 0.03f, y * 0.1f, 3, 55)
                val t = (0.45f + n * 0.55f).coerceIn(0f, 1f)
                pixels[y * size + x] = Color.rgb(
                    (218 * t).toInt().coerceIn(0, 255),
                    (164 * t).toInt().coerceIn(0, 255),
                    (74 * t).toInt().coerceIn(0, 255)
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        return bm
    }

    private fun makeCrtScreenTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(8, 28, 16))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(84, 240, 148)
            textSize = size * 0.085f
            typeface = Typeface.MONOSPACE
        }
        c.drawText("SHIFT-7 OS", size * 0.08f, size * 0.18f, p)
        c.drawText("> ORDER PIPE", size * 0.08f, size * 0.36f, p)
        c.drawText("> STATUS: ON", size * 0.08f, size * 0.52f, p)
        c.drawText("> DEBT: 7000", size * 0.08f, size * 0.68f, p)
        c.drawText("> _", size * 0.08f, size * 0.84f, p)
        val scan = Paint().apply { color = Color.argb(45, 0, 0, 0) }
        var y = 0
        while (y < size) {
            c.drawRect(0f, y.toFloat(), size.toFloat(), y + 2f, scan)
            y += 5
        }
        return bm
    }

    private fun makeFrostedGlassTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        val g = LinearGradient(0f, 0f, 0f, size.toFloat(), Color.argb(95, 130, 210, 240), Color.argb(140, 82, 160, 200), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), Paint().apply { shader = g })
        // Subtle frost scratches
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 230, 246, 255); strokeWidth = 2f }
        c.drawLine(size * 0.2f, size * 0.3f, size * 0.72f, size * 0.28f, p)
        c.drawLine(size * 0.25f, size * 0.45f, size * 0.62f, size * 0.58f, p)
        return bm
    }

    private fun makeRainyGlassTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.argb(72, 22, 34, 46))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 175, 215, 240); strokeWidth = 2f }
        val rng = Random(123)
        repeat(42) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            c.drawLine(x, y, x - 3f, y + 18f + rng.nextFloat() * 24f, p)
        }
        return bm
    }

    private fun makeNeonSignTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(16, 12, 20))
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 118, 92)
            style = Paint.Style.STROKE
            strokeWidth = size * 0.04f
        }
        c.drawRect(size * 0.06f, size * 0.16f, size * 0.94f, size * 0.84f, border)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(108, 228, 255)
            textSize = size * 0.18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText("شیفت هفتم", size * 0.5f, size * 0.52f, txt)
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 180, 96)
            textSize = size * 0.11f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("باز است", size * 0.5f, size * 0.72f, sub)
        return bm
    }

    private fun makeSkinTexture(size: Int, base: Int, vein: Int, cracks: Boolean): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        val r1 = Color.red(vein); val g1 = Color.green(vein); val b1 = Color.blue(vein)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = Math3D.fbm2(x * 0.045f, y * 0.045f, 4, 33)
                val t = n.coerceIn(0f, 1f)
                pixels[y * size + x] = Color.rgb(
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
                color = Color.argb(145, 38, 30, 28)
                strokeWidth = 2.0f
            }
            val rng = Random(88)
            repeat(16) {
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
        return bm
    }

    private fun makeFabricTexture(size: Int, base: Int, wet: Boolean): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val r0 = Color.red(base); val g0 = Color.green(base); val b0 = Color.blue(base)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val weave = if ((x + y) % 4 < 2) 0.92f else 1.08f
                val n = Math3D.fbm2(x * 0.06f, y * 0.06f, 3, 17)
                val wetDark = if (wet) (0.72f + n * 0.35f) else (0.85f + n * 0.25f)
                val m = weave * wetDark
                pixels[y * size + x] = Color.rgb(
                    (r0 * m).toInt().coerceIn(0, 255),
                    (g0 * m).toInt().coerceIn(0, 255),
                    (b0 * m).toInt().coerceIn(0, 255)
                )
            }
        }
        bm.setPixels(pixels, 0, size, 0, 0, size, size)
        return bm
    }

    private fun makeEyeIrisTexture(size: Int, irisColor: Int, scleraColor: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(scleraColor)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val irisR = size * 0.24f
        val veinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(85, 168, 42, 42); strokeWidth = 2f }
        for (i in 0 until 12) {
            val a = i * 30.0 * Math.PI / 180.0
            c.drawLine(cx + cos(a).toFloat() * irisR * 1.15f, cy + sin(a).toFloat() * irisR * 1.15f, cx + cos(a).toFloat() * size * 0.45f, cy + sin(a).toFloat() * size * 0.45f, veinPaint)
        }
        val irisGrad = RadialGradient(cx, cy, irisR, irisColor, Color.rgb(Color.red(irisColor) / 3, Color.green(irisColor) / 3, Color.blue(irisColor) / 3), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, irisR, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = irisGrad })
        // Pupil
        c.drawCircle(cx, cy, irisR * 0.48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
        // Specular catchlight
        c.drawCircle(cx - irisR * 0.34f, cy - irisR * 0.32f, irisR * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        return bm
    }

    private fun makeOldPortraitTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(58, 48, 38))
        val silhouette = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 20, 16) }
        c.drawCircle(size * 0.5f, size * 0.38f, size * 0.16f, silhouette)
        c.drawOval(size * 0.25f, size * 0.54f, size * 0.75f, size * 1.1f, silhouette)
        val eye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(200, 190, 168) }
        c.drawCircle(size * 0.44f, size * 0.37f, size * 0.024f, eye)
        c.drawCircle(size * 0.56f, size * 0.37f, size * 0.024f, eye)
        return bm
    }

    private fun makeLabelTexture(size: Int, text: String, bg: Int = Color.rgb(220, 204, 174), fg: Int = Color.rgb(38, 26, 18)): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(bg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            textSize = size * 0.22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText(text, size * 0.5f, size * 0.56f, p)
        return bm
    }

    private fun makeBatteryTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(34, 34, 38))
        c.drawRect(0f, size * 0.25f, size.toFloat(), size * 0.65f, Paint().apply { color = Color.rgb(214, 148, 44) })
        c.drawText("+", size * 0.5f, size * 0.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = size * 0.2f; textAlign = Paint.Align.CENTER
        })
        return bm
    }

    private fun makeSoftSmokeTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.TRANSPARENT)
        val g = RadialGradient(size * 0.5f, size * 0.5f, size * 0.48f, Color.argb(145, 220, 236, 248), Color.argb(0, 220, 236, 248), Shader.TileMode.CLAMP)
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.48f, Paint().apply { shader = g })
        return bm
    }

    private fun makeRainStreakTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.TRANSPARENT)
        val g = LinearGradient(size * 0.5f, 0f, size * 0.5f, size.toFloat(), Color.argb(0, 180, 220, 250), Color.argb(190, 180, 220, 250), Shader.TileMode.CLAMP)
        c.drawRect(size * 0.44f, 0f, size * 0.56f, size.toFloat(), Paint().apply { shader = g })
        return bm
    }

    private fun makeDiaryPageTexture(size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        c.drawColor(Color.rgb(228, 212, 182))
        val line = Paint().apply { color = Color.argb(90, 120, 92, 62); strokeWidth = 2f }
        for (i in 1..7) {
            val y = i * size / 8f
            c.drawLine(size * 0.08f, y, size * 0.92f, y, line)
        }
        return bm
    }

    fun release() {
        if (textures.isNotEmpty()) {
            val ids = textures.values.toIntArray()
            GLES30.glDeleteTextures(ids.size, ids, 0)
            textures.clear()
        }
    }
}
