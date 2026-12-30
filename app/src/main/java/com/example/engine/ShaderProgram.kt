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
            uniform sampler2D uNormalMap;
            uniform sampler2D uRoughMap;
            uniform float uUsePbrMaps;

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

            // Soft grounded shadow casters (counter, fridge, shelves, active monster)
            uniform vec3 uShadowPos[3];
            uniform float uShadowRadius[3];

            out vec4 fragColor;

            vec3 perturbNormal(vec3 N, vec3 p, vec2 uv) {
                vec3 mapN = texture(uNormalMap, uv).xyz * 2.0 - 1.0;
                mapN.xy *= 0.85;
                vec3 q1 = dFdx(p);
                vec3 q2 = dFdy(p);
                vec2 st1 = dFdx(uv);
                vec2 st2 = dFdy(uv);
                float det = st1.x * st2.y - st2.x * st1.y;
                if (abs(det) < 1e-6) return N;
                vec3 T = normalize(q1 * st2.y - q2 * st1.y);
                vec3 B = normalize(-q1 * st2.x + q2 * st1.x);
                return normalize(T * mapN.x + B * mapN.y + N * mapN.z);
            }

            void main() {
                vec4 texSample = texture(uTex, vUv);
                vec3 albedo = texSample.rgb * uBaseColor;
                vec3 N = normalize(vNormal);
                if (!gl_FrontFacing) N = -N;
                if (uUsePbrMaps > 0.5 && uAlpha > 0.96) {
                    N = perturbNormal(N, vWorldPos, vUv);
                }

                float roughSample = uUsePbrMaps > 0.5 ? texture(uRoughMap, vUv).r : uRoughness;
                float rough = clamp(mix(uRoughness, roughSample, uUsePbrMaps * 0.72), 0.08, 0.98);
                vec3 V = normalize(uCameraPos - vWorldPos);

                // Analytical soft contact shadows on floor and low surfaces
                float shadowFactor = 1.0;
                if (vWorldPos.y < 0.25) {
                    for (int s = 0; s < 3; s++) {
                        float d = length(vWorldPos.xz - uShadowPos[s].xz);
                        float sr = max(uShadowRadius[s], 0.15);
                        shadowFactor *= mix(0.32, 1.0, smoothstep(sr * 0.25, sr * 1.15, d));
                    }
                }

                vec3 color = albedo * uAmbient * shadowFactor + uEmissive;
                float specPower = mix(112.0, 10.0, rough);
                float specStrength = mix(0.85, 0.06, rough);

                for (int i = 0; i < 6; i++) {
                    if (i >= uLightCount) break;
                    vec3 Lvec = uLightPos[i] - vWorldPos;
                    float dist = length(Lvec);
                    vec3 L = Lvec / max(dist, 0.001);
                    float atten = 1.0 / (1.0 + (dist * dist) / max(uLightRadius[i] * uLightRadius[i], 0.05));
                    float diff = max(dot(N, L), 0.0);
                    vec3 H = normalize(L + V);
                    float spec = pow(max(dot(N, H), 0.0), specPower) * specStrength;
                    color += (albedo * diff * shadowFactor + vec3(spec)) * uLightColor[i] * atten;
                }

                // Flashlight spotlight cone from camera
                if (uFlashlightOn > 0.5) {
                    vec3 toFrag = vWorldPos - uCameraPos;
                    float dist = length(toFrag);
                    vec3 dir = toFrag / max(dist, 0.001);
                    float theta = dot(dir, normalize(uCameraDir));
                    float spot = smoothstep(0.75, 0.94, theta);
                    float atten = 1.0 / (1.0 + dist * dist * 0.12);
                    float diff = max(dot(N, -dir), 0.0);
                    color += albedo * diff * vec3(1.0, 0.94, 0.80) * spot * atten * 2.25;
                }

                // Warm-vs-cold contrast rim highlight so silhouettes separate dramatically
                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.2);
                vec3 rimCol = mix(vec3(0.18, 0.36, 0.48), vec3(0.42, 0.28, 0.14), clamp(vWorldPos.z * 0.15 + 0.5, 0.0, 1.0));
                color += fresnel * rimCol * (0.28 + 0.45 * (1.0 - rough));

                // Exponential height-aware storm fog
                float camDist = length(uCameraPos - vWorldPos);
                float fogF = 1.0 - exp(-pow(camDist * uFogDensity, 1.45));
                float lowHaze = clamp((1.0 - vWorldPos.y * 0.38) * 0.18, 0.0, 0.18);
                color = mix(color, uFogColor, clamp(fogF + lowHaze, 0.0, 0.90));

                // Subtle ACES-like filmic tone mapping for rich warm/cold bloom rolloff
                color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);

                fragColor = vec4(clamp(color, 0.0, 1.0), texSample.a * uAlpha);
            }
        """.trimIndent()
    }
}
