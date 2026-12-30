package com.example.engine

import kotlin.math.cos
import kotlin.math.sin

class ShopNodes(
    val root: SceneNode,
    val lampBulb: SceneNode,
    val neonSign: SceneNode,
    val doorBell: SceneNode,
    val fridgeDoor: SceneNode,
    val fridgeSteam: SceneNode,
    val pipeValve: SceneNode,
    val pipeHatch: SceneNode,
    val crtScreen: SceneNode,
    val photos: List<SceneNode>,
    val fuseBoxLever: SceneNode,
    val farhadWoodRoots: SceneNode,
    val rainDrops: List<SceneNode>,
    val dustMotes: List<SceneNode>,
    val basementGroup: SceneNode,
    val snowParticles: List<SceneNode>,
    val nazaninSilhouette: SceneNode,
    val shelfItemsRoot: SceneNode
)

/**
 * Builds all 7 procedural shop zones:
 * Counter, Entrance, Hallway, Storage, Fridge, Shelves, Basement (Nights 6-7).
 */
class ShopBuilder(private val cache: MeshCache, private val itemFactory: ItemMeshFactory) {

    fun build(): ShopNodes {
        val root = SceneNode("shop_root")

        // Floor, ceiling, and outer beveled walls
        val floorMesh = cache.getOrCreate("shop_floor") { GeometryBuilder.slab(9.6f, 0.2f, 11.4f) }
        val wallWide = cache.getOrCreate("shop_wall_wide") { GeometryBuilder.slab(9.6f, 3.6f, 0.24f) }
        val wallLong = cache.getOrCreate("shop_wall_long") { GeometryBuilder.slab(0.24f, 3.6f, 11.4f) }
        val ceilMesh = cache.getOrCreate("shop_ceil") { GeometryBuilder.slab(9.6f, 0.22f, 11.4f) }

        root.addChild(SceneNode("floor").apply {
            mesh = floorMesh; setPos(0f, -0.1f, 0.8f)
            material = SceneMaterial("floor", floatArrayOf(0.88f, 0.82f, 0.78f), roughness = 0.78f)
        })
        root.addChild(SceneNode("ceiling").apply {
            mesh = ceilMesh; setPos(0f, 3.55f, 0.8f)
            material = SceneMaterial("wood_dark", floatArrayOf(0.55f, 0.50f, 0.48f), roughness = 0.9f)
        })
        // Back wall (storage side)
        root.addChild(SceneNode("wall_back").apply {
            mesh = wallWide; setPos(0f, 1.75f, 6.2f)
            material = SceneMaterial("wallpaper", floatArrayOf(0.76f, 0.76f, 0.72f), roughness = 0.92f)
        })
        // Front wall left/right flanks around glass entrance door
        val wallFlank = cache.getOrCreate("shop_wall_flank") { GeometryBuilder.slab(3.6f, 3.6f, 0.24f) }
        root.addChild(SceneNode("wall_front_l").apply {
            mesh = wallFlank; setPos(-3.0f, 1.75f, -4.4f)
            material = SceneMaterial("wallpaper", floatArrayOf(0.72f, 0.72f, 0.70f), roughness = 0.92f)
        })
        root.addChild(SceneNode("wall_front_r").apply {
            mesh = wallFlank; setPos(3.0f, 1.75f, -4.4f)
            material = SceneMaterial("wallpaper", floatArrayOf(0.72f, 0.72f, 0.70f), roughness = 0.92f)
        })
        // Side walls
        root.addChild(SceneNode("wall_left").apply {
            mesh = wallLong; setPos(-4.6f, 1.75f, 0.8f)
            material = SceneMaterial("wallpaper", floatArrayOf(0.70f, 0.72f, 0.68f), roughness = 0.92f)
        })
        root.addChild(SceneNode("wall_right").apply {
            mesh = wallLong; setPos(4.6f, 1.75f, 0.8f)
            material = SceneMaterial("wallpaper", floatArrayOf(0.70f, 0.72f, 0.68f), roughness = 0.92f)
        })

        // Dividing wall between front counter area and back storage (so counter isn't visible from back!)
        val divider = cache.getOrCreate("shop_divider") { GeometryBuilder.slab(5.8f, 3.5f, 0.22f) }
        root.addChild(SceneNode("back_divider").apply {
            mesh = divider; setPos(1.7f, 1.75f, 3.2f)
            material = SceneMaterial("wood_dark", floatArrayOf(0.74f, 0.66f, 0.62f), roughness = 0.88f)
        })

        // ===== 1. COUNTER (پیشخوان) =====
        val counterBody = cache.getOrCreate("counter_body") { GeometryBuilder.beveledBox(3.4f, 1.02f, 0.78f, bevel = 0.045f, segments = 5) }
        val counterTop = cache.getOrCreate("counter_top") { GeometryBuilder.beveledBox(3.62f, 0.09f, 0.96f, bevel = 0.03f, segments = 4) }
        root.addChild(SceneNode("counter_body").apply {
            mesh = counterBody; setPos(0f, 0.51f, -0.55f)
            material = SceneMaterial("wood", floatArrayOf(0.85f, 0.72f, 0.62f), roughness = 0.72f)
        })
        root.addChild(SceneNode("counter_top").apply {
            mesh = counterTop; setPos(0f, 1.04f, -0.55f)
            material = SceneMaterial("wood_dark", floatArrayOf(0.95f, 0.82f, 0.72f), roughness = 0.45f)
        })

        // Brass counter bell (LatheGeometry)
        val bellMesh = cache.getOrCreate("counter_bell") {
            GeometryBuilder.lathe(
                listOf(
                    0.001f to 0f, 0.09f to 0.008f, 0.088f to 0.02f, 0.072f to 0.04f,
                    0.048f to 0.078f, 0.015f to 0.088f, 0.015f to 0.106f, 0.022f to 0.112f, 0.001f to 0.115f
                ), radialSegments = 18
            )
        }
        root.addChild(SceneNode("brass_bell").apply {
            mesh = bellMesh; setPos(-0.78f, 1.08f, -0.45f)
            material = SceneMaterial("brass", floatArrayOf(1f, 0.84f, 0.46f), roughness = 0.24f)
        })

        // Vintage Cash Register
        val regBase = cache.getOrCreate("register_base") { GeometryBuilder.beveledBox(0.55f, 0.24f, 0.42f, bevel = 0.025f, segments = 4) }
        val regTop = cache.getOrCreate("register_top") { GeometryBuilder.beveledBox(0.48f, 0.28f, 0.28f, bevel = 0.03f, segments = 4) }
        root.addChild(SceneNode("register_base").apply {
            mesh = regBase; setPos(0.92f, 1.20f, -0.55f); setRot(0f, -18f, 0f)
            material = SceneMaterial("brass", floatArrayOf(0.76f, 0.60f, 0.36f), roughness = 0.38f)
            addChild(SceneNode("reg_top").apply {
                mesh = regTop; setPos(0f, 0.22f, -0.04f)
                material = SceneMaterial("rust_metal", floatArrayOf(0.72f, 0.62f, 0.52f), roughness = 0.42f)
            })
        })

        // Open Diary on counter
        val diaryMesh = cache.getOrCreate("counter_diary") { GeometryBuilder.beveledBox(0.32f, 0.045f, 0.24f, bevel = 0.008f, segments = 3) }
        root.addChild(SceneNode("diary_book").apply {
            mesh = diaryMesh; setPos(0.36f, 1.11f, -0.32f); setRot(0f, 16f, 0f)
            material = SceneMaterial("diary_page", floatArrayOf(0.96f, 0.92f, 0.84f), roughness = 0.88f)
        })

        // Vintage rotary telephone on counter (for Night 1 silent ring event)
        val phoneBase = cache.getOrCreate("phone_base") { GeometryBuilder.beveledBox(0.24f, 0.12f, 0.22f, bevel = 0.03f, segments = 4) }
        val phoneHandset = cache.getOrCreate("phone_handset") {
            GeometryBuilder.tubeAlongCurve(listOf(Vec3(-0.14f, 0.09f, 0f), Vec3(0f, 0.11f, 0f), Vec3(0.14f, 0.09f, 0f)), listOf(0.032f, 0.022f, 0.032f), 10)
        }
        root.addChild(SceneNode("rotary_phone").apply {
            mesh = phoneBase; setPos(-0.22f, 1.14f, -0.48f); setRot(0f, -12f, 0f)
            material = SceneMaterial("coat_wet", floatArrayOf(0.22f, 0.22f, 0.26f), roughness = 0.3f)
            addChild(SceneNode("handset").apply {
                mesh = phoneHandset
                material = SceneMaterial("coat_wet", floatArrayOf(0.18f, 0.18f, 0.22f), roughness = 0.25f)
            })
        })

        // Brass Samovar (LatheGeometry) on side of counter for Hot Tea
        val samovarMesh = cache.getOrCreate("samovar") {
            GeometryBuilder.lathe(
                listOf(
                    0.001f to 0f, 0.14f to 0.01f, 0.11f to 0.08f, 0.18f to 0.22f,
                    0.19f to 0.38f, 0.14f to 0.52f, 0.16f to 0.56f, 0.11f to 0.62f, 0.06f to 0.72f, 0.001f to 0.74f
                ), radialSegments = 22
            )
        }
        root.addChild(SceneNode("samovar").apply {
            mesh = samovarMesh; setPos(-1.32f, 1.08f, -0.58f)
            material = SceneMaterial("brass", floatArrayOf(0.96f, 0.74f, 0.36f), roughness = 0.25f)
            addChild(SceneNode("samovar_steam").apply {
                mesh = cache.getOrCreate("fx_plane_sm") { GeometryBuilder.plane(0.24f, 0.34f) }
                setPos(0f, 0.86f, 0f)
                material = SceneMaterial("steam", floatArrayOf(0.95f, 0.95f, 0.98f), alpha = 0.36f, warpAmp = 0.025f)
            })
        })

        // Brass trim rail & rivets along front edge of counter
        val brassTrim = cache.getOrCreate("counter_brass_trim") { GeometryBuilder.beveledBox(3.64f, 0.032f, 0.045f, bevel = 0.012f, segments = 3) }
        root.addChild(SceneNode("counter_brass_front").apply {
            mesh = brassTrim; setPos(0f, 1.00f, -0.06f)
            material = SceneMaterial("brass", floatArrayOf(1f, 0.85f, 0.48f), roughness = 0.24f)
        })
        root.addChild(SceneNode("counter_brass_back").apply {
            mesh = brassTrim; setPos(0f, 1.00f, -1.04f)
            material = SceneMaterial("brass", floatArrayOf(1f, 0.85f, 0.48f), roughness = 0.24f)
        })

        // Hanging warm pendant lamp + soft bloom halo
        val cord = cache.getOrCreate("lamp_cord") {
            GeometryBuilder.tubeAlongCurve(listOf(Vec3(0f, 3.5f, -0.5f), Vec3(0f, 2.58f, -0.5f)), listOf(0.012f, 0.012f), 8)
        }
        val shade = cache.getOrCreate("lamp_shade") {
            GeometryBuilder.lathe(listOf(0.03f to 0.16f, 0.11f to 0.08f, 0.28f to 0f, 0.25f to -0.01f), 20)
        }
        val bulb = cache.getOrCreate("lamp_bulb") {
            GeometryBuilder.displacedHead(0.06f, 0.075f, 0.06f, socketDepth = 0f, cheekPop = 0f, noseSize = 0f, noiseAmp = 0f, latSegs = 10, lonSegs = 12)
        }
        val haloMesh = cache.getOrCreate("fx_bloom_halo") { GeometryBuilder.plane(1.35f, 1.35f) }
        root.addChild(SceneNode("lamp_cord").apply { mesh = cord; material = SceneMaterial("rust_metal", floatArrayOf(0.24f, 0.22f, 0.20f)) })
        root.addChild(SceneNode("lamp_shade").apply { mesh = shade; setPos(0f, 2.48f, -0.5f); material = SceneMaterial("brass", floatArrayOf(0.55f, 0.46f, 0.34f), roughness = 0.34f) })
        val lampBulbNode = SceneNode("lamp_bulb").apply {
            mesh = bulb; setPos(0f, 2.43f, -0.5f)
            material = SceneMaterial("white", floatArrayOf(1f, 0.90f, 0.64f), emissive = floatArrayOf(1.9f, 1.35f, 0.62f), roughness = 0.1f)
            addChild(SceneNode("lamp_halo").apply {
                mesh = haloMesh; setPos(0f, -0.04f, 0.08f)
                material = SceneMaterial("bloom_halo", floatArrayOf(1f, 0.80f, 0.44f), emissive = floatArrayOf(0.55f, 0.36f, 0.14f), alpha = 0.32f, roughness = 1f)
            })
        }
        root.addChild(lampBulbNode)

        // Overhead curved iron conduit pipe for rich ceiling depth
        val ceilingPipe = cache.getOrCreate("ceil_conduit") {
            GeometryBuilder.tubeAlongCurve(
                listOf(Vec3(-4.4f, 3.25f, 1.8f), Vec3(-1.4f, 3.22f, 1.9f), Vec3(1.8f, 3.24f, 1.7f), Vec3(4.4f, 3.20f, 1.8f)),
                listOf(0.055f, 0.058f, 0.055f, 0.058f), 10
            )
        }
        root.addChild(SceneNode("ceil_conduit").apply {
            mesh = ceilingPipe
            material = SceneMaterial("rust_metal", floatArrayOf(0.72f, 0.62f, 0.54f), roughness = 0.52f)
        })

        // Wet entrance puddle reflection sheen
        val puddleMesh = cache.getOrCreate("entrance_puddle") {
            GeometryBuilder.displacedHead(0.95f, 0.008f, 0.55f, socketDepth = 0f, cheekPop = 0f, noseSize = 0f, noiseAmp = 0.02f, seed = 44, latSegs = 8, lonSegs = 14)
        }
        root.addChild(SceneNode("entrance_puddle").apply {
            mesh = puddleMesh; setPos(0.15f, 0.01f, -3.55f)
            material = SceneMaterial("door_glass", floatArrayOf(0.32f, 0.58f, 0.78f), emissive = floatArrayOf(0.04f, 0.09f, 0.14f), alpha = 0.42f, roughness = 0.06f)
        })

        // ===== 2. ENTRANCE (ورودی) =====
        val doorJamb = cache.getOrCreate("door_jamb") { GeometryBuilder.beveledBox(0.18f, 2.86f, 0.28f, bevel = 0.025f, segments = 3) }
        val doorGlass = cache.getOrCreate("door_glass_plane") { GeometryBuilder.plane(2.0f, 2.65f) }
        val doorHandle = cache.getOrCreate("door_handle") {
            GeometryBuilder.tubeAlongCurve(listOf(Vec3(0f, 0.16f, 0f), Vec3(0f, 0.16f, 0.09f), Vec3(0f, -0.16f, 0.09f), Vec3(0f, -0.16f, 0f)), listOf(0.02f, 0.022f, 0.022f, 0.02f), 8)
        }
        root.addChild(SceneNode("door_glass").apply {
            mesh = doorGlass; setPos(0f, 1.38f, -4.32f)
            material = SceneMaterial("door_glass", floatArrayOf(0.75f, 0.88f, 1f), emissive = floatArrayOf(0.05f, 0.12f, 0.2f), alpha = 0.52f, roughness = 0.12f)
        })
        root.addChild(SceneNode("door_jamb_l").apply {
            mesh = doorJamb; setPos(-1.12f, 1.43f, -4.32f)
            material = SceneMaterial("wood_dark", floatArrayOf(0.85f, 0.72f, 0.60f), roughness = 0.7f)
        })
        root.addChild(SceneNode("door_jamb_r").apply {
            mesh = doorJamb; setPos(1.12f, 1.43f, -4.32f)
            material = SceneMaterial("wood_dark", floatArrayOf(0.85f, 0.72f, 0.60f), roughness = 0.7f)
        })
        root.addChild(SceneNode("door_handle").apply {
            mesh = doorHandle; setPos(-0.78f, 1.18f, -4.28f)
            material = SceneMaterial("brass", floatArrayOf(1f, 0.82f, 0.44f), roughness = 0.24f)
        })
        // Frame top beam
        val beamTop = cache.getOrCreate("door_top") { GeometryBuilder.beveledBox(2.55f, 0.22f, 0.28f, bevel = 0.03f, segments = 3) }
        root.addChild(SceneNode("door_top").apply {
            mesh = beamTop; setPos(0f, 2.82f, -4.32f)
            material = SceneMaterial("wood_dark", floatArrayOf(0.85f, 0.72f, 0.60f), roughness = 0.7f)
        })
        // Hanging door bell
        val doorBellNode = SceneNode("door_bell").apply {
            mesh = bellMesh; setPos(0.62f, 2.62f, -4.18f); setRot(180f, 0f, 0f); setUniformScale(0.62f)
            material = SceneMaterial("brass", floatArrayOf(1f, 0.82f, 0.44f), roughness = 0.22f)
        }
        root.addChild(doorBellNode)

        // Neon Persian sign ("شیفت هفتم") + soft cyan/amber bloom halo
        val neonMesh = cache.getOrCreate("neon_plane") { GeometryBuilder.plane(1.7f, 0.68f) }
        val neonSignNode = SceneNode("neon_sign").apply {
            mesh = neonMesh; setPos(0f, 3.12f, -4.16f)
            material = SceneMaterial("neon_sign", floatArrayOf(1f, 1f, 1f), emissive = floatArrayOf(0.55f, 0.92f, 1.15f), roughness = 0.15f)
            addChild(SceneNode("neon_halo").apply {
                mesh = cache.getOrCreate("fx_neon_halo") { GeometryBuilder.plane(2.4f, 1.25f) }
                setPos(0f, 0f, 0.04f)
                material = SceneMaterial("bloom_halo", floatArrayOf(0.45f, 0.90f, 1f), emissive = floatArrayOf(0.18f, 0.42f, 0.56f), alpha = 0.24f, roughness = 1f)
            })
        }
        root.addChild(neonSignNode)

        // ===== 3. HALLWAY (راهرو) =====
        val photos = mutableListOf<SceneNode>()
        val frameMesh = cache.getOrCreate("photo_frame") { GeometryBuilder.beveledBox(0.56f, 0.68f, 0.05f, bevel = 0.015f, segments = 3) }
        val picMesh = cache.getOrCreate("photo_pic") { GeometryBuilder.plane(0.46f, 0.56f) }
        for (i in 0 until 3) {
            val zPos = 0.8f + i * 1.15f
            val ph = SceneNode("photo_$i").apply {
                setPos(-4.42f, 1.85f + (i % 2) * 0.12f, zPos)
                setRot(0f, 90f, (i - 1) * 6f)
                mesh = frameMesh
                material = SceneMaterial("wood_dark", floatArrayOf(0.75f, 0.65f, 0.55f), roughness = 0.65f)
                addChild(SceneNode("pic_$i").apply {
                    mesh = picMesh; setPos(0f, 0f, 0.03f)
                    material = SceneMaterial("portrait", floatArrayOf(0.9f, 0.86f, 0.78f), roughness = 0.75f)
                })
            }
            photos.add(ph)
            root.addChild(ph)
        }

        // ===== 4. STORAGE (انبار) =====
        // Desk & green CRT Computer
        val desk = cache.getOrCreate("storage_desk") { GeometryBuilder.beveledBox(1.5f, 0.88f, 0.75f, bevel = 0.035f, segments = 4) }
        val crtBody = cache.getOrCreate("crt_body") { GeometryBuilder.beveledBox(0.58f, 0.52f, 0.46f, bevel = 0.045f, segments = 4) }
        val crtPlane = cache.getOrCreate("crt_plane") { GeometryBuilder.plane(0.46f, 0.36f) }
        root.addChild(SceneNode("storage_desk").apply {
            mesh = desk; setPos(1.5f, 0.44f, 5.55f)
            material = SceneMaterial("wood", floatArrayOf(0.68f, 0.62f, 0.56f), roughness = 0.8f)
        })
        root.addChild(SceneNode("crt_monitor").apply {
            mesh = crtBody; setPos(1.5f, 1.14f, 5.52f); setRot(0f, 180f, 0f)
            material = SceneMaterial("rust_metal", floatArrayOf(0.55f, 0.58f, 0.55f), roughness = 0.55f)
        })
        val crtScreenNode = SceneNode("crt_screen").apply {
            mesh = crtPlane; setPos(1.5f, 1.15f, 5.27f); setRot(0f, 180f, 0f)
            material = SceneMaterial("crt_green", floatArrayOf(1f, 1f, 1f), emissive = floatArrayOf(0.32f, 0.95f, 0.52f), roughness = 0.1f)
            addChild(SceneNode("crt_halo").apply {
                mesh = cache.getOrCreate("fx_crt_halo") { GeometryBuilder.plane(0.95f, 0.78f) }
                setPos(0f, 0f, 0.025f)
                material = SceneMaterial("bloom_halo", floatArrayOf(0.28f, 0.96f, 0.54f), emissive = floatArrayOf(0.14f, 0.48f, 0.28f), alpha = 0.26f, roughness = 1f)
            })
        }
        root.addChild(crtScreenNode)

        // Giant curved rusted delivery pipe (TubeGeometry + lathe flange)
        val pipeMesh = cache.getOrCreate("delivery_pipe") {
            GeometryBuilder.tubeAlongCurve(
                listOf(
                    Vec3(-0.35f, 3.45f, 5.75f),
                    Vec3(-0.35f, 2.55f, 5.65f),
                    Vec3(-0.22f, 1.85f, 5.35f),
                    Vec3(-0.18f, 1.32f, 5.10f)
                ),
                listOf(0.24f, 0.25f, 0.23f, 0.28f),
                radialSegments = 18
            )
        }
        root.addChild(SceneNode("delivery_pipe").apply {
            mesh = pipeMesh
            material = SceneMaterial("rust_metal", floatArrayOf(0.86f, 0.64f, 0.52f), roughness = 0.68f)
        })
        // Valve wheel on pipe
        val valveWheel = cache.getOrCreate("valve_wheel") {
            val pts = (0..18).map {
                val a = (it / 18f) * 2f * Math.PI.toFloat()
                Vec3(cos(a) * 0.24f, sin(a) * 0.24f, 0f)
            }
            GeometryBuilder.tubeAlongCurve(pts, List(pts.size) { 0.032f }, 8, capped = false)
        }
        val pipeValveNode = SceneNode("pipe_valve").apply {
            mesh = valveWheel; setPos(-0.02f, 1.92f, 5.24f)
            material = SceneMaterial("cloth_red", floatArrayOf(0.88f, 0.24f, 0.20f), roughness = 0.45f)
        }
        root.addChild(pipeValveNode)

        // Basement locked wooden hatch
        val hatchMesh = cache.getOrCreate("basement_hatch") { GeometryBuilder.beveledBox(1.25f, 0.12f, 1.25f, bevel = 0.025f, segments = 3) }
        val pipeHatchNode = SceneNode("basement_hatch").apply {
            mesh = hatchMesh; setPos(-1.65f, 0.04f, 5.15f)
            material = SceneMaterial("wood_dark", floatArrayOf(0.75f, 0.58f, 0.42f), roughness = 0.78f)
        }
        root.addChild(pipeHatchNode)

        // Fuse box (Night 4)
        val fuseBody = cache.getOrCreate("fuse_box") { GeometryBuilder.beveledBox(0.42f, 0.56f, 0.18f, bevel = 0.02f, segments = 3) }
        val fuseLeverMesh = cache.getOrCreate("fuse_lever") { GeometryBuilder.beveledBox(0.08f, 0.22f, 0.08f, bevel = 0.01f, segments = 3) }
        val fuseBoxLever = SceneNode("fuse_lever").apply {
            mesh = fuseLeverMesh; setPos(2.75f, 1.65f, 5.88f)
            material = SceneMaterial("cloth_red", floatArrayOf(0.95f, 0.28f, 0.22f), emissive = floatArrayOf(0.25f, 0.05f, 0.04f))
        }
        root.addChild(SceneNode("fuse_box").apply {
            mesh = fuseBody; setPos(2.75f, 1.68f, 6.02f)
            material = SceneMaterial("rust_metal", floatArrayOf(0.62f, 0.66f, 0.62f), roughness = 0.5f)
        })
        root.addChild(fuseBoxLever)

        // ===== 5. FRIDGE (یخچال) =====
        val fridgeBody = cache.getOrCreate("fridge_body") { GeometryBuilder.beveledBox(1.22f, 2.38f, 0.92f, bevel = 0.045f, segments = 4) }
        val fridgeBackPanel = cache.getOrCreate("fridge_inner_back") { GeometryBuilder.plane(1.06f, 2.18f) }
        val fridgeDoorMesh = cache.getOrCreate("fridge_door") { GeometryBuilder.plane(1.08f, 2.22f) }
        root.addChild(SceneNode("fridge_case").apply {
            mesh = fridgeBody; setPos(3.85f, 1.19f, 1.25f); setRot(0f, -90f, 0f)
            material = SceneMaterial("white", floatArrayOf(0.24f, 0.30f, 0.36f), roughness = 0.36f)
        })
        root.addChild(SceneNode("fridge_glow").apply {
            mesh = fridgeBackPanel; setPos(3.36f, 1.19f, 1.25f); setRot(0f, -90f, 0f)
            material = SceneMaterial("fridge_glass", floatArrayOf(0.68f, 0.92f, 1f), emissive = floatArrayOf(0.22f, 0.68f, 0.92f), roughness = 0.12f)
        })
        // Stocked drink silhouettes on 3 shelves inside fridge
        val fridgeDrinks = listOf("water", "red_soda", "milk")
        for (row in 0..2) {
            val itemKey = fridgeDrinks[row]
            for (col in -1..1) {
                val itemNode = itemFactory.buildItem(itemKey)
                itemNode.setPos(3.26f, 0.52f + row * 0.56f, 1.25f + col * 0.28f)
                itemNode.setUniformScale(1.1f)
                root.addChild(itemNode)
            }
        }
        // Subtle frozen silhouette of Nazanin inside fridge
        val nazaninNode = SceneNode("nazanin_silhouette").apply {
            setPos(3.32f, 0.35f, 1.25f); setRot(0f, -90f, 0f)
            val headM = cache.getOrCreate("naz_head") { GeometryBuilder.displacedHead(0.14f, 0.16f, 0.14f, latSegs = 12, lonSegs = 14) }
            val cloakM = cache.getOrCreate("naz_cloak") { GeometryBuilder.tornClothSkirt(0.16f, 0.28f, 0.95f, 6, 0.04f, 16, 6) }
            addChild(SceneNode("naz_h").apply { mesh = headM; setPos(0f, 1.25f, 0f); material = SceneMaterial("skin_frost", floatArrayOf(0.75f, 0.9f, 1f), alpha = 0.55f) })
            addChild(SceneNode("naz_c").apply { mesh = cloakM; setPos(0f, 1.08f, 0f); material = SceneMaterial("skin_frost", floatArrayOf(0.62f, 0.84f, 0.98f), alpha = 0.48f) })
        }
        root.addChild(nazaninNode)

        val fridgeDoorNode = SceneNode("fridge_door").apply {
            setPos(3.32f, 1.19f, 0.72f) // hinged on edge
            addChild(SceneNode("glass_pane").apply {
                mesh = fridgeDoorMesh; setPos(0f, 0f, 0.54f); setRot(0f, -90f, 0f)
                material = SceneMaterial("fridge_glass", floatArrayOf(0.78f, 0.94f, 1f), alpha = 0.42f, roughness = 0.08f)
            })
        }
        root.addChild(fridgeDoorNode)

        val fridgeSteamNode = SceneNode("fridge_steam").apply {
            mesh = cache.getOrCreate("fx_steam_big") { GeometryBuilder.plane(1.1f, 1.5f) }
            setPos(3.15f, 1.05f, 1.25f); setRot(0f, -90f, 0f)
            material = SceneMaterial("steam", floatArrayOf(0.76f, 0.92f, 1f), alpha = 0.28f, warpAmp = 0.04f)
        }
        root.addChild(fridgeSteamNode)

        // ===== 6. SHELVES (قفسه‌ها) =====
        val shelfPost = cache.getOrCreate("shelf_post") { GeometryBuilder.beveledBox(0.06f, 2.35f, 0.06f, bevel = 0.01f, segments = 3) }
        val shelfBoard = cache.getOrCreate("shelf_board") { GeometryBuilder.beveledBox(0.56f, 0.05f, 2.1f, bevel = 0.012f, segments = 3) }
        val shelfRoot = SceneNode("shelves_root").apply { setPos(-2.95f, 0f, 1.4f) }
        for (lvl in 0..2) {
            shelfRoot.addChild(SceneNode("board_$lvl").apply {
                mesh = shelfBoard; setPos(0f, 0.65f + lvl * 0.68f, 0f)
                material = SceneMaterial("rust_metal", floatArrayOf(0.55f, 0.52f, 0.48f), roughness = 0.6f)
            })
        }
        for (dz in listOf(-1.0f, 1.0f)) {
            for (dx in listOf(-0.24f, 0.24f)) {
                shelfRoot.addChild(SceneNode("post_${dx}_$dz").apply {
                    mesh = shelfPost; setPos(dx, 1.18f, dz)
                    material = SceneMaterial("rust_metal", floatArrayOf(0.45f, 0.44f, 0.42f), roughness = 0.55f)
                })
            }
        }
        // Populate shelf items
        val shelfItemIds = listOf("canned_food", "bread", "candle", "salt", "battery", "mirror", "bandage")
        val shelfItemsGroup = SceneNode("shelf_items")
        shelfItemIds.forEachIndexed { idx, id ->
            val lvl = idx / 3
            val col = (idx % 3) - 1
            val itNode = itemFactory.buildItem(id)
            itNode.setPos(0.05f, 0.69f + lvl * 0.68f, col * 0.62f)
            itNode.setRot(0f, 90f, 0f)
            itNode.setUniformScale(1.18f)
            shelfItemsGroup.addChild(itNode)
        }
        shelfRoot.addChild(shelfItemsGroup)
        root.addChild(shelfRoot)

        // ===== 7. BASEMENT (زیرزمین - Nights 6 & 7) =====
        val basementGroup = SceneNode("basement").apply { setPos(0f, -3.5f, 4.9f) }
        val baseFloor = cache.getOrCreate("base_floor") { GeometryBuilder.slab(5.8f, 0.2f, 5.2f) }
        basementGroup.addChild(SceneNode("b_floor").apply {
            mesh = baseFloor; setPos(0f, 0f, 0f)
            material = SceneMaterial("skin_bark", floatArrayOf(0.55f, 0.44f, 0.36f), roughness = 0.92f)
        })
        for (i in 0 until 6) {
            val ang = i * 60.0 * Math.PI / 180.0
            val rootMesh = cache.getOrCreate("b_root_$i") {
                GeometryBuilder.tubeAlongCurve(
                    listOf(
                        Vec3(cos(ang).toFloat() * 2.2f, 0f, sin(ang).toFloat() * 1.9f),
                        Vec3(cos(ang).toFloat() * 1.4f, 0.85f, sin(ang).toFloat() * 1.2f),
                        Vec3(cos(ang).toFloat() * 0.9f, 1.9f, sin(ang).toFloat() * 0.7f),
                        Vec3(cos(ang).toFloat() * 1.2f, 2.8f, sin(ang).toFloat() * 0.8f)
                    ),
                    listOf(0.24f, 0.17f, 0.12f, 0.08f), 10
                )
            }
            basementGroup.addChild(SceneNode("root_$i").apply {
                mesh = rootMesh
                material = SceneMaterial("skin_bark", floatArrayOf(0.68f, 0.44f, 0.34f), emissive = floatArrayOf(0.08f, 0.02f, 0.02f), warpAmp = 0.03f)
            })
        }
        root.addChild(basementGroup)

        // Farhad emerging live wood roots around counter on late nights
        val farhadRoots = SceneNode("farhad_roots").apply { visible = false }
        for (i in 0 until 4) {
            val rMesh = cache.getOrCreate("f_root_$i") {
                GeometryBuilder.tubeAlongCurve(
                    listOf(Vec3(-1.4f + i * 0.9f, 0f, -0.95f), Vec3(-1.3f + i * 0.88f, 0.7f, -0.82f), Vec3(-1.2f + i * 0.85f, 1.25f, -0.78f)),
                    listOf(0.09f, 0.06f, 0.03f), 8
                )
            }
            farhadRoots.addChild(SceneNode("fr_$i").apply {
                mesh = rMesh
                material = SceneMaterial("skin_bark", floatArrayOf(0.75f, 0.52f, 0.36f), warpAmp = 0.015f)
            })
        }
        root.addChild(farhadRoots)

        // Rain streaks outside entrance glass
        val rainPlane = cache.getOrCreate("fx_rain") { GeometryBuilder.plane(0.05f, 0.55f) }
        val rainDrops = List(26) { i ->
            val node = SceneNode("rain_$i").apply {
                mesh = rainPlane
                setPos(-1.9f + (i * 0.15f), (i % 7) * 0.45f, -4.6f - (i % 3) * 0.25f)
                material = SceneMaterial("rain_streak", floatArrayOf(0.78f, 0.90f, 1f), emissive = floatArrayOf(0.2f, 0.3f, 0.4f), alpha = 0.55f)
            }
            root.addChild(node)
            node
        }

        // Floating dust motes under lamp
        val dustPlane = cache.getOrCreate("fx_dust") { GeometryBuilder.plane(0.05f, 0.05f) }
        val dustMotes = List(18) { i ->
            val node = SceneNode("dust_$i").apply {
                mesh = dustPlane
                setPos(-1.4f + (i * 0.17f), 1.1f + (i % 5) * 0.32f, -0.4f + ((i % 4) - 2) * 0.35f)
                material = SceneMaterial("steam", floatArrayOf(1f, 0.92f, 0.72f), emissive = floatArrayOf(0.35f, 0.28f, 0.18f), alpha = 0.4f)
            }
            root.addChild(node)
            node
        }

        // Snow particles inside storage (Night 5 event)
        val snowParticles = List(18) { i ->
            val node = SceneNode("snow_$i").apply {
                mesh = dustPlane; visible = false
                setPos(-1.2f + (i * 0.22f), 0.5f + (i % 6) * 0.45f, 4.4f + (i % 3) * 0.5f)
                material = SceneMaterial("steam", floatArrayOf(0.9f, 0.96f, 1f), emissive = floatArrayOf(0.3f, 0.4f, 0.5f), alpha = 0.78f)
            }
            root.addChild(node)
            node
        }

        return ShopNodes(
            root = root,
            lampBulb = lampBulbNode,
            neonSign = neonSignNode,
            doorBell = doorBellNode,
            fridgeDoor = fridgeDoorNode,
            fridgeSteam = fridgeSteamNode,
            pipeValve = pipeValveNode,
            pipeHatch = pipeHatchNode,
            crtScreen = crtScreenNode,
            photos = photos,
            fuseBoxLever = fuseBoxLever,
            farhadWoodRoots = farhadRoots,
            rainDrops = rainDrops,
            dustMotes = dustMotes,
            basementGroup = basementGroup,
            snowParticles = snowParticles,
            nazaninSilhouette = nazaninNode,
            shelfItemsRoot = shelfItemsGroup
        )
    }
}
