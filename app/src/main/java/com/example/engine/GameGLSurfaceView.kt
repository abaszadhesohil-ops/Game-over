package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import com.example.game.GameMode
import com.example.game.GameStateMachine

@SuppressLint("ViewConstructor")
class GameGLSurfaceView(
    context: Context,
    private val stateMachine: GameStateMachine
) : GLSurfaceView(context) {

    val renderer: GameRenderer
    private var lastX = 0f
    private var lastY = 0f

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            if (stateMachine.snapshot.value.mode == GameMode.MODEL_VIEWER) {
                renderer.camera.viewerDistance = (renderer.camera.viewerDistance / detector.scaleFactor).coerceIn(1.2f, 6.2f)
            }
            return true
        }
    })

    init {
        setEGLContextClientVersion(3)
        renderer = GameRenderer(stateMachine)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        val mode = stateMachine.snapshot.value.mode
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastX
                val dy = event.y - lastY
                lastX = event.x
                lastY = event.y
                if (mode == GameMode.MODEL_VIEWER) {
                    renderer.camera.viewerYaw -= dx * 0.45f
                    renderer.camera.viewerPitch = (renderer.camera.viewerPitch + dy * 0.35f).coerceIn(-25f, 55f)
                } else if (mode == GameMode.PLAYING) {
                    stateMachine.cameraYawLook = (stateMachine.cameraYawLook - dx * 0.0045f).coerceIn(-0.95f, 0.95f)
                    stateMachine.cameraPitchLook = (stateMachine.cameraPitchLook + dy * 0.0035f).coerceIn(-0.45f, 0.45f)
                }
            }
        }
        return true
    }

    fun releaseGpu() {
        queueEvent {
            renderer.release()
        }
    }
}
