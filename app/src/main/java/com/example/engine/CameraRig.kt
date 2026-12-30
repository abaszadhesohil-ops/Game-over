package com.example.engine

import com.example.game.ShopZone
import kotlin.math.cos
import kotlin.math.sin

class CameraRig {
    var pos = Vec3(0f, 1.62f, 1.35f)
        private set
    var target = Vec3(0f, 1.48f, -1.6f)
        private set

    private var desiredPos = pos
    private var desiredTarget = target

    var lookYaw = 0f
    var lookPitch = 0f

    // Orbit controls for Model Viewer
    var viewerYaw = 15f
    var viewerPitch = 10f
    var viewerDistance = 3.2f

    private var shakeOffset = Vec3()

    fun setZoneTarget(zone: ShopZone, hiding: Boolean) {
        if (hiding) {
            desiredPos = Vec3(0f, 0.72f, 0.52f)
            desiredTarget = Vec3(0f, 0.85f, -0.55f)
            return
        }
        when (zone) {
            ShopZone.COUNTER -> {
                desiredPos = Vec3(0f, 1.62f, 1.35f)
                desiredTarget = Vec3(0f, 1.50f, -1.8f)
            }
            ShopZone.ENTRANCE -> {
                desiredPos = Vec3(0f, 1.62f, -1.25f)
                desiredTarget = Vec3(0f, 1.68f, -4.35f)
            }
            ShopZone.HALLWAY -> {
                desiredPos = Vec3(-2.3f, 1.58f, 0.9f)
                desiredTarget = Vec3(-3.8f, 1.65f, 2.8f)
            }
            ShopZone.STORAGE -> {
                desiredPos = Vec3(0.45f, 1.64f, 3.35f)
                desiredTarget = Vec3(0.55f, 1.45f, 5.55f)
            }
            ShopZone.FRIDGE -> {
                desiredPos = Vec3(1.55f, 1.55f, 1.25f)
                desiredTarget = Vec3(3.45f, 1.32f, 1.25f)
            }
            ShopZone.SHELVES -> {
                desiredPos = Vec3(-0.95f, 1.58f, 1.4f)
                desiredTarget = Vec3(-2.95f, 1.42f, 1.4f)
            }
            ShopZone.BASEMENT -> {
                desiredPos = Vec3(0f, -2.0f, 2.85f)
                desiredTarget = Vec3(0f, -2.5f, 5.2f)
            }
        }
    }

    fun setMenuOrbit(time: Float) {
        desiredPos = Vec3(sin(time * 0.22f) * 1.4f, 1.72f + sin(time * 0.35f) * 0.08f, 1.25f + cos(time * 0.18f) * 0.55f)
        desiredTarget = Vec3(sin(time * 0.14f) * 0.3f, 1.52f, -2.4f)
    }

    fun setEndingShot(endingId: Int, elapsed: Float) {
        val t = (elapsed * 0.16f).coerceIn(0f, 1f)
        when (endingId) {
            1 -> { // Replaced: inside mirror looking back
                desiredPos = Vec3(sin(t * 2f) * 0.4f, 1.58f, -1.8f)
                desiredTarget = Vec3(0f, 1.5f, 0.8f)
            }
            2 -> { // Inside pipe
                desiredPos = Vec3(0.1f, Math3D.lerp(2.2f, -1.8f, t), 4.2f)
                desiredTarget = Vec3(-0.2f, -2.5f, 5.2f)
            }
            3 -> { // Frozen inside fridge
                desiredPos = Vec3(Math3D.lerp(1.7f, 2.7f, t), 1.45f, 1.25f)
                desiredTarget = Vec3(3.45f, 1.35f, 1.25f)
            }
            else -> { // Rain clearing / dawn doorway pan
                desiredPos = Vec3(Math3D.lerp(-1.2f, 0.9f, t), 1.65f, Math3D.lerp(1.6f, -1.2f, t))
                desiredTarget = Vec3(0f, 1.65f, -4.3f)
            }
        }
    }

    fun setModelViewerCamera() {
        val yr = Math.toRadians(viewerYaw.toDouble()).toFloat()
        val pr = Math.toRadians(viewerPitch.coerceIn(-25f, 55f).toDouble()).toFloat()
        val d = viewerDistance.coerceIn(1.2f, 6.2f)
        pos = Vec3(sin(yr) * cos(pr) * d, 1.25f + sin(pr) * d, cos(yr) * cos(pr) * d)
        target = Vec3(0f, 1.20f, 0f)
    }

    fun update(dt: Float, time: Float, shakeAmount: Float, immediate: Boolean = false) {
        val blend = if (immediate) 1f else (dt * 4.5f).coerceIn(0f, 1f)
        pos = Math3D.lerpVec(pos, desiredPos, blend)
        target = Math3D.lerpVec(target, desiredTarget, blend)

        // Subtle breathing micro-bob
        val bobY = sin(time * 1.4f) * 0.014f
        if (shakeAmount > 0.01f) {
            shakeOffset = Vec3(
                sin(time * 58f) * shakeAmount * 0.14f,
                sin(time * 72f) * shakeAmount * 0.11f,
                0f
            )
        } else {
            shakeOffset = Vec3(0f, 0f, 0f)
        }
        pos = Vec3(pos.x + shakeOffset.x, pos.y + bobY + shakeOffset.y, pos.z)
    }

    fun applyLookAngles(basePos: Vec3, baseTarget: Vec3): Pair<Vec3, Vec3> {
        val dir = (baseTarget - basePos).normalized()
        val dist = (baseTarget - basePos).length().coerceAtLeast(1f)
        val yawRad = lookYaw
        val pitchRad = lookPitch
        val cy = cos(yawRad)
        val sy = sin(yawRad)
        val rx = dir.x * cy - dir.z * sy
        val rz = dir.x * sy + dir.z * cy
        val ry = (dir.y + sin(pitchRad) * 0.65f).coerceIn(-0.85f, 0.85f)
        val lookedTarget = basePos + Vec3(rx, ry, rz).normalized() * dist
        return basePos to lookedTarget
    }
}
