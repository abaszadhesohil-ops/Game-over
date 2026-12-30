package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class MonsterRig(
    val monsterId: Int,
    val root: SceneNode,
    val spine: SceneNode,
    val neck: SceneNode,
    val head: SceneNode,
    val jaw: SceneNode,
    val eyeL: SceneNode,
    val eyeR: SceneNode,
    val eyelidL: SceneNode,
    val eyelidR: SceneNode,
    val arms: List<SceneNode>,
    val legs: List<SceneNode>,
    val extras: List<SceneNode>
)

/**
 * Builds articulated hierarchical skeletal rigs for all 14 monsters procedurally.
 * No external .glb or raw primitive shapes: every limb is variable-radius TubeGeometry,
 * heads are displaced high-density spheres, teeth are individual crooked cones,
 * garments are pleated torn skirts, and hair is curved narrow ribbon tubes.
 */
class MonsterBuilder(private val cache: MeshCache) {

    fun build(monsterId: Int): MonsterRig {
        val root = SceneNode("monster_$monsterId")
        val spine = SceneNode("spine")
        val neck = SceneNode("neck")
        val head = SceneNode("head")
        val jaw = SceneNode("jaw")
        val eyeL = SceneNode("eyeL")
        val eyeR = SceneNode("eyeR")
        val eyelidL = SceneNode("eyelidL")
        val eyelidR = SceneNode("eyelidR")
        val arms = mutableListOf<SceneNode>()
        val legs = mutableListOf<SceneNode>()
        val extras = mutableListOf<SceneNode>()

        // Shared procedural meshes cached safely
        val eyeSphere = cache.getOrCreate("m_eye_sphere") {
            GeometryBuilder.displacedHead(0.032f, 0.032f, 0.032f, socketDepth = 0f, cheekPop = 0f, noseSize = 0f, noiseAmp = 0f, latSegs = 10, lonSegs = 12)
        }
        val lidMesh = cache.getOrCreate("m_eyelid") {
            GeometryBuilder.beveledBox(0.068f, 0.034f, 0.03f, bevel = 0.012f, segments = 3)
        }
        val toothMesh = cache.getOrCreate("m_tooth") { GeometryBuilder.tooth(0.012f, 0.028f) }

        fun makeLimbTube(key: String, len: Float, rTop: Float, rMid: Float, rEnd: Float, bendZ: Float = 0.06f): GpuMesh {
            return cache.getOrCreate(key) {
                GeometryBuilder.tubeAlongCurve(
                    listOf(
                        Vec3(0f, 0f, 0f),
                        Vec3(0f, -len * 0.36f, bendZ * 0.4f),
                        Vec3(0f, -len * 0.7f, bendZ),
                        Vec3(0f, -len, bendZ * 0.5f)
                    ),
                    listOf(rTop, rMid, rMid * 0.85f, rEnd),
                    radialSegments = 10
                )
            }
        }

        fun attachTeeth(parent: SceneNode, count: Int, spread: Float, yOff: Float, zOff: Float) {
            for (i in 0 until count) {
                val t = if (count > 1) (i.toFloat() / (count - 1)) - 0.5f else 0f
                val tooth = SceneNode("tooth_$i").apply {
                    mesh = toothMesh
                    setPos(t * spread, yOff - (i % 2) * 0.005f, zOff - kotlin.math.abs(t) * 0.03f)
                    setRot(180f + (i % 3 - 1) * 14f, 0f, (i % 2 * 2 - 1) * 10f)
                    setScale(0.9f + (i % 3) * 0.25f, 0.8f + ((i + 1) % 3) * 0.32f, 1f)
                    material = SceneMaterial("porcelain", floatArrayOf(0.95f, 0.90f, 0.76f), roughness = 0.42f)
                }
                parent.addChild(tooth)
            }
        }

        fun attachHairStrands(parent: SceneNode, count: Int, tex: String, color: FloatArray, len: Float) {
            for (i in 0 until count) {
                val ang = -PI.toFloat() * 0.65f + (i.toFloat() / (count - 1).coerceAtLeast(1)) * PI.toFloat() * 1.3f
                val strandMesh = cache.getOrCreate("hair_${monsterId}_$i") {
                    GeometryBuilder.tubeAlongCurve(
                        listOf(
                            Vec3(sin(ang) * 0.12f, 0.14f, -cos(ang) * 0.11f),
                            Vec3(sin(ang) * 0.16f, 0.02f, -cos(ang) * 0.14f + 0.02f),
                            Vec3(sin(ang) * 0.19f + 0.03f, -len * 0.5f, -cos(ang) * 0.15f),
                            Vec3(sin(ang) * 0.16f - 0.02f, -len, -cos(ang) * 0.13f)
                        ),
                        listOf(0.018f, 0.015f, 0.011f, 0.004f),
                        radialSegments = 6
                    )
                }
                parent.addChild(SceneNode("hair_$i").apply {
                    mesh = strandMesh
                    material = SceneMaterial(tex, color, roughness = 0.85f, warpAmp = 0.008f)
                })
            }
        }

        // Default base materials tuned per monster
        val skinTex = when (monsterId) {
            2 -> "skin_drowned"
            10 -> "skin_frost"
            11 -> "skin_salt"
            14 -> "skin_bark"
            6 -> "porcelain"
            8 -> "fur_dog"
            13 -> "suit_dark"
            else -> "skin_pale"
        }
        val coatTex = when (monsterId) {
            1 -> "coat_wet"
            2, 10 -> "veil_torn"
            4, 12, 13 -> "suit_dark"
            5, 11 -> "cloth_red"
            6 -> "cloth_red"
            8 -> "fur_dog"
            14 -> "skin_bark"
            else -> "coat_wet"
        }
        val eyeTex = when (monsterId) {
            10 -> "eye_cold"
            9, 14 -> "eye_amber"
            13 -> "eye_void"
            else -> "eye_dark"
        }

        // Special monster architectures
        when (monsterId) {
            9 -> {
                // Pipe Entity: giant eye + 6 undulating TubeGeometry tentacles
                root.addChild(spine.apply { setPos(0f, 1.65f, 0f) })
                spine.addChild(neck)
                neck.addChild(head)
                val bigEye = cache.getOrCreate("pipe_big_eye") {
                    GeometryBuilder.displacedHead(0.32f, 0.30f, 0.28f, socketDepth = 0f, cheekPop = 0f, noseSize = 0f, noiseAmp = 0.01f)
                }
                head.addChild(eyeL.apply {
                    mesh = bigEye
                    material = SceneMaterial("eye_amber", floatArrayOf(1f, 0.9f, 0.72f), emissive = floatArrayOf(0.55f, 0.25f, 0.06f), roughness = 0.1f)
                })
                head.addChild(eyelidL.apply {
                    mesh = cache.getOrCreate("pipe_lid") { GeometryBuilder.beveledBox(0.58f, 0.16f, 0.36f, 0.05f, 4) }
                    setPos(0f, 0.24f, 0.04f)
                    material = SceneMaterial("rust_metal", floatArrayOf(0.35f, 0.25f, 0.20f))
                })
                head.addChild(jaw)
                head.addChild(eyeR)
                head.addChild(eyelidR)

                for (i in 0 until 6) {
                    val ang = i * (2f * PI.toFloat() / 6f)
                    val tNode = SceneNode("tentacle_$i").apply {
                        setPos(cos(ang) * 0.26f, sin(ang) * 0.24f, -0.05f)
                        setRot(0f, 0f, (ang * 180f / PI.toFloat()))
                        mesh = cache.getOrCreate("pipe_tent_$i") {
                            GeometryBuilder.tubeAlongCurve(
                                listOf(
                                    Vec3(0f, 0f, 0f),
                                    Vec3(0.35f, 0.15f, 0.18f),
                                    Vec3(0.62f, -0.18f, 0.36f),
                                    Vec3(0.88f, 0.06f, 0.45f)
                                ),
                                listOf(0.085f, 0.062f, 0.04f, 0.014f), 9
                            )
                        }
                        material = SceneMaterial("skin_drowned", floatArrayOf(0.36f, 0.42f, 0.45f), roughness = 0.25f, warpAmp = 0.03f)
                    }
                    spine.addChild(tNode)
                    arms.add(tNode)
                }
                return MonsterRig(monsterId, root, spine, neck, head, jaw, eyeL, eyeR, eyelidL, eyelidR, arms, legs, extras)
            }
            8 -> {
                // Smiling Dog: muscular arched quadruped with human-like crooked teeth smile & wagging tail
                root.addChild(spine.apply { setPos(0f, 0.92f, 0f) })
                val bodyMesh = cache.getOrCreate("dog_body") {
                    GeometryBuilder.tubeAlongCurve(
                        listOf(Vec3(0f, 0f, -0.55f), Vec3(0f, 0.12f, -0.1f), Vec3(0f, 0.22f, 0.32f), Vec3(0f, 0.18f, 0.56f)),
                        listOf(0.20f, 0.24f, 0.28f, 0.22f), 14
                    )
                }
                spine.addChild(SceneNode("torso").apply {
                    mesh = bodyMesh
                    material = SceneMaterial("fur_dog", floatArrayOf(0.55f, 0.42f, 0.34f), roughness = 0.95f)
                })
                neck.setPos(0f, 0.22f, 0.56f)
                spine.addChild(neck)
                val dogHeadMesh = cache.getOrCreate("dog_head") {
                    GeometryBuilder.displacedHead(0.19f, 0.18f, 0.28f, elongation = 0.95f, jawWidth = 1.05f, noseSize = 0.09f, noiseAmp = 0.012f, seed = 88)
                }
                head.mesh = dogHeadMesh
                head.material = SceneMaterial("fur_dog", floatArrayOf(0.62f, 0.48f, 0.38f), roughness = 0.92f)
                head.setPos(0f, 0.08f, 0.14f)
                neck.addChild(head)
                // Human-like wide teeth smile!
                jaw.setPos(0f, -0.05f, 0.20f)
                head.addChild(jaw)
                attachTeeth(jaw, 9, 0.22f, 0.015f, 0.08f)
                attachTeeth(head, 9, 0.22f, -0.02f, 0.26f)

                head.addChild(eyeL.apply {
                    mesh = eyeSphere; setPos(-0.08f, 0.06f, 0.19f)
                    material = SceneMaterial("eye_amber", floatArrayOf(1f, 0.9f, 0.7f), emissive = floatArrayOf(0.35f, 0.18f, 0.05f))
                })
                head.addChild(eyeR.apply {
                    mesh = eyeSphere; setPos(0.08f, 0.06f, 0.19f)
                    material = SceneMaterial("eye_amber", floatArrayOf(1f, 0.9f, 0.7f), emissive = floatArrayOf(0.35f, 0.18f, 0.05f))
                })
                head.addChild(eyelidL.apply { mesh = lidMesh; setPos(-0.08f, 0.085f, 0.20f); material = SceneMaterial("fur_dog") })
                head.addChild(eyelidR.apply { mesh = lidMesh; setPos(0.08f, 0.085f, 0.20f); material = SceneMaterial("fur_dog") })

                val dogLeg = makeLimbTube("dog_leg", 0.78f, 0.09f, 0.065f, 0.048f, -0.08f)
                listOf(Vec3(-0.18f, 0.08f, 0.36f), Vec3(0.18f, 0.08f, 0.36f), Vec3(-0.16f, -0.02f, -0.45f), Vec3(0.16f, -0.02f, -0.45f)).forEachIndexed { i, p ->
                    val l = SceneNode("dog_leg_$i").apply {
                        mesh = dogLeg; setPos(p.x, p.y, p.z)
                        material = SceneMaterial("fur_dog", floatArrayOf(0.45f, 0.36f, 0.30f))
                    }
                    spine.addChild(l)
                    legs.add(l)
                }
                // Reversed wagging tail
                val tail = SceneNode("dog_tail").apply {
                    setPos(0f, 0.05f, -0.58f)
                    mesh = cache.getOrCreate("dog_tail_m") {
                        GeometryBuilder.tubeAlongCurve(listOf(Vec3(0f, 0f, 0f), Vec3(0f, 0.2f, -0.22f), Vec3(0f, 0.42f, -0.18f)), listOf(0.055f, 0.036f, 0.015f), 8)
                    }
                    material = SceneMaterial("fur_dog", floatArrayOf(0.38f, 0.28f, 0.22f))
                }
                spine.addChild(tail)
                extras.add(tail)
                return MonsterRig(monsterId, root, spine, neck, head, jaw, eyeL, eyeR, eyelidL, eyelidR, arms, legs, extras)
            }
        }

        // Humanoid-based articulated skeletal hierarchy (monsters 1..7, 10..14)
        val heightScale = when (monsterId) {
            1 -> 1.42f // Tall Man (~3m hunched)
            5 -> 0.72f // Six-Handed Child
            10 -> 0.80f // Nazanin / Fridge Girl
            11 -> 0.88f // Hunched Salt Woman
            else -> 1.04f
        }
        val shoulderWidth = when (monsterId) {
            1 -> 0.28f
            5 -> 0.24f
            14 -> 0.32f
            else -> 0.25f
        }
        val torsoHeight = if (monsterId == 1) 0.78f else 0.62f

        root.setUniformScale(heightScale)
        val hipY = if (monsterId == 7) 1.55f else 0.92f
        spine.setPos(0f, hipY, 0f)
        if (monsterId == 7) spine.setRot(180f, 0f, 0f) // Inverted ceiling crawler!
        if (monsterId == 1) spine.setRot(18f, 0f, 0f) // Bent under ceiling
        if (monsterId == 11) spine.setRot(26f, 0f, 0f) // Hunched old woman
        root.addChild(spine)

        // Variable-radius sculpted torso spine
        val torsoMesh = cache.getOrCreate("torso_$monsterId") {
            GeometryBuilder.tubeAlongCurve(
                listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, torsoHeight * 0.38f, 0.02f),
                    Vec3(0f, torsoHeight * 0.78f, -0.02f),
                    Vec3(0f, torsoHeight, 0f)
                ),
                listOf(0.15f, if (monsterId == 1) 0.13f else 0.18f, if (monsterId == 1) 0.17f else 0.23f, 0.12f),
                radialSegments = 14
            )
        }
        spine.addChild(SceneNode("torso").apply {
            mesh = torsoMesh
            material = SceneMaterial(coatTex, if (monsterId == 1) floatArrayOf(0.68f, 0.74f, 0.80f) else floatArrayOf(0.92f, 0.90f, 0.88f), roughness = if (monsterId in listOf(1, 2)) 0.35f else 0.88f)
        })

        // Pleated torn coat/veil skirt
        val skirtMesh = cache.getOrCreate("skirt_$monsterId") {
            GeometryBuilder.tornClothSkirt(
                topRadius = 0.19f,
                bottomRadius = if (monsterId == 2) 0.44f else 0.32f,
                height = if (monsterId == 2) 0.92f else 0.65f,
                pleats = if (monsterId == 2) 12 else 8,
                tearAmp = 0.11f,
                seed = monsterId * 17
            )
        }
        spine.addChild(SceneNode("skirt").apply {
            mesh = skirtMesh; setPos(0f, 0.12f, 0f)
            material = SceneMaterial(coatTex, if (monsterId == 2) floatArrayOf(0.75f, 0.84f, 0.90f) else floatArrayOf(0.86f, 0.84f, 0.82f), alpha = if (monsterId == 10) 0.78f else 1f, warpAmp = 0.015f)
        })

        // Tall man protruding vertebrae bumps along spine
        if (monsterId == 1 || monsterId == 11) {
            val spineBoneMesh = cache.getOrCreate("m_vertebra") { GeometryBuilder.beveledBox(0.055f, 0.048f, 0.06f, 0.018f, 3) }
            for (v in 0..4) {
                spine.addChild(SceneNode("vert_$v").apply {
                    mesh = spineBoneMesh; setPos(0f, 0.12f + v * 0.14f, -0.14f)
                    material = SceneMaterial("porcelain", floatArrayOf(0.82f, 0.78f, 0.72f))
                })
            }
        }

        // Articulated neck (extra long for Tall Man & Inspector!)
        val neckLen = when (monsterId) {
            1 -> 0.36f
            12 -> 0.34f
            else -> 0.14f
        }
        val neckMesh = cache.getOrCreate("neck_$monsterId") {
            GeometryBuilder.tubeAlongCurve(
                listOf(Vec3(0f, 0f, 0f), Vec3(0f, neckLen * 0.5f, 0.015f), Vec3(0f, neckLen, 0f)),
                listOf(0.068f, 0.052f, 0.058f), 10
            )
        }
        neck.setPos(0f, torsoHeight, 0f)
        if (monsterId != 6) {
            neck.addChild(SceneNode("neck_mesh").apply {
                mesh = neckMesh
                material = SceneMaterial(skinTex, floatArrayOf(0.92f, 0.88f, 0.86f))
            })
        }
        spine.addChild(neck)

        // Sculpted displaced head (Mask Seller has hollow porcelain mask facing front!)
        head.setPos(0f, neckLen + 0.12f, 0.01f)
        val headMesh = cache.getOrCreate("head_$monsterId") {
            GeometryBuilder.displacedHead(
                rx = if (monsterId == 1) 0.12f else 0.14f,
                ry = if (monsterId == 1) 0.19f else 0.17f,
                rz = if (monsterId == 6) 0.06f else 0.155f,
                elongation = if (monsterId == 1) 1.15f else 1.0f,
                jawWidth = if (monsterId == 3) 1.12f else 0.82f,
                socketDepth = 0.03f,
                cheekPop = 0.022f,
                noseSize = if (monsterId == 4) 0.042f else 0.028f,
                seed = monsterId * 29
            )
        }
        head.mesh = headMesh
        head.material = SceneMaterial(
            skinTex,
            if (monsterId == 13) floatArrayOf(0.20f, 0.20f, 0.24f) else floatArrayOf(0.96f, 0.94f, 0.92f),
            emissive = if (monsterId == 10) floatArrayOf(0.06f, 0.14f, 0.22f) else floatArrayOf(0f, 0f, 0f),
            roughness = if (monsterId == 6) 0.18f else 0.72f
        )
        neck.addChild(head)

        // Jaw + crooked individual teeth
        jaw.setPos(0f, -0.095f, 0.04f)
        head.addChild(jaw)
        val jawBar = cache.getOrCreate("m_jaw_bar") { GeometryBuilder.beveledBox(0.11f, 0.045f, 0.08f, 0.018f, 3) }
        jaw.addChild(SceneNode("jaw_mesh").apply {
            mesh = jawBar; setPos(0f, -0.01f, 0.035f)
            material = SceneMaterial(skinTex, floatArrayOf(0.84f, 0.78f, 0.76f))
        })
        if (monsterId != 13) {
            attachTeeth(jaw, if (monsterId == 3) 8 else 6, 0.11f, 0.026f, 0.072f)
            attachTeeth(head, 6, 0.105f, -0.068f, 0.115f)
        }

        // Painted eyes + animated eyelids (Doppelganger has dark void face!)
        if (monsterId != 13) {
            head.addChild(eyeL.apply {
                mesh = eyeSphere; setPos(-0.048f, 0.032f, 0.12f)
                material = SceneMaterial(eyeTex, floatArrayOf(1f, 1f, 1f), emissive = if (monsterId in listOf(1, 10, 14)) floatArrayOf(0.22f, 0.18f, 0.12f) else floatArrayOf(0f, 0f, 0f), roughness = 0.08f)
            })
            head.addChild(eyeR.apply {
                mesh = eyeSphere; setPos(0.048f, 0.032f, 0.12f)
                material = SceneMaterial(eyeTex, floatArrayOf(1f, 1f, 1f), emissive = if (monsterId in listOf(1, 10, 14)) floatArrayOf(0.22f, 0.18f, 0.12f) else floatArrayOf(0f, 0f, 0f), roughness = 0.08f)
            })
            head.addChild(eyelidL.apply { mesh = lidMesh; setPos(-0.048f, 0.062f, 0.125f); material = SceneMaterial(skinTex) })
            head.addChild(eyelidR.apply { mesh = lidMesh; setPos(0.048f, 0.062f, 0.125f); material = SceneMaterial(skinTex) })
        }

        // Curved hair strands for Bride, Fridge Girl, Salt Woman, Tall Man
        if (monsterId in listOf(1, 2, 10, 11)) {
            val hColor = when (monsterId) {
                2 -> floatArrayOf(0.10f, 0.12f, 0.16f)
                10 -> floatArrayOf(0.68f, 0.84f, 0.94f)
                11 -> floatArrayOf(0.84f, 0.82f, 0.78f)
                else -> floatArrayOf(0.14f, 0.12f, 0.12f)
            }
            attachHairStrands(head, 7, coatTex, hColor, if (monsterId == 2) 0.48f else 0.28f)
        }

        // Signature props per monster!
        when (monsterId) {
            4 -> {
                // Fedora hat + twisted cane
                val hat = cache.getOrCreate("fedora_hat") {
                    GeometryBuilder.lathe(listOf(0.24f to 0f, 0.26f to 0.015f, 0.14f to 0.03f, 0.13f to 0.15f, 0.001f to 0.16f), 20)
                }
                head.addChild(SceneNode("hat").apply { mesh = hat; setPos(0f, 0.12f, 0f); material = SceneMaterial("suit_dark") })
                val cane = cache.getOrCreate("twisted_cane") {
                    GeometryBuilder.tubeAlongCurve(listOf(Vec3(0f, 0f, 0f), Vec3(0.03f, -0.35f, 0.02f), Vec3(-0.02f, -0.75f, 0f), Vec3(0f, -1.05f, 0f)), listOf(0.025f, 0.022f, 0.019f, 0.015f), 8)
                }
                extras.add(spine.addChild(SceneNode("cane").apply { mesh = cane; setPos(0.32f, 0.18f, 0.14f); material = SceneMaterial("wood_dark") }))
            }
            6 -> {
                // Extra hanging porcelain masks on Mask Seller's robe
                val maskMini = cache.getOrCreate("mini_mask") {
                    GeometryBuilder.displacedHead(0.085f, 0.11f, 0.03f, socketDepth = 0.015f, latSegs = 10, lonSegs = 12)
                }
                for (mi in 0..2) {
                    val mNode = SceneNode("hanging_mask_$mi").apply {
                        mesh = maskMini
                        setPos(-0.18f + mi * 0.18f, 0.25f - (mi % 2) * 0.08f, 0.18f)
                        setRot(0f, (mi - 1) * 18f, (mi - 1) * 10f)
                        material = SceneMaterial("porcelain", floatArrayOf(0.95f, 0.90f, 0.85f), roughness = 0.18f)
                    }
                    spine.addChild(mNode)
                    extras.add(mNode)
                }
            }
            11 -> {
                // Sharp protruding salt crystals on Salt Woman
                val crystal = cache.getOrCreate("salt_crystal") { GeometryBuilder.tooth(0.045f, 0.18f) }
                for (ci in 0..4) {
                    val cNode = SceneNode("crystal_$ci").apply {
                        mesh = crystal
                        setPos(-0.18f + ci * 0.09f, 0.45f + (ci % 2) * 0.14f, -0.05f)
                        setRot(-18f + ci * 9f, 0f, -30f + ci * 15f)
                        material = SceneMaterial("skin_salt", floatArrayOf(0.96f, 0.98f, 1f), emissive = floatArrayOf(0.15f, 0.18f, 0.20f), roughness = 0.12f)
                    }
                    spine.addChild(cNode)
                    extras.add(cNode)
                }
            }
            12 -> {
                // Inspector's clipboard & round spectacles
                val clip = cache.getOrCreate("inspector_clip") { GeometryBuilder.beveledBox(0.24f, 0.30f, 0.028f, 0.008f, 3) }
                extras.add(spine.addChild(SceneNode("clipboard").apply {
                    mesh = clip; setPos(0.26f, 0.26f, 0.22f); setRot(-18f, -24f, 0f)
                    material = SceneMaterial("diary_page", floatArrayOf(0.92f, 0.86f, 0.72f))
                }))
                val spec = cache.getOrCreate("spectacle_ring") {
                    val pts = (0..12).map { val a = (it / 12f) * 2f * PI.toFloat(); Vec3(cos(a) * 0.04f, sin(a) * 0.04f, 0f) }
                    GeometryBuilder.tubeAlongCurve(pts, List(pts.size) { 0.006f }, 6, false)
                }
                head.addChild(SceneNode("spec_l").apply { mesh = spec; setPos(-0.048f, 0.032f, 0.158f); material = SceneMaterial("brass") })
                head.addChild(SceneNode("spec_r").apply { mesh = spec; setPos(0.048f, 0.032f, 0.158f); material = SceneMaterial("brass") })
            }
            14 -> {
                // Farhad's living wooden roots merging from chest into counter
                for (ri in 0..3) {
                    val rootN = SceneNode("farhad_chest_root_$ri").apply {
                        mesh = cache.getOrCreate("f_chest_root_$ri") {
                            GeometryBuilder.tubeAlongCurve(
                                listOf(Vec3(-0.18f + ri * 0.12f, 0.32f, 0.06f), Vec3(-0.28f + ri * 0.18f, 0.05f, 0.14f), Vec3(-0.35f + ri * 0.22f, -0.45f, 0.22f)),
                                listOf(0.05f, 0.04f, 0.025f), 8
                            )
                        }
                        material = SceneMaterial("skin_bark", floatArrayOf(0.75f, 0.50f, 0.32f), warpAmp = 0.012f)
                    }
                    spine.addChild(rootN)
                    extras.add(rootN)
                }
            }
        }

        // Articulated arms (6 arms for Six-Handed Child, long fingered arms for Tall Man!)
        val armCount = if (monsterId == 5) 6 else 2
        val armLen = if (monsterId == 1) 0.92f else 0.58f
        val armMesh = makeLimbTube("arm_$monsterId", armLen, 0.055f, 0.042f, 0.028f, 0.08f)
        val fingerMesh = cache.getOrCreate("finger_$monsterId") {
            GeometryBuilder.tubeAlongCurve(
                listOf(Vec3(0f, 0f, 0f), Vec3(0f, if (monsterId == 1) -0.14f else -0.07f, 0.02f)),
                listOf(0.012f, 0.005f), 6
            )
        }

        for (ai in 0 until armCount) {
            val isLeft = ai % 2 == 0
            val pairIdx = ai / 2
            val armNode = SceneNode("arm_$ai").apply {
                setPos(
                    (if (isLeft) -1f else 1f) * (shoulderWidth + pairIdx * 0.04f),
                    torsoHeight - 0.06f - pairIdx * 0.16f,
                    pairIdx * 0.06f
                )
                setRot(-12f + pairIdx * 10f, 0f, (if (isLeft) -16f else 16f) + pairIdx * (if (isLeft) -18f else 18f))
                mesh = armMesh
                material = SceneMaterial(skinTex, floatArrayOf(0.90f, 0.86f, 0.84f))
                // Individual fingers (double-length for Tall Man; extra finger cue for Mimic)
                val fingerCount = if (monsterId == 3 && isLeft) 5 else 4
                for (fi in 0 until fingerCount) {
                    addChild(SceneNode("finger_$fi").apply {
                        mesh = fingerMesh
                        setPos(-0.022f + fi * 0.014f, -armLen, 0.04f)
                        setRot(18f, 0f, (fi - 1.5f) * 10f)
                        material = SceneMaterial(skinTex)
                    })
                }
            }
            spine.addChild(armNode)
            arms.add(armNode)
        }

        // Legs
        val legLen = 0.88f
        val legMesh = makeLimbTube("leg_$monsterId", legLen, 0.075f, 0.056f, 0.045f, -0.03f)
        for (li in 0..1) {
            val isLeft = li == 0
            val legNode = SceneNode("leg_$li").apply {
                mesh = legMesh
                setPos(if (isLeft) -0.10f else 0.10f, 0.02f, 0f)
                material = SceneMaterial(coatTex, floatArrayOf(0.75f, 0.72f, 0.70f))
            }
            spine.addChild(legNode)
            legs.add(legNode)
        }

        return MonsterRig(monsterId, root, spine, neck, head, jaw, eyeL, eyeR, eyelidL, eyelidR, arms, legs, extras)
    }
}
