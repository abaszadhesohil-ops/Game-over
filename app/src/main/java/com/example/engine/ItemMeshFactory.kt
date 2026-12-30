package com.example.engine

/**
 * Procedural builder for all 12 game items + Basement Key.
 * Every rounded item uses LatheGeometry; curved straps/handles use TubeGeometry;
 * rectangular items use beveledBox (no raw primitives).
 */
class ItemMeshFactory(private val cache: MeshCache) {

    fun buildItem(itemId: String): SceneNode {
        val root = SceneNode("item_$itemId")
        when (itemId) {
            "water" -> {
                val bottle = cache.getOrCreate("item_water_bottle") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.001f to 0f,
                            0.06f to 0.005f,
                            0.066f to 0.04f,
                            0.064f to 0.16f,
                            0.048f to 0.21f,
                            0.025f to 0.24f,
                            0.025f to 0.27f,
                            0.028f to 0.275f,
                            0.001f to 0.278f
                        ), radialSegments = 18
                    )
                }
                root.addChild(SceneNode("body").apply {
                    mesh = bottle
                    material = SceneMaterial("fridge_glass", floatArrayOf(0.75f, 0.92f, 1f), alpha = 0.78f, roughness = 0.15f)
                })
                val cap = cache.getOrCreate("item_cap") {
                    GeometryBuilder.lathe(listOf(0.026f to 0.265f, 0.03f to 0.272f, 0.029f to 0.298f, 0.001f to 0.30f), 14)
                }
                root.addChild(SceneNode("cap").apply {
                    mesh = cap
                    material = SceneMaterial("white", floatArrayOf(0.18f, 0.45f, 0.78f), roughness = 0.4f)
                })
            }
            "red_soda" -> {
                val bottle = cache.getOrCreate("item_soda_bottle") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.001f to 0f, 0.062f to 0.005f, 0.068f to 0.05f, 0.050f to 0.12f,
                            0.068f to 0.18f, 0.046f to 0.23f, 0.024f to 0.27f, 0.026f to 0.29f, 0.001f to 0.292f
                        ), radialSegments = 20
                    )
                }
                root.addChild(SceneNode("soda_body").apply {
                    mesh = bottle
                    material = SceneMaterial("label_soda", floatArrayOf(0.92f, 0.16f, 0.20f), emissive = floatArrayOf(0.08f, 0.01f, 0.01f), alpha = 0.9f, roughness = 0.18f)
                })
            }
            "hot_tea" -> {
                val cup = cache.getOrCreate("item_teacup") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.001f to 0f, 0.042f to 0.004f, 0.048f to 0.025f, 0.036f to 0.07f,
                            0.052f to 0.12f, 0.054f to 0.14f, 0.049f to 0.14f, 0.032f to 0.075f, 0.001f to 0.015f
                        ), radialSegments = 20
                    )
                }
                val tea = cache.getOrCreate("item_tea_liquid") {
                    GeometryBuilder.lathe(listOf(0.001f to 0.02f, 0.044f to 0.118f, 0.001f to 0.12f), 14)
                }
                val steam = cache.getOrCreate("fx_plane") { GeometryBuilder.plane(0.12f, 0.18f) }
                root.addChild(SceneNode("glass").apply {
                    mesh = cup
                    material = SceneMaterial("fridge_glass", floatArrayOf(1f, 0.95f, 0.88f), alpha = 0.65f, roughness = 0.12f)
                })
                root.addChild(SceneNode("liquid").apply {
                    mesh = tea
                    material = SceneMaterial("white", floatArrayOf(0.68f, 0.19f, 0.06f), emissive = floatArrayOf(0.09f, 0.03f, 0.01f), roughness = 0.2f)
                })
                root.addChild(SceneNode("steam").apply {
                    mesh = steam
                    setPos(0f, 0.22f, 0f)
                    material = SceneMaterial("steam", floatArrayOf(0.95f, 0.95f, 0.95f), alpha = 0.42f, roughness = 1f, warpAmp = 0.018f)
                })
            }
            "milk" -> {
                val carton = cache.getOrCreate("item_milk_carton") {
                    GeometryBuilder.beveledBox(0.13f, 0.22f, 0.13f, bevel = 0.015f, segments = 4)
                }
                val top = cache.getOrCreate("item_milk_top") {
                    GeometryBuilder.beveledBox(0.12f, 0.06f, 0.07f, bevel = 0.015f, segments = 3)
                }
                root.addChild(SceneNode("carton").apply {
                    mesh = carton
                    setPos(0f, 0.11f, 0f)
                    material = SceneMaterial("label_milk", floatArrayOf(0.96f, 0.96f, 0.94f), roughness = 0.72f)
                })
                root.addChild(SceneNode("top").apply {
                    mesh = top
                    setPos(0f, 0.24f, 0f)
                    setRot(28f, 0f, 0f)
                    material = SceneMaterial("white", floatArrayOf(0.86f, 0.88f, 0.92f), roughness = 0.78f)
                })
            }
            "canned_food" -> {
                val can = cache.getOrCreate("item_can") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.001f to 0f, 0.082f to 0f, 0.086f to 0.01f, 0.081f to 0.018f,
                            0.081f to 0.142f, 0.086f to 0.15f, 0.082f to 0.16f, 0.001f to 0.16f
                        ), radialSegments = 20
                    )
                }
                root.addChild(SceneNode("can").apply {
                    mesh = can
                    material = SceneMaterial("label_can", floatArrayOf(0.88f, 0.76f, 0.64f), roughness = 0.55f)
                })
            }
            "bread" -> {
                val loaf = cache.getOrCreate("item_bread") {
                    GeometryBuilder.displacedHead(
                        rx = 0.13f, ry = 0.075f, rz = 0.085f,
                        elongation = 1f, jawWidth = 1f, socketDepth = 0f, cheekPop = 0f, noseSize = 0f,
                        noiseAmp = 0.012f, seed = 66, latSegs = 12, lonSegs = 16
                    )
                }
                root.addChild(SceneNode("loaf").apply {
                    mesh = loaf
                    setPos(0f, 0.07f, 0f)
                    material = SceneMaterial("label_bread", floatArrayOf(0.92f, 0.72f, 0.45f), roughness = 0.88f)
                })
            }
            "candle" -> {
                val wax = cache.getOrCreate("item_candle_wax") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.001f to 0f, 0.055f to 0.004f, 0.048f to 0.04f, 0.044f to 0.18f,
                            0.048f to 0.20f, 0.040f to 0.205f, 0.001f to 0.195f
                        ), radialSegments = 16, wobbleAmp = 0.009f, wobbleSeed = 11
                    )
                }
                val flame = cache.getOrCreate("item_flame") {
                    GeometryBuilder.lathe(
                        listOf(0.001f to 0f, 0.022f to 0.022f, 0.015f to 0.05f, 0.001f to 0.08f),
                        radialSegments = 10
                    )
                }
                root.addChild(SceneNode("wax").apply {
                    mesh = wax
                    material = SceneMaterial("porcelain", floatArrayOf(0.95f, 0.88f, 0.74f), roughness = 0.65f)
                })
                root.addChild(SceneNode("flame").apply {
                    mesh = flame
                    setPos(0f, 0.205f, 0f)
                    material = SceneMaterial("white", floatArrayOf(1f, 0.85f, 0.35f), emissive = floatArrayOf(1.2f, 0.65f, 0.12f), roughness = 0.2f, warpAmp = 0.008f)
                })
            }
            "salt" -> {
                val pouch = cache.getOrCreate("item_salt") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.001f to 0f, 0.075f to 0.01f, 0.095f to 0.07f, 0.075f to 0.14f,
                            0.032f to 0.175f, 0.048f to 0.22f, 0.001f to 0.20f
                        ), radialSegments = 16, wobbleAmp = 0.012f, wobbleSeed = 51
                    )
                }
                root.addChild(SceneNode("pouch").apply {
                    mesh = pouch
                    material = SceneMaterial("skin_salt", floatArrayOf(0.95f, 0.94f, 0.90f), roughness = 0.92f)
                })
            }
            "battery" -> {
                val cell = cache.getOrCreate("item_battery") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.001f to 0f, 0.048f to 0.004f, 0.050f to 0.018f, 0.048f to 0.155f,
                            0.050f to 0.165f, 0.018f to 0.168f, 0.018f to 0.184f, 0.001f to 0.186f
                        ), radialSegments = 16
                    )
                }
                root.addChild(SceneNode("cell").apply {
                    mesh = cell
                    material = SceneMaterial("label_battery", floatArrayOf(1f, 1f, 1f), roughness = 0.35f)
                })
            }
            "mirror" -> {
                val frame = cache.getOrCreate("item_mirror_frame") {
                    GeometryBuilder.beveledBox(0.20f, 0.27f, 0.035f, bevel = 0.014f, segments = 4)
                }
                val glass = cache.getOrCreate("item_mirror_glass") {
                    GeometryBuilder.plane(0.155f, 0.215f)
                }
                val handle = cache.getOrCreate("item_mirror_handle") {
                    GeometryBuilder.tubeAlongCurve(
                        listOf(Vec3(0f, 0f, 0f), Vec3(0f, -0.10f, 0f), Vec3(0f, -0.18f, 0.006f)),
                        listOf(0.022f, 0.016f, 0.020f), 10
                    )
                }
                root.addChild(SceneNode("frame").apply {
                    mesh = frame
                    setPos(0f, 0.20f, 0f)
                    material = SceneMaterial("brass", floatArrayOf(0.95f, 0.78f, 0.42f), roughness = 0.32f)
                })
                root.addChild(SceneNode("glass").apply {
                    mesh = glass
                    setPos(0f, 0.20f, 0.020f)
                    material = SceneMaterial("fridge_glass", floatArrayOf(0.86f, 0.94f, 1f), emissive = floatArrayOf(0.12f, 0.16f, 0.22f), roughness = 0.05f)
                })
                root.addChild(SceneNode("handle").apply {
                    mesh = handle
                    setPos(0f, 0.08f, 0f)
                    material = SceneMaterial("brass", floatArrayOf(0.86f, 0.68f, 0.34f), roughness = 0.38f)
                })
            }
            "bandage" -> {
                val roll = cache.getOrCreate("item_bandage_roll") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.02f to 0f, 0.068f to 0.004f, 0.072f to 0.045f, 0.068f to 0.09f,
                            0.022f to 0.09f, 0.02f to 0.0f
                        ), radialSegments = 18, wobbleAmp = 0.003f
                    )
                }
                val tail = cache.getOrCreate("item_bandage_tail") {
                    GeometryBuilder.beveledBox(0.13f, 0.085f, 0.01f, bevel = 0.003f, segments = 3)
                }
                root.addChild(SceneNode("roll").apply {
                    mesh = roll
                    material = SceneMaterial("veil_torn", floatArrayOf(0.92f, 0.90f, 0.84f), roughness = 0.9f)
                })
                root.addChild(SceneNode("tail").apply {
                    mesh = tail
                    setPos(0.085f, 0.042f, 0.05f)
                    setRot(0f, -24f, 0f)
                    material = SceneMaterial("veil_torn", floatArrayOf(0.90f, 0.86f, 0.80f), roughness = 0.92f)
                })
            }
            "black_bottle" -> {
                val bottle = cache.getOrCreate("item_black_bottle") {
                    GeometryBuilder.lathe(
                        listOf(
                            0.001f to 0f, 0.072f to 0.008f, 0.084f to 0.07f, 0.070f to 0.16f,
                            0.032f to 0.22f, 0.028f to 0.27f, 0.034f to 0.285f, 0.001f to 0.29f
                        ), radialSegments = 20
                    )
                }
                val smoke = cache.getOrCreate("fx_plane") { GeometryBuilder.plane(0.16f, 0.24f) }
                root.addChild(SceneNode("void_glass").apply {
                    mesh = bottle
                    material = SceneMaterial("white", floatArrayOf(0.07f, 0.05f, 0.11f), emissive = floatArrayOf(0.14f, 0.05f, 0.24f), roughness = 0.1f)
                })
                root.addChild(SceneNode("smoke").apply {
                    mesh = smoke
                    setPos(0f, 0.16f, 0.02f)
                    material = SceneMaterial("steam", floatArrayOf(0.45f, 0.22f, 0.72f), emissive = floatArrayOf(0.12f, 0.04f, 0.2f), alpha = 0.52f, warpAmp = 0.024f)
                })
            }
            else -> {
                // Basement Key
                val ring = cache.getOrCreate("item_key_shaft") {
                    GeometryBuilder.tubeAlongCurve(
                        listOf(Vec3(-0.08f, 0.08f, 0f), Vec3(0.08f, 0.08f, 0f), Vec3(0.08f, 0.04f, 0f)),
                        listOf(0.012f, 0.012f, 0.014f), 8
                    )
                }
                root.addChild(SceneNode("key").apply {
                    mesh = ring
                    material = SceneMaterial("brass", floatArrayOf(0.92f, 0.75f, 0.32f), roughness = 0.3f)
                })
            }
        }
        return root
    }
}
