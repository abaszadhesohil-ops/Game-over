package com.example.engine

import android.opengl.GLES30

class ShaderProgram(vertexSrc: String, fragmentSrc: String) {
    val programId: Int
    private var released = false

    init {
        val vs = compile(GLES30.GL_VERTEX_SHADER, vertexSrc)
        val fs = compile(GLES30.GL_FRAGMENT_SHADER, fragmentSrc)
        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vs)
        GLES30.glAttachShader(programId, fs)
        GLES30.glLinkProgram(programId)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
    }

    private fun compile(type: Int, src: String): Int {
        val id = GLES30.glCreateShader(type)
        GLES30.glShaderSource(id, src)
        GLES30.glCompileShader(id)
        return id
    }

    fun use() {
        if (!released) GLES30.glUseProgram(programId)
    }

    fun uniform(name: String): Int = GLES30.glGetUniformLocation(programId, name)

    fun release() {
        if (!released) {
            released = true
            GLES30.glDeleteProgram(programId)
        }
    }

    companion object {
        val MAIN_VERTEX = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aUv;

            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform mat3 uNormalMat;
            uniform float uWarpAmp;
            uniform float uTime;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec2 vUv;

            void main() {
                vec3 p = aPos;
                if (uWarpAmp > 0.001) {
                    p.x += sin(p.y * 5.0 + uTime * 3.2) * uWarpAmp;
                    p.z += cos(p.y * 4.2 + uTime * 2.7) * uWarpAmp * 0.6;
                }
                vec4 wp = uModel * vec4(p, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(uNormalMat * aNormal);
                vUv = aUv;
                gl_Position = uMVP * vec4(p, 1.0);
            }
        """.trimIndent()

        val MAIN_FRAGMENT = """#version 300 es
            precision highp float;

            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec2 vUv;

            uniform sampler2D uTex;
            uniform vec3 uBaseColor;
            uniform vec3 uEmissive;
            uniform float uAlpha;
            uniform float uRoughness;
            uniform vec3 uCameraPos;
            uniform vec3 uCameraDir;
            uniform float uFlashlightOn;
            uniform vec3 uAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;

            uniform int uLightCount;
            uniform vec3 uLightPos[6];
            uniform vec3 uLightColor[6];
            uniform float uLightRadius[6];

            out vec4 fragColor;

            void main() {
                vec4 texSample = texture(uTex, vUv);
                vec3 albedo = texSample.rgb * uBaseColor;
                vec3 N = normalize(vNormal);
                if (!gl_FrontFacing) N = -N;
                vec3 V = normalize(uCameraPos - vWorldPos);

                vec3 color = albedo * uAmbient + uEmissive;
                float specPower = mix(84.0, 12.0, clamp(uRoughness, 0.0, 1.0));
                float specStrength = mix(0.65, 0.08, clamp(uRoughness, 0.0, 1.0));

                for (int i = 0; i < 6; i++) {
                    if (i >= uLightCount) break;
                    vec3 Lvec = uLightPos[i] - vWorldPos;
                    float dist = length(Lvec);
                    vec3 L = Lvec / max(dist, 0.001);
                    float atten = 1.0 / (1.0 + (dist * dist) / max(uLightRadius[i] * uLightRadius[i], 0.05));
                    float diff = max(dot(N, L), 0.0);
                    vec3 H = normalize(L + V);
                    float spec = pow(max(dot(N, H), 0.0), specPower) * specStrength;
                    color += (albedo * diff + vec3(spec)) * uLightColor[i] * atten;
                }

                // Flashlight spotlight cone from camera
                if (uFlashlightOn > 0.5) {
                    vec3 toFrag = vWorldPos - uCameraPos;
                    float dist = length(toFrag);
                    vec3 dir = toFrag / max(dist, 0.001);
                    float theta = dot(dir, normalize(uCameraDir));
                    float spot = smoothstep(0.76, 0.94, theta);
                    float atten = 1.0 / (1.0 + dist * dist * 0.14);
                    float diff = max(dot(N, -dir), 0.0);
                    color += albedo * diff * vec3(1.0, 0.95, 0.84) * spot * atten * 2.1;
                }

                // Subtle rim light so horror silhouettes stay legible in darkness
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                color += rim * vec3(0.08, 0.14, 0.19) * albedo;

                // Exponential storm fog
                float camDist = length(uCameraPos - vWorldPos);
                float fogF = 1.0 - exp(-pow(camDist * uFogDensity, 1.5));
                color = mix(color, uFogColor, clamp(fogF, 0.0, 0.92));

                fragColor = vec4(color, texSample.a * uAlpha);
            }
        """.trimIndent()
    }
}
