package com.example.engine

import com.example.game.MonsterAnimMode
import kotlin.math.abs
import kotlin.math.sin

/**
 * Procedural skeletal animator driving entry, idle, talk (jaw/hand sync), anger,
 * camera eye/head tracking, eyelid blinking, and unique attack/jumpscare lunges.
 */
object MonsterAnimator {

    fun animate(
        rig: MonsterRig,
        mode: MonsterAnimMode,
        time: Float,
        lookTargetYawDeg: Float,
        lookTargetPitchDeg: Float,
        isSpeaking: Boolean
    ) {
        val id = rig.monsterId
        val breath = sin(time * 2.1f)
        val slowSway = sin(time * 0.9f)

        // Reset base spine offsets
        var baseHipY = when (id) {
            9 -> 1.65f
            8 -> 0.92f
            7 -> 1.55f
            else -> 0.92f
        }
        var spineRotX = when (id) {
            1 -> 18f
            7 -> 180f
            11 -> 26f
            else -> 0f
        }
        var spineRotZ = slowSway * 2.2f
        var neckRotX = 0f
        var neckRotZ = 0f
        var headRotY = lookTargetYawDeg.coerceIn(-38f, 38f)
        var headRotX = lookTargetPitchDeg.coerceIn(-22f, 22f)
        var headRotZ = 0f
        var jawRotX = if (isSpeaking || mode == MonsterAnimMode.TALK) abs(sin(time * 13f)) * 22f else 0f
        var armSwing = 0f

        when (mode) {
            MonsterAnimMode.ENTER -> {
                // Signature entry sway/rise per creature
                spineRotX += sin(time * 5.2f) * 8f
                baseHipY += sin(time * 4.4f) * 0.05f
                armSwing = 16f
            }
            MonsterAnimMode.IDLE -> {
                when (id) {
                    1 -> headRotZ = sin(time * 1.1f) * 18f // Tall man tilts head slowly
                    2 -> armSwing = sin(time * 1.6f) * 12f // Wet bride rotates ring
                    3 -> headRotZ = if ((time % 4f) > 3.2f) 14f else 0f // delayed twitch
                    5 -> armSwing = 14f // Six hands playfully shifting
                    6 -> headRotZ = sin(time * 2.4f) * 10f
                    7 -> headRotY = sin(time * 0.7f) * 165f // 180° ceiling crawler spin!
                    8 -> rig.extras.firstOrNull()?.setRot(0f, sin(time * 7f) * 28f, 0f) // Reversed wagging tail
                    9 -> neckRotZ = sin(time * 1.3f) * 12f
                    10 -> armSwing = 18f // Writing on glass
                    11 -> armSwing = sin(time * 3.5f) * 8f // Pouring salt
                    12 -> armSwing = 15f // Taking notes
                    13 -> headRotY = -lookTargetYawDeg * 0.7f // Delayed mirror mimic
                    14 -> baseHipY += breath * 0.04f // Breathing with counter
                }
            }
            MonsterAnimMode.TALK -> {
                headRotX += sin(time * 6.5f) * 5f
                armSwing = sin(time * 5.5f) * 14f
                jawRotX = abs(sin(time * 14f)) * 28f
            }
            MonsterAnimMode.ANGRY -> {
                spineRotX += 14f
                headRotZ = sin(time * 22f) * 6f
                jawRotX = 24f + abs(sin(time * 18f)) * 18f
                armSwing = 32f
                baseHipY += abs(sin(time * 10f)) * 0.06f
            }
            MonsterAnimMode.ATTACK -> {
                // Violent lunge + wide jaw
                val lunge = abs(sin(time * 16f))
                spineRotX += 26f * lunge
                neckRotX = if (id == 1 || id == 12) 32f * lunge else 12f
                headRotZ = sin(time * 28f) * 12f
                jawRotX = if (id == 3) 68f else 48f
                armSwing = 55f
            }
        }

        // Apply skeletal transforms
        rig.spine.setPos(0f, baseHipY + breath * 0.025f, 0f)
        rig.spine.setRot(spineRotX, 0f, spineRotZ)
        rig.neck.setRot(neckRotX, 0f, neckRotZ)
        rig.head.setRot(headRotX, headRotY, headRotZ)
        rig.jaw.setRot(jawRotX, 0f, 0f)

        // Blink eyelids naturally every ~3.4s (never blink during anger/attack)
        val blinkCycle = time % 3.4f
        val lidClose = if (mode == MonsterAnimMode.ATTACK || mode == MonsterAnimMode.ANGRY) 0.04f
        else if (blinkCycle > 3.22f) -0.028f else 0f
        rig.eyelidL.posY = if (id == 9) 0.24f + lidClose * 3f else 0.062f + lidClose
        rig.eyelidR.posY = 0.062f + lidClose

        // Animate arms (independent waving for 6-handed child & tentacles!)
        rig.arms.forEachIndexed { idx, arm ->
            val side = if (idx % 2 == 0) -1f else 1f
            val wave = sin(time * (2.2f + idx * 0.65f) + idx * 1.1f)
            if (id == 9) {
                arm.rotZ = (idx * 60f) + wave * 18f
                arm.rotX = wave * 14f
            } else {
                arm.rotX = -16f - armSwing * 0.65f + wave * 12f
                arm.rotZ = side * (16f + idx * 8f) + wave * 9f
            }
        }

        // Subtle leg shift
        rig.legs.forEachIndexed { idx, leg ->
            if (mode == MonsterAnimMode.ENTER) {
                leg.rotX = sin(time * 6f + idx * Math.PI.toFloat()) * 16f
            } else {
                leg.rotX = sin(time * 0.9f + idx) * 2.5f
            }
        }
    }
}
