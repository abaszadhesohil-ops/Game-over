package com.example.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.CustomerState
import com.example.game.GameMode
import com.example.game.GameSnapshot
import com.example.game.GameStateMachine
import com.example.game.GraphicsQuality
import com.example.game.MonsterAnimMode
import com.example.game.ShopZone
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.sin

class GameRenderer(private val stateMachine: GameStateMachine) : GLSurfaceView.Renderer {
    val camera = CameraRig()

    private lateinit var shader: ShaderProgram
    private val textures = ProceduralTextures()
    private val meshCache = MeshCache()
    private lateinit var itemFactory: ItemMeshFactory
    private lateinit var shop: ShopNodes
    private lateinit var monsterBuilder: MonsterBuilder

    private val monsterRigs = mutableMapOf<Int, MonsterRig>()
    private val viewerItems = mutableMapOf<String, SceneNode>()
    private var viewerPedestal: SceneNode? = null

    private fun getViewerPedestal(): SceneNode {
        viewerPedestal?.let { return it }
        return SceneNode("pedestal").apply {
            mesh = meshCache.getOrCreate("viewer_pedestal") {
                GeometryBuilder.lathe(listOf(0.001f to 0f, 1.05f to 0f, 1.12f to 0.08f, 0.96f to 0.14f, 0.001f to 0.15f), 28)
            }
            material = SceneMaterial("wood_dark", floatArrayOf(0.85f, 0.78f, 0.72f), roughness = 0.5f)
        }.also { viewerPedestal = it }
    }

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val identityMat = Math3D.identity()
    private val mvpScratch = FloatArray(16)
    private val normalMatScratch = FloatArray(9)
    private val invScratch = FloatArray(16)

    private var uMvp = -1; private var uModel = -1; private var uNormalMat = -1
    private var uBaseColor = -1; private var uEmissive = -1; private var uAlpha = -1
    private var uRoughness = -1; private var uWarpAmp = -1; private var uTex = -1
    private var uNormalMap = -1; private var uRoughMap = -1; private var uUsePbrMaps = -1
    private var uShadowPos = -1; private var uShadowRadius = -1
    private var uTime = -1; private var uCameraPos = -1; private var uCameraDir = -1
    private var uFlashlightOn = -1; private var uAmbient = -1
    private var uFogColor = -1; private var uFogDensity = -1
    private var uLightCount = -1; private var uLightPos = -1
    private var uLightColor = -1; private var uLightRadius = -1

    private var time = 0f
    private var lastFrameNs = System.nanoTime()
    private var currentQuality = GraphicsQuality.MEDIUM
    private var initStep = 0 // 0=first clear, 1=shader+async textures, 2=scene meshes, 3=ready
    private var initialized = false

    private fun texSizeFor(q: GraphicsQuality): Int = when (q) {
        GraphicsQuality.LOW -> 128
        GraphicsQuality.MEDIUM -> 256
        GraphicsQuality.HIGH -> 512
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glClearColor(0.03f, 0.045f, 0.07f, 1f)

        // Reset staged boot cleanly (handles EGL context recreation)
        initialized = false
        initStep = 0
        textures.release()
        meshCache.releaseAll()
        monsterRigs.clear()
        viewerItems.clear()
        viewerPedestal = null
        textures.initFastFallbacks()
    }

