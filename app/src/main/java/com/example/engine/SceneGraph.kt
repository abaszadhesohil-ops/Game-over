package com.example.engine

import android.opengl.GLES30
import android.opengl.Matrix

class SceneMaterial(
    val textureKey: String = "white",
    val baseColor: FloatArray = floatArrayOf(1f, 1f, 1f),
    val emissive: FloatArray = floatArrayOf(0f, 0f, 0f),
    val alpha: Float = 1f,
    val roughness: Float = 0.65f,
    val warpAmp: Float = 0f
)

class SceneNode(val name: String = "node") {
    var posX = 0f; var posY = 0f; var posZ = 0f
    var rotX = 0f; var rotY = 0f; var rotZ = 0f
    var scaleX = 1f; var scaleY = 1f; var scaleZ = 1f
    var visible = true

    var mesh: GpuMesh? = null
    var material: SceneMaterial? = null

    val children = mutableListOf<SceneNode>()
    val localMatrix = FloatArray(16)
    val worldMatrix = FloatArray(16)

    fun setPos(x: Float, y: Float, z: Float): SceneNode {
        posX = x; posY = y; posZ = z
        return this
    }

    fun setRot(x: Float, y: Float, z: Float): SceneNode {
        rotX = x; rotY = y; rotZ = z
        return this
    }

    fun setScale(x: Float, y: Float, z: Float): SceneNode {
        scaleX = x; scaleY = y; scaleZ = z
        return this
    }

    fun setUniformScale(s: Float): SceneNode {
        scaleX = s; scaleY = s; scaleZ = s
        return this
    }

    fun addChild(child: SceneNode): SceneNode {
        children.add(child)
        return child
    }

    fun updateWorld(parentMatrix: FloatArray) {
        Matrix.setIdentityM(localMatrix, 0)
        Matrix.translateM(localMatrix, 0, posX, posY, posZ)
        if (rotY != 0f) Matrix.rotateM(localMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(localMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(localMatrix, 0, rotZ, 0f, 0f, 1f)
        if (scaleX != 1f || scaleY != 1f || scaleZ != 1f) {
            Matrix.scaleM(localMatrix, 0, scaleX, scaleY, scaleZ)
        }
        Matrix.multiplyMM(worldMatrix, 0, parentMatrix, 0, localMatrix, 0)
        for (c in children) c.updateWorld(worldMatrix)
    }

    fun drawRecursive(
        shader: ShaderProgram,
        textures: ProceduralTextures,
        vpMatrix: FloatArray,
        mvpScratch: FloatArray,
        normalMatScratch: FloatArray,
        invScratch: FloatArray,
        uMvp: Int,
        uModel: Int,
        uNormalMat: Int,
        uBaseColor: Int,
        uEmissive: Int,
        uAlpha: Int,
        uRoughness: Int,
        uWarpAmp: Int,
        uTex: Int,
        uNormalMap: Int,
        uRoughMap: Int,
        transparentPass: Boolean
    ) {
        if (!visible) return
        val m = mesh
        val mat = material
        if (m != null && mat != null) {
            val isTrans = mat.alpha < 0.99f
            if (isTrans == transparentPass) {
                Matrix.multiplyMM(mvpScratch, 0, vpMatrix, 0, worldMatrix, 0)
                GLES30.glUniformMatrix4fv(uMvp, 1, false, mvpScratch, 0)
                GLES30.glUniformMatrix4fv(uModel, 1, false, worldMatrix, 0)

                // Compute upper-left 3x3 normal matrix safely
                if (Matrix.invertM(invScratch, 0, worldMatrix, 0)) {
                    normalMatScratch[0] = invScratch[0]; normalMatScratch[1] = invScratch[4]; normalMatScratch[2] = invScratch[8]
                    normalMatScratch[3] = invScratch[1]; normalMatScratch[4] = invScratch[5]; normalMatScratch[5] = invScratch[9]
                    normalMatScratch[6] = invScratch[2]; normalMatScratch[7] = invScratch[6]; normalMatScratch[8] = invScratch[10]
                } else {
                    normalMatScratch[0] = 1f; normalMatScratch[1] = 0f; normalMatScratch[2] = 0f
                    normalMatScratch[3] = 0f; normalMatScratch[4] = 1f; normalMatScratch[5] = 0f
                    normalMatScratch[6] = 0f; normalMatScratch[7] = 0f; normalMatScratch[8] = 1f
                }
                GLES30.glUniformMatrix3fv(uNormalMat, 1, false, normalMatScratch, 0)
                GLES30.glUniform3f(uBaseColor, mat.baseColor[0], mat.baseColor[1], mat.baseColor[2])
                GLES30.glUniform3f(uEmissive, mat.emissive[0], mat.emissive[1], mat.emissive[2])
                GLES30.glUniform1f(uAlpha, mat.alpha)
                GLES30.glUniform1f(uRoughness, mat.roughness)
                GLES30.glUniform1f(uWarpAmp, mat.warpAmp)

                val pbr = textures.getPbr(mat.textureKey)
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, pbr.albedo)
                GLES30.glUniform1i(uTex, 0)

                GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, pbr.normal)
                GLES30.glUniform1i(uNormalMap, 1)

                GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, pbr.roughness)
                GLES30.glUniform1i(uRoughMap, 2)

                m.draw()
            }
        }
        for (c in children) {
            c.drawRecursive(
                shader, textures, vpMatrix, mvpScratch, normalMatScratch, invScratch,
                uMvp, uModel, uNormalMat, uBaseColor, uEmissive, uAlpha, uRoughness, uWarpAmp, uTex,
                uNormalMap, uRoughMap, transparentPass
            )
        }
    }
}

class MeshCache {
    private val cache = mutableMapOf<String, GpuMesh>()

    fun getOrCreate(key: String, factory: () -> MeshData): GpuMesh {
        return cache.getOrPut(key) { GpuMesh(factory()) }
    }

    fun releaseAll() {
        for (m in cache.values) m.release()
        cache.clear()
    }
}
