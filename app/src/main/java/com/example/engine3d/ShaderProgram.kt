package com.example.engine3d

import android.opengl.GLES30

class ShaderProgram {
    private var programId = 0

    var uMvpMatrix = 0
    var uModelMatrix = 0
    var uLightDir = 0
    var uCameraPos = 0
    var uSunColor = 0
    var uAmbientSky = 0
    var uAmbientGround = 0
    var uFogColor = 0
    var uFogDensity = 0
    var uColorTint = 0
    var uEmissive = 0
    var uMuzzlePos = 0
    var uMuzzleIntensity = 0
    var uShadowPass = 0

    fun compile() {
        val vertSrc = """
            #version 300 es
            precision highp float;
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec4 aColor;
            layout(location = 3) in vec2 aMaterial; // x = roughness (0..1), y = metallic (0..1)

            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;

            out vec3 vWorldPos;
            out vec3 vWorldNormal;
            out vec4 vColor;
            out vec2 vMaterial;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
                vColor = aColor;
                vMaterial = aMaterial;
                gl_Position = uMvpMatrix * vec4(aPos, 1.0);
            }
        """.trimIndent()

        val fragSrc = """
            #version 300 es
            precision highp float;

            in vec3 vWorldPos;
            in vec3 vWorldNormal;
            in vec4 vColor;
            in vec2 vMaterial;

            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientSky;
            uniform vec3 uAmbientGround;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec4 uColorTint;
            uniform float uEmissive;
            uniform vec3 uMuzzlePos;
            uniform float uMuzzleIntensity;
            uniform float uShadowPass;

            out vec4 fragColor;

            void main() {
                if (uShadowPass > 0.5) {
                    fragColor = vec4(0.02, 0.03, 0.04, 0.42);
                    return;
                }

                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L = normalize(uLightDir);
                vec3 H = normalize(L + V);

                vec3 albedo = vColor.rgb * uColorTint.rgb;
                float alpha = vColor.a * uColorTint.a;
                float roughness = clamp(vMaterial.x, 0.08, 0.98);
                float metallic = clamp(vMaterial.y, 0.0, 1.0);

                // Hemispheric ambient + subtle vertex AO approximation
                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi) * albedo;

                // Wrap diffuse for natural skin & fabric shading
                float ndotl = max(dot(N, L), 0.0);
                float wrapDiffuse = max((dot(N, L) + 0.25) / 1.25, 0.0) * 0.25 + ndotl * 0.75;
                vec3 diffuse = albedo * uSunColor * wrapDiffuse * (1.0 - metallic * 0.65);

                // Blinn-Phong PBR-approximated specular
                float shininess = mix(96.0, 6.0, roughness);
                float specPower = pow(max(dot(N, H), 0.0), shininess);
                vec3 F0 = mix(vec3(0.04), albedo, metallic);
                vec3 specular = F0 * uSunColor * specPower * mix(1.4, 0.15, roughness);

                // Fresnel rim highlight for AAA silhouette readability
                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.2);
                vec3 rim = uAmbientSky * fresnel * (0.28 + metallic * 0.35);

                // Dynamic muzzle flash point light
                vec3 toMuzzle = uMuzzlePos - vWorldPos;
                float mDist = length(toMuzzle);
                float mAtten = uMuzzleIntensity / (1.0 + 0.18 * mDist * mDist);
                float mDiff = max(dot(N, normalize(toMuzzle)), 0.0);
                vec3 muzzleLight = vec3(1.0, 0.68, 0.25) * mDiff * mAtten * albedo;

                vec3 lit = ambient + diffuse + specular + rim + muzzleLight + albedo * uEmissive;

                // Atmospheric distance fog
                float camDist = length(uCameraPos - vWorldPos);
                float fogFactor = 1.0 - exp(-camDist * uFogDensity);
                fogFactor = clamp(fogFactor, 0.0, 0.92);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);

                // Filmic tone mapping
                finalRgb = finalRgb / (finalRgb + vec3(0.85));
                finalRgb = pow(finalRgb, vec3(0.92));

                fragColor = vec4(finalRgb, alpha);
            }
        """.trimIndent()

        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc)
        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vs)
        GLES30.glAttachShader(programId, fs)
        GLES30.glLinkProgram(programId)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)

        uMvpMatrix = GLES30.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrix = GLES30.glGetUniformLocation(programId, "uModelMatrix")
        uLightDir = GLES30.glGetUniformLocation(programId, "uLightDir")
        uCameraPos = GLES30.glGetUniformLocation(programId, "uCameraPos")
        uSunColor = GLES30.glGetUniformLocation(programId, "uSunColor")
        uAmbientSky = GLES30.glGetUniformLocation(programId, "uAmbientSky")
        uAmbientGround = GLES30.glGetUniformLocation(programId, "uAmbientGround")
        uFogColor = GLES30.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uColorTint = GLES30.glGetUniformLocation(programId, "uColorTint")
        uEmissive = GLES30.glGetUniformLocation(programId, "uEmissive")
        uMuzzlePos = GLES30.glGetUniformLocation(programId, "uMuzzlePos")
        uMuzzleIntensity = GLES30.glGetUniformLocation(programId, "uMuzzleIntensity")
        uShadowPass = GLES30.glGetUniformLocation(programId, "uShadowPass")
    }

    fun use() {
        GLES30.glUseProgram(programId)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }
}