    private fun bindUniforms() {
        uMvp = shader.uniform("uMVP")
        uModel = shader.uniform("uModel")
        uNormalMat = shader.uniform("uNormalMat")
        uBaseColor = shader.uniform("uBaseColor")
        uEmissive = shader.uniform("uEmissive")
        uAlpha = shader.uniform("uAlpha")
        uRoughness = shader.uniform("uRoughness")
        uWarpAmp = shader.uniform("uWarpAmp")
        uTex = shader.uniform("uTex")
        uNormalMap = shader.uniform("uNormalMap")
        uRoughMap = shader.uniform("uRoughMap")
        uUsePbrMaps = shader.uniform("uUsePbrMaps")
        uShadowPos = shader.uniform("uShadowPos")
        uShadowRadius = shader.uniform("uShadowRadius")
        uTime = shader.uniform("uTime")
        uCameraPos = shader.uniform("uCameraPos")
        uCameraDir = shader.uniform("uCameraDir")
        uFlashlightOn = shader.uniform("uFlashlightOn")
        uAmbient = shader.uniform("uAmbient")
        uFogColor = shader.uniform("uFogColor")
        uFogDensity = shader.uniform("uFogDensity")
        uLightCount = shader.uniform("uLightCount")
        uLightPos = shader.uniform("uLightPos")
        uLightColor = shader.uniform("uLightColor")
        uLightRadius = shader.uniform("uLightRadius")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        val fov = if (aspect > 1.05f) 46f else 58f
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.1f, 38f)
    }

    private fun getMonsterRig(id: Int): MonsterRig {
        return monsterRigs.getOrPut(id) { monsterBuilder.build(id) }
    }

    private fun getViewerItem(id: String): SceneNode {
        return viewerItems.getOrPut(id) { itemFactory.buildItem(id) }
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!initialized) {
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            when (initStep) {
                0 -> {
                    // Deliver an instant valid frame so SurfaceSyncGroup completes well under 1000ms
                    initStep = 1
                }
                1 -> {
                    shader = ShaderProgram(ShaderProgram.MAIN_VERTEX, ShaderProgram.MAIN_FRAGMENT)
                    bindUniforms()
                    currentQuality = stateMachine.snapshot.value.settings.graphicsQuality
                    textures.requestBuildAsync(texSizeFor(currentQuality))
                    initStep = 2
                }
                2 -> {
                    itemFactory = ItemMeshFactory(meshCache)
                    shop = ShopBuilder(meshCache, itemFactory).build()
                    monsterBuilder = MonsterBuilder(meshCache)
                    textures.uploadPending(maxPerFrame = 4)
                    initStep = 3
                    initialized = true
                    lastFrameNs = System.nanoTime()
                }
            }
            return
        }

        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
        lastFrameNs = now
        time += dt

        val snap = stateMachine.snapshot.value
        if (snap.settings.graphicsQuality != currentQuality) {
            currentQuality = snap.settings.graphicsQuality
            textures.requestBuildAsync(texSizeFor(currentQuality))
        }
        textures.uploadPending(maxPerFrame = 4)

        camera.lookYaw = stateMachine.cameraYawLook
        camera.lookPitch = stateMachine.cameraPitchLook

        when (snap.mode) {
            GameMode.MODEL_VIEWER -> renderModelViewer(snap)
            GameMode.SCARE -> renderScareFrame(snap, dt)
            GameMode.ENDING -> renderEndingFrame(snap, dt)
            else -> renderShopFrame(snap, dt)
        }
    }

    private fun renderModelViewer(snap: GameSnapshot) {
        GLES30.glClearColor(0.06f, 0.075f, 0.10f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        shader.use()

        camera.setModelViewerCamera()
        val p = camera.pos
        val t = camera.target
        Matrix.setLookAtM(viewMatrix, 0, p.x, p.y, p.z, t.x, t.y, t.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        uploadStudioLights(p, (t - p).normalized())
        val pedestal = getViewerPedestal()
        pedestal.setPos(0f, -0.05f, 0f)
        pedestal.updateWorld(identityMat)
        drawTree(pedestal, false)

        if (snap.viewerIsMonster) {
            val rig = getMonsterRig(snap.viewerMonsterId)
            rig.root.setPos(0f, 0.08f, 0f)
            rig.root.setRot(0f, 0f, 0f)
            MonsterAnimator.animate(
                rig,
                snap.viewerAnimMode,
                time,
                sin(time * 0.8f) * 20f,
                sin(time * 0.5f) * 6f,
                isSpeaking = snap.viewerAnimMode == MonsterAnimMode.TALK
            )
            rig.root.updateWorld(identityMat)
            drawTree(rig.root, false)
            drawTree(rig.root, true)
        } else {
            val itemNode = getViewerItem(snap.viewerItemId)
            itemNode.setPos(0f, 0.65f + sin(time * 1.8f) * 0.08f, 0f)
            itemNode.setRot(0f, time * 28f, 0f)
            itemNode.setUniformScale(3.6f)
            itemNode.updateWorld(identityMat)
            drawTree(itemNode, false)
            drawTree(itemNode, true)
        }
    }

    private fun renderScareFrame(snap: GameSnapshot, dt: Float) {
        val mId = snap.activeScareMonsterId ?: 1
        val rig = getMonsterRig(mId)
        val pNorm = snap.activeScareProgress

        // Subtle dark crimson fog unless reduceFlashing is enabled
        val flash = if (snap.settings.reduceFlashing) 0.1f else (sin(time * 38f) * 0.5f + 0.5f) * 0.25f
        GLES30.glClearColor(0.08f + flash * 0.2f, 0.02f, 0.03f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        shader.use()

        val camZ = Math3D.lerp(1.55f, 0.72f, pNorm)
        val shake = stateMachine.cameraShakeAmount
        val cx = sin(time * 62f) * 0.09f * shake
        val cy = 1.62f + sin(time * 54f) * 0.07f * shake
        Matrix.setLookAtM(viewMatrix, 0, cx, cy, camZ, 0f, 1.58f, -0.3f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        uploadScareLights(Vec3(cx, cy, camZ), Vec3(0f, 0f, -1f), flash)

        // Lunge monster close & upside down for Tall Man/Crawler/Inspector
        rig.root.setPos(0f, if (mId in listOf(1, 7, 12)) 0.2f else 0f, -0.25f + pNorm * 0.45f)
        rig.root.setRot(if (mId == 1) 180f else 0f, 0f, sin(time * 32f) * 8f)
        MonsterAnimator.animate(rig, MonsterAnimMode.ATTACK, time, 0f, 0f, isSpeaking = true)
        rig.root.updateWorld(identityMat)
        drawTree(rig.root, false)
        drawTree(rig.root, true)
    }

    private fun renderEndingFrame(snap: GameSnapshot, dt: Float) {
        val endingId = snap.activeEnding?.id ?: 10
        val bg = when (endingId) {
            3 -> floatArrayOf(0.05f, 0.14f, 0.22f) // frost
            4, 8, 9 -> floatArrayOf(0.14f, 0.18f, 0.24f) // dawn clearing
            6 -> floatArrayOf(0.14f, 0.11f, 0.09f) // warm lantern
            else -> floatArrayOf(0.04f, 0.06f, 0.09f)
        }
        GLES30.glClearColor(bg[0], bg[1], bg[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        shader.use()

        camera.setEndingShot(endingId, snap.endingElapsedSec)
        camera.update(dt, time, 0f)
        val p = camera.pos
        val t = camera.target
        Matrix.setLookAtM(viewMatrix, 0, p.x, p.y, p.z, t.x, t.y, t.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        animateShopProps(snap)
        uploadShopLights(snap, p, (t - p).normalized(), endingId)
        shop.root.updateWorld(identityMat)
        drawTree(shop.root, false)

        // Ending 6: lineup of creatures bidding farewell!
        if (endingId == 6) {
            listOf(1, 2, 4, 8, 10).forEachIndexed { idx, mId ->
                val rig = getMonsterRig(mId)
                rig.root.setPos(-1.8f + idx * 0.9f, 0f, -2.1f)
                rig.root.setRot(0f, 0f, 0f)
                MonsterAnimator.animate(rig, MonsterAnimMode.IDLE, time + idx, 0f, 0f, false)
                rig.root.updateWorld(identityMat)
                drawTree(rig.root, false)
            }
        } else if (endingId == 4 || endingId == 5) {
            val farhad = getMonsterRig(14)
            farhad.root.setPos(0f, 0f, -1.6f)
            MonsterAnimator.animate(farhad, MonsterAnimMode.IDLE, time, 0f, 0f, false)
            farhad.root.updateWorld(identityMat)
            drawTree(farhad.root, false)
        }
        drawTree(shop.root, true)
    }

    private fun renderShopFrame(snap: GameSnapshot, dt: Float) {
        GLES30.glClearColor(0.03f, 0.045f, 0.068f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        shader.use()

        if (snap.mode == GameMode.LOADING || snap.mode == GameMode.MENU || snap.mode == GameMode.NIGHT_INTRO) {
            camera.setMenuOrbit(time)
        } else {
            camera.setZoneTarget(snap.zone, snap.hiding)
        }
        camera.update(dt, time, stateMachine.cameraShakeAmount)
        val (eyePos, lookTarget) = if (snap.mode == GameMode.PLAYING && !snap.hiding) {
            camera.applyLookAngles(camera.pos, camera.target)
        } else {
            camera.pos to camera.target
        }

        Matrix.setLookAtM(viewMatrix, 0, eyePos.x, eyePos.y, eyePos.z, lookTarget.x, lookTarget.y, lookTarget.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        animateShopProps(snap)
        uploadShopLights(snap, eyePos, (lookTarget - eyePos).normalized(), null)

        shop.root.updateWorld(identityMat)
        drawTree(shop.root, false)

        // Active monster standing in front of counter (or near pipe / fridge!)
        val activeCust = snap.customer
        if (activeCust != null && snap.mode in listOf(GameMode.PLAYING, GameMode.PAUSE)) {
            val drawId = activeCust.isMimicDisguisedAsId ?: activeCust.monster.id
            val rig = getMonsterRig(drawId)
            val mPos = when (activeCust.monster.id) {
                9 -> Vec3(-0.22f, 0.45f, 4.95f) // inside storage pipe!
                7 -> Vec3(0f, 1.35f, -1.65f) // high ceiling crawler
                else -> Vec3(0f, 0f, if (activeCust.state == CustomerState.ENTER) -3.4f else -1.65f)
            }
            rig.root.setPos(mPos.x, mPos.y, mPos.z)
            rig.root.setRot(0f, if (activeCust.monster.id == 9) 180f else 0f, 0f)
            val aMode = when (activeCust.state) {
                CustomerState.ENTER -> MonsterAnimMode.ENTER
                CustomerState.ASK -> MonsterAnimMode.TALK
                CustomerState.ANGRY -> MonsterAnimMode.ANGRY
                CustomerState.ATTACK -> MonsterAnimMode.ATTACK
                else -> MonsterAnimMode.IDLE
            }
            MonsterAnimator.animate(
                rig, aMode, time,
                lookTargetYawDeg = stateMachine.cameraYawLook * 45f,
                lookTargetPitchDeg = stateMachine.cameraPitchLook * 25f,
                isSpeaking = activeCust.state == CustomerState.ASK
            )
            rig.root.updateWorld(identityMat)
            drawTree(rig.root, false)
            drawTree(rig.root, true)
        }

        // Draw transparent shop FX (glass, rain, steam, dust) last
        drawTree(shop.root, true)
    }

    private fun animateShopProps(snap: GameSnapshot) {
        // Flicker neon & lamp
        val flicker = if (snap.powerOut) 0f else if (snap.settings.reduceFlashing) 1f else {
            if (sin(time * 21f) > 0.92f) 0.35f else 1f
        }
        shop.lampBulb.material?.emissive?.set(0, 1.5f * flicker)
        shop.lampBulb.material?.emissive?.set(1, 1.1f * flicker)
        shop.lampBulb.material?.emissive?.set(2, 0.5f * flicker)
        shop.neonSign.material?.emissive?.set(0, 0.45f * if (sin(time * 13f) > 0.85f) 0.2f else 1f)

        // Door bell sway if customer just entered
        shop.doorBell.rotZ = if (snap.customer?.state == CustomerState.ENTER) sin(time * 18f) * 24f else sin(time * 1.1f) * 2f

        // Fridge door swing & cold steam
        val targetFridgeRot = if (snap.fridgeOpen) -72f else 0f
        shop.fridgeDoor.rotY = Math3D.lerp(shop.fridgeDoor.rotY, targetFridgeRot, 0.12f)
        shop.fridgeSteam.visible = snap.fridgeOpen || snap.zone == ShopZone.FRIDGE || snap.night >= 5
        shop.nazaninSilhouette.visible = snap.night >= 5 || snap.customer?.monster?.id == 10

        // Pipe valve warning spin
        if (snap.pipeAttackActive) {
            shop.pipeValve.rotZ = time * 140f
        } else {
            shop.pipeValve.rotZ = Math3D.lerp(shop.pipeValve.rotZ, 0f, 0.1f)
        }
        shop.pipeHatch.rotX = if (snap.pipeHatchOpen) -65f else 0f
        shop.fuseBoxLever.rotX = if (snap.powerOut) 45f else -25f
        shop.farhadWoodRoots.visible = snap.night >= 6 || snap.shopAliveNight7
        shop.photos.forEachIndexed { idx, ph ->
            ph.rotY = if (snap.photosFlipped) -90f else 90f
            ph.rotZ = (idx - 1) * 6f
        }

        // Rain streaks falling outside entrance (fewer on LOW quality)
        val rainLimit = when (currentQuality) {
            GraphicsQuality.LOW -> 10
            GraphicsQuality.MEDIUM -> 18
            GraphicsQuality.HIGH -> shop.rainDrops.size
        }
        val rainStopped = snap.activeEnding?.id == 9
        shop.rainDrops.forEachIndexed { i, drop ->
            drop.visible = !rainStopped && i < rainLimit
            if (drop.visible) {
                drop.posY = ((3.4f - ((time * (4.2f + (i % 4) * 0.6f) + i * 0.45f) % 3.6f)))
            }
        }

        // Floating dust motes under lamp
        val dustLimit = if (currentQuality == GraphicsQuality.LOW) 6 else shop.dustMotes.size
        shop.dustMotes.forEachIndexed { i, mote ->
            mote.visible = i < dustLimit
            if (mote.visible) {
                mote.posY += sin(time * 0.8f + i) * 0.0012f
            }
        }

        // Snow in storage (Night 5)
        shop.snowParticles.forEachIndexed { i, flake ->
            flake.visible = snap.snowInStorage
            if (flake.visible) {
                flake.posY = 2.8f - ((time * (0.9f + (i % 3) * 0.25f) + i * 0.3f) % 2.8f)
            }
        }
    }

    private fun uploadShopLights(snap: GameSnapshot, camPos: Vec3, camDir: Vec3, endingId: Int?) {
        val flicker = if (snap.powerOut) 0.05f else if (snap.settings.reduceFlashing) 1f else {
            if (sin(time * 17f) > 0.94f) 0.42f else 1f
        }
        val posArr = floatArrayOf(
            0f, 2.35f, -0.5f,         // 0: warm golden pendant ceiling lamp
            3.0f, 1.5f, 1.25f,        // 1: cold icy blue fridge cooler light
            1.4f, 1.35f, 4.9f,        // 2: neon green CRT computer glow
            0f, 2.4f, -3.7f,          // 3: rainy storm blue doorway
            -2.4f, 1.9f, 1.4f,        // 4: warm shelves tungsten bulb
            0f, -1.6f, 4.9f           // 5: deep crimson basement pulse
        )
        val colArr = floatArrayOf(
            1.95f * flicker, 1.28f * flicker, 0.58f * flicker,
            0.28f, 1.05f, 1.58f,
            0.26f, 1.48f, 0.68f,
            0.52f, 0.86f, 1.42f,
            0.92f * flicker, 0.68f * flicker, 0.42f * flicker,
            1.28f, 0.28f, 0.24f
        )
        val radArr = floatArrayOf(6.2f, 3.8f, 3.8f, 5.2f, 4.4f, 5.4f)

        val shadowPos = floatArrayOf(
            0f, 0f, -0.55f,                                         // Counter soft contact shadow
            3.5f, 0f, 1.25f,                                        // Fridge soft shadow
            if (snap.customer != null) 0f else -2.95f, 0f, if (snap.customer != null) -1.65f else 1.4f // Active monster or shelves
        )
        val shadowRad = floatArrayOf(2.4f, 1.35f, 1.15f)

        val amb = if (snap.powerOut) 0.055f else if (endingId in listOf(4, 8, 9)) 0.36f else 0.14f
        val fogCol = when (endingId) {
            3 -> floatArrayOf(0.06f, 0.17f, 0.28f)
            4, 9 -> floatArrayOf(0.16f, 0.20f, 0.26f)
            else -> floatArrayOf(0.025f, 0.040f, 0.064f)
        }
        val pbrEnabled = if (currentQuality == GraphicsQuality.LOW) 0.35f else 1.0f
        GLES30.glUniform1f(uUsePbrMaps, pbrEnabled)
        GLES30.glUniform3fv(uShadowPos, 3, shadowPos, 0)
        GLES30.glUniform1fv(uShadowRadius, 3, shadowRad, 0)
        GLES30.glUniform1f(uTime, time)
        GLES30.glUniform3f(uCameraPos, camPos.x, camPos.y, camPos.z)
        GLES30.glUniform3f(uCameraDir, camDir.x, camDir.y, camDir.z)
        GLES30.glUniform1f(uFlashlightOn, if (snap.flashlightOn) 1f else 0f)
        GLES30.glUniform3f(uAmbient, amb * 0.92f, amb * 1.02f, amb * 1.18f)
        GLES30.glUniform3f(uFogColor, fogCol[0], fogCol[1], fogCol[2])
        GLES30.glUniform1f(uFogDensity, if (snap.powerOut) 0.23f else 0.105f)
        GLES30.glUniform1i(uLightCount, 6)
        GLES30.glUniform3fv(uLightPos, 6, posArr, 0)
        GLES30.glUniform3fv(uLightColor, 6, colArr, 0)
        GLES30.glUniform1fv(uLightRadius, 6, radArr, 0)
    }

    private fun uploadStudioLights(camPos: Vec3, camDir: Vec3) {
        val posArr = floatArrayOf(
            2.4f, 2.8f, 2.6f,
            -2.4f, 2.0f, 1.8f,
            0f, 2.6f, -2.6f,
            0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f
        )
        val colArr = floatArrayOf(
            1.85f, 1.48f, 1.05f,
            0.48f, 0.98f, 1.48f,
            0.95f, 0.52f, 0.42f,
            0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f
        )
        val radArr = floatArrayOf(6.8f, 5.5f, 5.5f, 1f, 1f, 1f)
        val shadowPos = floatArrayOf(0f, 0f, 0f, 99f, 0f, 0f, 99f, 0f, 0f)
        val shadowRad = floatArrayOf(1.1f, 0.1f, 0.1f)
        GLES30.glUniform1f(uUsePbrMaps, 1.0f)
        GLES30.glUniform3fv(uShadowPos, 3, shadowPos, 0)
        GLES30.glUniform1fv(uShadowRadius, 3, shadowRad, 0)
        GLES30.glUniform1f(uTime, time)
        GLES30.glUniform3f(uCameraPos, camPos.x, camPos.y, camPos.z)
        GLES30.glUniform3f(uCameraDir, camDir.x, camDir.y, camDir.z)
        GLES30.glUniform1f(uFlashlightOn, 0f)
        GLES30.glUniform3f(uAmbient, 0.28f, 0.30f, 0.35f)
        GLES30.glUniform3f(uFogColor, 0.055f, 0.07f, 0.095f)
        GLES30.glUniform1f(uFogDensity, 0.055f)
        GLES30.glUniform1i(uLightCount, 3)
        GLES30.glUniform3fv(uLightPos, 6, posArr, 0)
        GLES30.glUniform3fv(uLightColor, 6, colArr, 0)
        GLES30.glUniform1fv(uLightRadius, 6, radArr, 0)
    }

    private fun uploadScareLights(camPos: Vec3, camDir: Vec3, flash: Float) {
        val posArr = floatArrayOf(0f, 1.8f, 0.9f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val colArr = floatArrayOf(2.6f + flash, 0.52f, 0.42f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val radArr = floatArrayOf(4.2f, 1f, 1f, 1f, 1f, 1f)
        val shadowPos = floatArrayOf(99f, 0f, 0f, 99f, 0f, 0f, 99f, 0f, 0f)
        val shadowRad = floatArrayOf(0.1f, 0.1f, 0.1f)
        GLES30.glUniform1f(uUsePbrMaps, 1.0f)
        GLES30.glUniform3fv(uShadowPos, 3, shadowPos, 0)
        GLES30.glUniform1fv(uShadowRadius, 3, shadowRad, 0)
        GLES30.glUniform1f(uTime, time)
        GLES30.glUniform3f(uCameraPos, camPos.x, camPos.y, camPos.z)
        GLES30.glUniform3f(uCameraDir, camDir.x, camDir.y, camDir.z)
        GLES30.glUniform1f(uFlashlightOn, 1f)
        GLES30.glUniform3f(uAmbient, 0.18f, 0.05f, 0.05f)
        GLES30.glUniform3f(uFogColor, 0.08f, 0.02f, 0.03f)
        GLES30.glUniform1f(uFogDensity, 0.16f)
        GLES30.glUniform1i(uLightCount, 1)
        GLES30.glUniform3fv(uLightPos, 6, posArr, 0)
        GLES30.glUniform3fv(uLightColor, 6, colArr, 0)
        GLES30.glUniform1fv(uLightRadius, 6, radArr, 0)
    }

    private fun drawTree(node: SceneNode, transparentPass: Boolean) {
        node.drawRecursive(
            shader, textures, vpMatrix, mvpScratch, normalMatScratch, invScratch,
            uMvp, uModel, uNormalMat, uBaseColor, uEmissive, uAlpha, uRoughness, uWarpAmp, uTex,
            uNormalMap, uRoughMap, transparentPass
        )
    }

    fun release() {
        meshCache.releaseAll()
        textures.release()
        if (initStep >= 2 && ::shader.isInitialized) {
            shader.release()
        }
        monsterRigs.clear()
        viewerItems.clear()
        viewerPedestal = null
        initialized = false
        initStep = 0
    }
}
