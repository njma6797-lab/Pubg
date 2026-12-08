package com.example.engine3d

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.model.AnimState
import com.example.model.CharacterAppearance
import com.example.model.CharacterPalettes
import com.example.model.Gender
import com.example.model.WeaponSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Holds compiled GPU meshes for a customized 3D human character,
 * keeping each body segment and clothing/gear item cleanly separated
 * so clothing & armor swap without distorting anatomy.
 */
class HumanoidMeshSet(val appearance: CharacterAppearance) {
    val pelvis: GpuMesh
    val torso: GpuMesh
    val neck: GpuMesh
    val headWithFace: GpuMesh
    val eyelids: GpuMesh
    val mouthTalk: GpuMesh
    val hair: GpuMesh?
    val beard: GpuMesh?
    val upperArmL: GpuMesh
    val upperArmR: GpuMesh
    val forearmL: GpuMesh
    val forearmR: GpuMesh
    val thighL: GpuMesh
    val thighR: GpuMesh
    val shinL: GpuMesh
    val shinR: GpuMesh
    val bootL: GpuMesh
    val bootR: GpuMesh
    val vestMesh: GpuMesh?
    val jacketMesh: GpuMesh?
    val helmetMesh: GpuMesh?
    val maskMesh: GpuMesh?
    val glassesMesh: GpuMesh?
    val backpackMesh: GpuMesh?

    init {
        val skin = CharacterPalettes.skinTones[appearance.skinToneIndex.coerceIn(0, CharacterPalettes.skinTones.lastIndex)]
        val hairCol = CharacterPalettes.hairColors[appearance.hairColorIndex.coerceIn(0, CharacterPalettes.hairColors.lastIndex)]
        val shirtCol = CharacterPalettes.clothColors[appearance.shirtColorIndex.coerceIn(0, CharacterPalettes.clothColors.lastIndex)]
        val jacketCol = CharacterPalettes.clothColors[appearance.jacketColorIndex.coerceIn(0, CharacterPalettes.clothColors.lastIndex)]
        val pantsCol = CharacterPalettes.clothColors[appearance.pantsColorIndex.coerceIn(0, CharacterPalettes.clothColors.lastIndex)]
        val gloveCol = if (appearance.glovesEnabled) 0xFF1F242D.toInt() else skin
        val bootCol = if (appearance.bootsStyle == 0) 0xFF1B1E23.toInt() else 0xFF4B3B2A.toInt()
        val isFemale = appearance.gender == Gender.FEMALE

        val shoulderW = if (isFemale) 0.145f else 0.175f
        val chestW = if (isFemale) 0.155f else 0.182f
        val waistW = if (isFemale) 0.115f else 0.138f
        val hipW = if (isFemale) 0.160f else 0.150f

        // 1. Pelvis / Combat Pants Hip
        pelvis = MeshBuilder().apply {
            addLoftedLimb(
                listOf(
                    floatArrayOf(-0.08f, hipW * 0.92f, 0.105f, 0f),
                    floatArrayOf(0.0f, hipW, 0.115f, 0f),
                    floatArrayOf(0.08f, waistW * 1.04f, 0.098f, 0f),
                ),
                pantsCol, sectors = 16, roughness = 0.78f,
            )
            // Tactical belt + buckle
            addLoftedLimb(
                listOf(
                    floatArrayOf(0.055f, waistW * 1.08f, 0.104f, 0f),
                    floatArrayOf(0.095f, waistW * 1.08f, 0.104f, 0f),
                ),
                0xFF181B20.toInt(), sectors = 16, roughness = 0.5f, metallic = 0.25f,
            )
            addBox(0f, 0.075f, 0.106f, 0.055f, 0.036f, 0.018f, 0xFFD4A037.toInt(), roughness = 0.25f, metallic = 0.85f)
        }.build()

        // 2. Sculpted Anatomical Torso + Shirt
        torso = MeshBuilder().apply {
            addLoftedLimb(
                listOf(
                    floatArrayOf(0.0f, waistW, 0.092f, 0f),
                    floatArrayOf(0.14f, waistW * 1.08f, 0.105f, 0f),
                    floatArrayOf(0.28f, chestW, 0.125f, 0.008f),
                    floatArrayOf(0.39f, shoulderW * 1.06f, 0.108f, 0f),
                    floatArrayOf(0.44f, 0.085f, 0.078f, 0f),
                ),
                shirtCol, sectors = 18, roughness = 0.76f,
            )
            // Collar trim
            addLoftedLimb(
                listOf(
                    floatArrayOf(0.42f, 0.068f, 0.068f, 0f),
                    floatArrayOf(0.455f, 0.058f, 0.058f, 0f),
                ),
                MeshBuilder.shadeColor(shirtCol, 0.72f), sectors = 14, roughness = 0.7f,
            )
        }.build()

        // 3. Neck
        neck = MeshBuilder().apply {
            addLoftedLimb(
                listOf(
                    floatArrayOf(0.0f, 0.056f, 0.056f, 0f),
                    floatArrayOf(0.09f, 0.048f, 0.050f, 0.005f),
                ),
                skin, sectors = 14, roughness = 0.52f,
            )
        }.build()

        // 4. Detailed Human Head & Sculpted Facial Features
        val headWidth = if (isFemale) 0.088f else 0.094f
        val jawScale = when (appearance.facePreset % 4) {
            1 -> 1.05f
            2 -> 0.94f
            3 -> 1.02f
            else -> 1.0f
        }
        headWithFace = MeshBuilder().apply {
            // Cranium
            addEllipsoid(0f, 0.115f, 0f, headWidth, 0.115f, 0.104f, skin, rings = 14, sectors = 18, roughness = 0.50f)
            // Sculpted jaw & chin
            addEllipsoid(0f, 0.052f, 0.018f, headWidth * 0.78f * jawScale, 0.062f, 0.082f, skin, rings = 10, sectors = 14, roughness = 0.50f)
            // Ears (Left & Right)
            addEllipsoid(-headWidth * 0.98f, 0.102f, -0.005f, 0.014f, 0.028f, 0.016f, MeshBuilder.shadeColor(skin, 0.92f), rings = 6, sectors = 8, roughness = 0.52f)
            addEllipsoid(headWidth * 0.98f, 0.102f, -0.005f, 0.014f, 0.028f, 0.016f, MeshBuilder.shadeColor(skin, 0.92f), rings = 6, sectors = 8, roughness = 0.52f)
            // Nose bridge & tip
            addEllipsoid(0f, 0.104f, 0.098f, 0.013f, 0.024f, 0.019f, MeshBuilder.shadeColor(skin, 0.95f), rings = 8, sectors = 10, roughness = 0.48f)
            addEllipsoid(0f, 0.088f, 0.107f, 0.016f, 0.012f, 0.014f, MeshBuilder.shadeColor(skin, 0.94f), rings = 6, sectors = 8, roughness = 0.48f)
            // Eye sockets (subtle shading)
            val eyeY = 0.122f
            val eyeX = 0.034f
            val eyeZ = 0.086f
            // Sclera (white of eye)
            addEllipsoid(-eyeX, eyeY, eyeZ, 0.015f, 0.010f, 0.010f, 0xFFF8FAFC.toInt(), rings = 6, sectors = 10, roughness = 0.15f)
            addEllipsoid(eyeX, eyeY, eyeZ, 0.015f, 0.010f, 0.010f, 0xFFF8FAFC.toInt(), rings = 6, sectors = 10, roughness = 0.15f)
            // Iris + Pupil
            val irisCol = when (appearance.facePreset % 4) {
                1 -> 0xFF1E3A5F.toInt()
                2 -> 0xFF2D5A3C.toInt()
                else -> 0xFF2B1B12.toInt()
            }
            addEllipsoid(-eyeX, eyeY, eyeZ + 0.007f, 0.0075f, 0.0075f, 0.005f, irisCol, rings = 6, sectors = 8, roughness = 0.12f)
            addEllipsoid(eyeX, eyeY, eyeZ + 0.007f, 0.0075f, 0.0075f, 0.005f, irisCol, rings = 6, sectors = 8, roughness = 0.12f)
            addEllipsoid(-eyeX, eyeY, eyeZ + 0.0105f, 0.0038f, 0.0038f, 0.003f, 0xFF0A0A0D.toInt(), rings = 4, sectors = 6, roughness = 0.1f)
            addEllipsoid(eyeX, eyeY, eyeZ + 0.0105f, 0.0038f, 0.0038f, 0.003f, 0xFF0A0A0D.toInt(), rings = 4, sectors = 6, roughness = 0.1f)
            // Eyebrows
            addBox(-eyeX, eyeY + 0.017f, eyeZ + 0.004f, 0.032f, 0.007f, 0.010f, hairCol, roughness = 0.85f)
            addBox(eyeX, eyeY + 0.017f, eyeZ + 0.004f, 0.032f, 0.007f, 0.010f, hairCol, roughness = 0.85f)
            // Upper lip
            val lipCol = MeshBuilder.shadeColor(skin, 0.78f)
            addEllipsoid(0f, 0.064f, 0.096f, 0.022f, 0.006f, 0.010f, lipCol, rings = 5, sectors = 8, roughness = 0.42f)
        }.build()

        // Eyelids (animated blink)
        eyelids = MeshBuilder().apply {
            addBox(-0.034f, 0.122f, 0.094f, 0.031f, 0.018f, 0.012f, MeshBuilder.shadeColor(skin, 0.90f), roughness = 0.52f)
            addBox(0.034f, 0.122f, 0.094f, 0.031f, 0.018f, 0.012f, MeshBuilder.shadeColor(skin, 0.90f), roughness = 0.52f)
        }.build()

        // Lower lip / Jaw talk motion
        mouthTalk = MeshBuilder().apply {
            addEllipsoid(0f, 0.055f, 0.095f, 0.019f, 0.0055f, 0.009f, MeshBuilder.shadeColor(skin, 0.74f), rings = 5, sectors = 8, roughness = 0.42f)
        }.build()

        // 5. Hairstyles (5 distinct sculpted styles)
        hair = if (appearance.hairStyle > 0) {
            MeshBuilder().apply {
                when (appearance.hairStyle % 5) {
                    1 -> { // Tactical Fade
                        addEllipsoid(0f, 0.165f, -0.010f, headWidth * 1.04f, 0.072f, 0.106f, hairCol, rings = 10, sectors = 14, roughness = 0.85f)
                        addBox(0f, 0.215f, 0.025f, headWidth * 1.15f, 0.032f, 0.10f, hairCol, roughness = 0.85f)
                    }
                    2 -> { // Buzz Cut
                        addEllipsoid(0f, 0.155f, -0.008f, headWidth * 1.02f, 0.068f, 0.104f, hairCol, rings = 8, sectors = 12, roughness = 0.90f)
                    }
                    3 -> { // Long / Ponytail
                        addEllipsoid(0f, 0.158f, -0.012f, headWidth * 1.07f, 0.078f, 0.110f, hairCol, rings = 10, sectors = 14, roughness = 0.80f)
                        addEllipsoid(0f, 0.095f, -0.118f, 0.034f, 0.085f, 0.036f, hairCol, rings = 8, sectors = 10, roughness = 0.80f)
                    }
                    4 -> { // Mohawk Crest
                        addEllipsoid(0f, 0.158f, -0.008f, headWidth * 0.98f, 0.062f, 0.100f, MeshBuilder.shadeColor(hairCol, 0.7f), rings = 8, sectors = 12, roughness = 0.88f)
                        addBox(0f, 0.225f, 0.005f, 0.034f, 0.055f, 0.17f, hairCol, roughness = 0.82f)
                    }
                }
            }.build()
        } else null

        // 6. Optional Beard & Mustache
        beard = if (appearance.beardStyle > 0 || appearance.mustacheEnabled) {
            MeshBuilder().apply {
                if (appearance.mustacheEnabled) {
                    addBox(-0.015f, 0.072f, 0.096f, 0.026f, 0.009f, 0.014f, hairCol, roughness = 0.88f)
                    addBox(0.015f, 0.072f, 0.096f, 0.026f, 0.009f, 0.014f, hairCol, roughness = 0.88f)
                }
                when (appearance.beardStyle % 4) {
                    1 -> { // Short stubble / tactical beard
                        addEllipsoid(0f, 0.044f, 0.026f, headWidth * 0.80f, 0.048f, 0.076f, hairCol, rings = 8, sectors = 12, roughness = 0.90f)
                    }
                    2 -> { // Full operator beard
                        addEllipsoid(0f, 0.032f, 0.032f, headWidth * 0.83f, 0.066f, 0.080f, hairCol, rings = 8, sectors = 12, roughness = 0.90f)
                    }
                    3 -> { // Goatee
                        addEllipsoid(0f, 0.038f, 0.078f, 0.028f, 0.032f, 0.022f, hairCol, rings = 6, sectors = 10, roughness = 0.90f)
                    }
                }
            }.build()
        } else null

        // 7. Arms (Upper Arm, Forearm + Sculpted Hand & Fingers)
        val sleeveCol = if (appearance.jacketStyle > 0) jacketCol else if (appearance.shirtStyle == 1) shirtCol else skin
        val armThickness = if (isFemale) 0.84f else 1.0f
        upperArmL = buildUpperArm(sleeveCol, armThickness)
        upperArmR = buildUpperArm(sleeveCol, armThickness)
        forearmL = buildForearmAndHand(skin, gloveCol, armThickness, isLeft = true)
        forearmR = buildForearmAndHand(skin, gloveCol, armThickness, isLeft = false)

        // 8. Legs (Thigh, Shin, Combat Boot)
        val legScale = if (isFemale) 0.92f else 1.0f
        thighL = buildThigh(pantsCol, legScale)
        thighR = buildThigh(pantsCol, legScale)
        shinL = buildShin(pantsCol, legScale)
        shinR = buildShin(pantsCol, legScale)
        bootL = buildBoot(bootCol)
        bootR = buildBoot(bootCol)

        // 9. Swappable Independent 3D Clothing & Tactical Gear
        jacketMesh = if (appearance.jacketStyle > 0) {
            MeshBuilder().apply {
                addLoftedLimb(
                    listOf(
                        floatArrayOf(0.02f, waistW * 1.12f, 0.108f, 0f),
                        floatArrayOf(0.20f, chestW * 0.98f, 0.125f, 0.006f),
                        floatArrayOf(0.36f, shoulderW * 1.14f, 0.120f, 0f),
                        floatArrayOf(0.41f, 0.105f, 0.095f, 0f),
                    ),
                    jacketCol, sectors = 18, roughness = 0.72f,
                )
                // Jacket collar + zipper line
                addBox(0f, 0.22f, 0.118f, 0.018f, 0.34f, 0.016f, 0xFF111827.toInt(), roughness = 0.35f, metallic = 0.6f)
                // Shoulder tactical patches
                addBox(-shoulderW * 1.02f, 0.33f, 0f, 0.024f, 0.065f, 0.068f, 0xFFD4A037.toInt(), roughness = 0.4f, metallic = 0.3f)
                addBox(shoulderW * 1.02f, 0.33f, 0f, 0.024f, 0.065f, 0.068f, 0xFFD4A037.toInt(), roughness = 0.4f, metallic = 0.3f)
            }.build()
        } else null

        vestMesh = if (appearance.vestLevel > 0) {
            val vestCol = when (appearance.vestLevel) {
                1 -> 0xFF475569.toInt()
                2 -> 0xFF2D3A2E.toInt()
                else -> 0xFF181C24.toInt()
            }
            val accent = if (appearance.vestLevel >= 3) 0xFFF5B82E.toInt() else 0xFF334155.toInt()
            MeshBuilder().apply {
                // Front & Back Kevlar Plates
                addBox(0f, 0.25f, 0.132f, chestW * 1.48f, 0.24f, 0.042f, vestCol, roughness = 0.55f, metallic = 0.18f)
                addBox(0f, 0.25f, -0.124f, chestW * 1.44f, 0.25f, 0.040f, vestCol, roughness = 0.55f, metallic = 0.18f)
                // Shoulder straps
                addBox(-0.10f, 0.38f, 0f, 0.055f, 0.04f, 0.24f, vestCol, roughness = 0.6f)
                addBox(0.10f, 0.38f, 0f, 0.055f, 0.04f, 0.24f, vestCol, roughness = 0.6f)
                // Ammo pouches on chest
                for (px in listOf(-0.075f, 0f, 0.075f)) {
                    addBox(px, 0.17f, 0.158f, 0.052f, 0.085f, 0.028f, accent, roughness = 0.65f)
                }
            }.build()
        } else null

        helmetMesh = if (appearance.helmetLevel > 0) {
            val helmCol = when (appearance.helmetLevel) {
                1 -> 0xFF3E4C3A.toInt()
                2 -> 0xFF2A313B.toInt()
                else -> 0xFF11151C.toInt()
            }
            MeshBuilder().apply {
                addEllipsoid(0f, 0.165f, -0.008f, headWidth * 1.24f, 0.095f, 0.128f, helmCol, rings = 12, sectors = 16, roughness = 0.38f, metallic = 0.45f, bottomFlatRatio = 0.45f)
                // Side rails
                addBox(-headWidth * 1.18f, 0.15f, 0.01f, 0.018f, 0.032f, 0.095f, 0xFF475569.toInt(), roughness = 0.35f, metallic = 0.7f)
                addBox(headWidth * 1.18f, 0.15f, 0.01f, 0.018f, 0.032f, 0.095f, 0xFF475569.toInt(), roughness = 0.35f, metallic = 0.7f)
                if (appearance.helmetLevel >= 3) {
                    // Spetsnaz Lv3 armored visor shield + NVG mount
                    addBox(0f, 0.12f, 0.118f, headWidth * 1.9f, 0.065f, 0.022f, 0xFF1F2937.toInt(), roughness = 0.28f, metallic = 0.85f)
                    addBox(0f, 0.13f, 0.130f, headWidth * 1.2f, 0.024f, 0.010f, 0xFF38BDF8.toInt(), roughness = 0.10f, metallic = 0.9f)
                }
            }.build()
        } else null

        maskMesh = if (appearance.maskStyle > 0) {
            val maskCol = when (appearance.maskStyle % 4) {
                1 -> 0xFF181B22.toInt()
                2 -> 0xFF7F1D1D.toInt()
                else -> 0xFF3F4E3A.toInt()
            }
            MeshBuilder().apply {
                addEllipsoid(0f, 0.065f, 0.030f, headWidth * 0.92f, 0.048f, 0.088f, maskCol, rings = 8, sectors = 12, roughness = 0.80f)
                // Respirator vent
                addBox(0f, 0.056f, 0.112f, 0.044f, 0.026f, 0.016f, 0xFF0F172A.toInt(), roughness = 0.4f, metallic = 0.6f)
            }.build()
        } else null

        glassesMesh = if (appearance.glassesStyle > 0) {
            val lensCol = when (appearance.glassesStyle % 4) {
                1 -> 0xFF0F172A.toInt() // Dark tactical shades
                2 -> 0xFFF5B82E.toInt() // Amber ballistic goggles
                else -> 0xFF38BDF8.toInt() // Cyan AR visor
            }
            MeshBuilder().apply {
                addBox(-0.036f, 0.123f, 0.102f, 0.040f, 0.022f, 0.010f, lensCol, roughness = 0.12f, metallic = 0.9f)
                addBox(0.036f, 0.123f, 0.102f, 0.040f, 0.022f, 0.010f, lensCol, roughness = 0.12f, metallic = 0.9f)
                addBox(0f, 0.125f, 0.102f, 0.034f, 0.008f, 0.008f, 0xFF1E293B.toInt(), roughness = 0.3f, metallic = 0.8f)
            }.build()
        } else null

        backpackMesh = if (appearance.backpackLevel > 0) {
            val packCol = when (appearance.backpackLevel) {
                1 -> 0xFF5C4D3C.toInt()
                2 -> 0xFF2F3E2E.toInt()
                else -> 0xFF161B22.toInt()
            }
            val sizeMul = 0.78f + appearance.backpackLevel * 0.16f
            MeshBuilder().apply {
                addBox(0f, 0.24f, -0.195f, 0.24f * sizeMul, 0.32f * sizeMul, 0.12f * sizeMul, packCol, roughness = 0.78f)
                addBox(0f, 0.16f, -0.255f * sizeMul, 0.18f * sizeMul, 0.13f * sizeMul, 0.05f, MeshBuilder.shadeColor(packCol, 0.82f), roughness = 0.75f)
                // Gold bedroll/strap trim on Lv3
                if (appearance.backpackLevel >= 3) {
                    addBox(0f, 0.40f, -0.195f, 0.26f, 0.055f, 0.075f, 0xFFD4A037.toInt(), roughness = 0.45f, metallic = 0.35f)
                }
            }.build()
        } else null
    }

    private fun buildUpperArm(color: Int, scale: Float): GpuMesh = MeshBuilder().apply {
        // Shoulder deltoid cap + tapered bicep/tricep down to elbow (0 to -0.27)
        addEllipsoid(0f, -0.01f, 0f, 0.052f * scale, 0.054f * scale, 0.052f * scale, color, rings = 8, sectors = 12, roughness = 0.70f)
        addLoftedLimb(
            listOf(
                floatArrayOf(-0.27f, 0.038f * scale, 0.038f * scale, 0f),
                floatArrayOf(-0.14f, 0.047f * scale, 0.048f * scale, 0f),
                floatArrayOf(0.0f, 0.050f * scale, 0.050f * scale, 0f),
            ),
            color, sectors = 12, roughness = 0.68f,
        )
    }.build()

    private fun buildForearmAndHand(skinCol: Int, gloveCol: Int, scale: Float, isLeft: Boolean): GpuMesh = MeshBuilder().apply {
        addLoftedLimb(
            listOf(
                floatArrayOf(-0.24f, 0.028f * scale, 0.026f * scale, 0f),
                floatArrayOf(-0.11f, 0.037f * scale, 0.036f * scale, 0f),
                floatArrayOf(0.0f, 0.038f * scale, 0.038f * scale, 0f),
            ),
            skinCol, sectors = 12, roughness = 0.54f,
        )
        // Tactical watch on left wrist
        if (isLeft) {
            addBox(0f, -0.22f, 0f, 0.064f, 0.025f, 0.064f, 0xFF0F172A.toInt(), roughness = 0.3f, metallic = 0.7f)
        }
        // Palm & Sculpted Fingers (grip-ready)
        addBox(0f, -0.275f, 0.006f, 0.046f, 0.062f, 0.028f, gloveCol, roughness = 0.65f)
        val thumbSide = if (isLeft) 0.026f else -0.026f
        addBox(thumbSide, -0.270f, 0.024f, 0.016f, 0.034f, 0.016f, gloveCol, roughness = 0.65f)
        for (f in -1..1) {
            addBox(f * 0.013f, -0.318f, 0.010f, 0.011f, 0.034f, 0.014f, gloveCol, roughness = 0.65f)
        }
    }.build()

    private fun buildThigh(pantsCol: Int, scale: Float): GpuMesh = MeshBuilder().apply {
        addLoftedLimb(
            listOf(
                floatArrayOf(-0.41f, 0.056f * scale, 0.056f * scale, 0f),
                floatArrayOf(-0.20f, 0.072f * scale, 0.076f * scale, 0f),
                floatArrayOf(0.0f, 0.080f * scale, 0.082f * scale, 0f),
            ),
            pantsCol, sectors = 14, roughness = 0.78f,
        )
        // Tactical thigh holster/pouch
        addBox(0.068f * scale, -0.19f, 0.01f, 0.028f, 0.11f, 0.075f, 0xFF1F242D.toInt(), roughness = 0.6f)
    }.build()

    private fun buildShin(pantsCol: Int, scale: Float): GpuMesh = MeshBuilder().apply {
        addLoftedLimb(
            listOf(
                floatArrayOf(-0.39f, 0.040f * scale, 0.042f * scale, 0f),
                floatArrayOf(-0.18f, 0.054f * scale, 0.056f * scale, -0.005f),
                floatArrayOf(0.0f, 0.055f * scale, 0.055f * scale, 0f),
            ),
            pantsCol, sectors = 12, roughness = 0.78f,
        )
        // Knee pad
        addBox(0f, -0.02f, 0.054f * scale, 0.076f, 0.082f, 0.026f, 0xFF181C24.toInt(), roughness = 0.48f, metallic = 0.25f)
    }.build()

    private fun buildBoot(bootCol: Int): GpuMesh = MeshBuilder().apply {
        addBox(0f, -0.025f, 0.042f, 0.082f, 0.075f, 0.195f, bootCol, roughness = 0.55f)
        // Reinforced boot sole
        addBox(0f, -0.068f, 0.044f, 0.088f, 0.022f, 0.206f, 0xFF0A0D12.toInt(), roughness = 0.85f)
    }.build()

    fun dispose() {
        listOfNotNull(
            pelvis, torso, neck, headWithFace, eyelids, mouthTalk, hair, beard,
            upperArmL, upperArmR, forearmL, forearmR, thighL, thighR, shinL, shinR, bootL, bootR,
            vestMesh, jacketMesh, helmetMesh, maskMesh, glassesMesh, backpackMesh,
        ).forEach { it.dispose() }
    }
}

/**
 * Smoothly blended 22-DOF skeletal pose for realistic locomotion, combat, vehicles, and emotes.
 */
data class HumanoidPose(
    var pelvisY: Float = 0.90f,
    var pelvisPitch: Float = 0f,
    var torsoPitch: Float = 0f,
    var torsoYaw: Float = 0f,
    var headPitch: Float = 0f,
    var headYaw: Float = 0f,
    var armLPitch: Float = 15f,
    var armLRoll: Float = 12f,
    var forearmLPitch: Float = -35f,
    var armRPitch: Float = 22f,
    var armRRoll: Float = -12f,
    var forearmRPitch: Float = -45f,
    var thighLPitch: Float = 0f,
    var shinLPitch: Float = 0f,
    var thighRPitch: Float = 0f,
    var shinRPitch: Float = 0f,
    var bodyRoll: Float = 0f,
    var blinkScale: Float = 0f,
    var talkOffset: Float = 0f,
)

class AnimationController {
    private val current = HumanoidPose()
    private val target = HumanoidPose()
    private var stridePhase = 0f
    private var blinkTimer = 2.4f
    private var talkPhase = 0f

    fun update(
        dt: Float,
        animState: AnimState,
        aimPitchDeg: Float,
        isSpeaking: Boolean,
        stanceVariant: Int = 0,
        victoryVariant: Int = 0,
    ): HumanoidPose {
        stridePhase += dt * when (animState) {
            AnimState.WALK -> 7.2f
            AnimState.RUN -> 10.8f
            AnimState.SPRINT -> 14.5f
            AnimState.SWIM -> 6.5f
            AnimState.CLIMB -> 7.5f
            else -> 2.1f
        }
        blinkTimer -= dt
        val blink = if (blinkTimer <= 0f) {
            if (blinkTimer < -0.14f) blinkTimer = 2.8f + (stridePhase % 1.5f)
            1f
        } else 0f

        if (isSpeaking) talkPhase += dt * 16f else talkPhase = 0f
        val talk = if (isSpeaking) (sin(talkPhase) * 0.5f + 0.5f) * 0.008f else 0f

        computeTargetPose(animState, aimPitchDeg, stridePhase, stanceVariant, victoryVariant, target)

        val blend = (dt * 12f).coerceIn(0.05f, 1f)
        current.pelvisY = GlMath.lerp(current.pelvisY, target.pelvisY, blend)
        current.pelvisPitch = GlMath.lerp(current.pelvisPitch, target.pelvisPitch, blend)
        current.torsoPitch = GlMath.lerp(current.torsoPitch, target.torsoPitch, blend)
        current.torsoYaw = GlMath.lerp(current.torsoYaw, target.torsoYaw, blend)
        current.headPitch = GlMath.lerp(current.headPitch, target.headPitch, blend)
        current.headYaw = GlMath.lerp(current.headYaw, target.headYaw, blend)
        current.armLPitch = GlMath.lerp(current.armLPitch, target.armLPitch, blend)
        current.armLRoll = GlMath.lerp(current.armLRoll, target.armLRoll, blend)
        current.forearmLPitch = GlMath.lerp(current.forearmLPitch, target.forearmLPitch, blend)
        current.armRPitch = GlMath.lerp(current.armRPitch, target.armRPitch, blend)
        current.armRRoll = GlMath.lerp(current.armRRoll, target.armRRoll, blend)
        current.forearmRPitch = GlMath.lerp(current.forearmRPitch, target.forearmRPitch, blend)
        current.thighLPitch = GlMath.lerp(current.thighLPitch, target.thighLPitch, blend)
        current.shinLPitch = GlMath.lerp(current.shinLPitch, target.shinLPitch, blend)
        current.thighRPitch = GlMath.lerp(current.thighRPitch, target.thighRPitch, blend)
        current.shinRPitch = GlMath.lerp(current.shinRPitch, target.shinRPitch, blend)
        current.bodyRoll = GlMath.lerp(current.bodyRoll, target.bodyRoll, blend)
        current.blinkScale = blink
        current.talkOffset = talk
        return current
    }

    private fun computeTargetPose(
        state: AnimState,
        aimPitch: Float,
        phase: Float,
        stanceVariant: Int,
        victoryVariant: Int,
        out: HumanoidPose,
    ) {
        val breathe = sin(phase) * 1.4f
        val s = sin(phase)
        val c = cos(phase)
        out.pelvisY = 0.90f
        out.pelvisPitch = 0f
        out.torsoPitch = breathe * 0.4f
        out.torsoYaw = 0f
        out.headPitch = aimPitch * 0.45f
        out.headYaw = 0f
        out.bodyRoll = 0f

        when (state) {
            AnimState.IDLE -> {
                when (stanceVariant % 3) {
                    1 -> { // Ready combat stance
                        out.torsoYaw = -12f
                        out.armRPitch = -42f; out.forearmRPitch = -65f; out.armRRoll = -8f
                        out.armLPitch = -48f; out.forearmLPitch = -58f; out.armLRoll = 16f
                        out.thighLPitch = -8f; out.thighRPitch = 10f
                    }
                    2 -> { // Relaxed commander stance
                        out.armRPitch = -18f; out.forearmRPitch = -35f; out.armRRoll = -14f
                        out.armLPitch = 10f; out.forearmLPitch = -18f; out.armLRoll = 14f
                        out.thighLPitch = 0f; out.thighRPitch = 0f
                    }
                    else -> { // Tactical rifle hold
                        out.armRPitch = -32f; out.forearmRPitch = -52f; out.armRRoll = -10f
                        out.armLPitch = -36f; out.forearmLPitch = -48f; out.armLRoll = 18f
                        out.thighLPitch = -3f; out.thighRPitch = 3f
                    }
                }
                out.shinLPitch = 4f; out.shinRPitch = 4f
            }
            AnimState.WALK, AnimState.RUN, AnimState.SPRINT -> {
                val amp = when (state) {
                    AnimState.WALK -> 26f
                    AnimState.RUN -> 44f
                    else -> 58f
                }
                val forwardLean = when (state) {
                    AnimState.WALK -> 4f
                    AnimState.RUN -> 12f
                    else -> 20f
                }
                out.pelvisY = 0.89f + abs(c) * 0.035f
                out.torsoPitch = forwardLean + breathe
                out.torsoYaw = s * 6f
                out.thighLPitch = s * amp
                out.thighRPitch = -s * amp
                out.shinLPitch = if (s > 0) 8f else -s * 48f
                out.shinRPitch = if (s < 0) 8f else s * 48f
                if (state == AnimState.SPRINT) {
                    out.armLPitch = -s * 42f - 10f; out.forearmLPitch = -75f
                    out.armRPitch = s * 42f - 10f; out.forearmRPitch = -75f
                } else {
                    out.armRPitch = -38f + s * 6f; out.forearmRPitch = -58f
                    out.armLPitch = -42f - s * 6f; out.forearmLPitch = -52f
                }
                out.armLRoll = 14f; out.armRRoll = -10f
            }
            AnimState.JUMP -> {
                out.pelvisY = 0.94f
                out.torsoPitch = 8f
                out.thighLPitch = -38f; out.shinLPitch = 58f
                out.thighRPitch = -16f; out.shinRPitch = 34f
                out.armLPitch = -55f; out.forearmLPitch = -45f
                out.armRPitch = -45f; out.forearmRPitch = -55f
                out.armLRoll = 22f; out.armRRoll = -22f
            }
            AnimState.CROUCH -> {
                out.pelvisY = 0.56f
                out.torsoPitch = 18f
                out.thighLPitch = -62f; out.shinLPitch = 95f
                out.thighRPitch = -42f; out.shinRPitch = 78f
                out.armRPitch = -58f; out.forearmRPitch = -55f; out.armRRoll = -10f
                out.armLPitch = -64f; out.forearmLPitch = -50f; out.armLRoll = 18f
            }
            AnimState.PRONE -> {
                out.pelvisY = 0.22f
                out.pelvisPitch = 82f
                out.torsoPitch = 6f
                out.headPitch = -68f + aimPitch * 0.35f
                out.thighLPitch = 4f; out.shinLPitch = 6f
                out.thighRPitch = -4f; out.shinRPitch = 6f
                out.armRPitch = -75f; out.forearmRPitch = -60f; out.armRRoll = -14f
                out.armLPitch = -75f; out.forearmLPitch = -60f; out.armLRoll = 14f
            }
            AnimState.AIM, AnimState.SHOOT -> {
                val recoil = if (state == AnimState.SHOOT) -11f + sin(phase * 4f) * 5f else 0f
                out.torsoYaw = -10f
                out.torsoPitch = aimPitch * 0.25f
                out.armRPitch = -86f + aimPitch * 0.7f + recoil
                out.forearmRPitch = -32f
                out.armRRoll = -6f
                out.armLPitch = -78f + aimPitch * 0.7f + recoil
                out.forearmLPitch = -44f
                out.armLRoll = 22f
                out.thighLPitch = -6f; out.shinLPitch = 8f
                out.thighRPitch = 8f; out.shinRPitch = 6f
            }
            AnimState.RELOAD -> {
                out.torsoPitch = 10f
                out.headPitch = 18f
                out.armRPitch = -52f; out.forearmRPitch = -72f; out.armRRoll = -8f
                out.armLPitch = -42f + s * 24f; out.forearmLPitch = -85f; out.armLRoll = 16f
                out.thighLPitch = -4f; out.thighRPitch = 4f; out.shinLPitch = 4f; out.shinRPitch = 4f
            }
            AnimState.SWITCH_WEAPON -> {
                out.torsoYaw = 14f
                out.armRPitch = -120f; out.forearmRPitch = -45f; out.armRRoll = -16f
                out.armLPitch = -25f; out.forearmLPitch = -35f; out.armLRoll = 14f
                out.thighLPitch = 0f; out.thighRPitch = 0f; out.shinLPitch = 0f; out.shinRPitch = 0f
            }
            AnimState.THROW_GRENADE -> {
                out.torsoYaw = -22f
                out.armRPitch = -135f + s * 25f; out.forearmRPitch = -30f; out.armRRoll = -18f
                out.armLPitch = -55f; out.forearmLPitch = -25f; out.armLRoll = 20f
                out.thighLPitch = -14f; out.thighRPitch = 14f; out.shinLPitch = 10f; out.shinRPitch = 10f
            }
            AnimState.MELEE -> {
                out.torsoYaw = s * 35f
                out.torsoPitch = 14f
                out.armRPitch = -95f + s * 55f; out.forearmRPitch = -25f; out.armRRoll = -20f
                out.armLPitch = -35f; out.forearmLPitch = -55f; out.armLRoll = 18f
                out.thighLPitch = -18f; out.thighRPitch = 16f; out.shinLPitch = 16f; out.shinRPitch = 10f
            }
            AnimState.CLIMB -> {
                out.torsoPitch = 16f
                out.armLPitch = -95f + s * 35f; out.forearmLPitch = -45f
                out.armRPitch = -95f - s * 35f; out.forearmRPitch = -45f
                out.thighLPitch = -45f - s * 25f; out.shinLPitch = 65f
                out.thighRPitch = -45f + s * 25f; out.shinRPitch = 65f
            }
            AnimState.SWIM -> {
                out.pelvisY = 0.55f
                out.pelvisPitch = 72f
                out.headPitch = -58f
                out.armLPitch = -110f + s * 45f; out.forearmLPitch = -20f; out.armLRoll = 25f
                out.armRPitch = -110f - s * 45f; out.forearmRPitch = -20f; out.armRRoll = -25f
                out.thighLPitch = s * 24f; out.shinLPitch = 18f
                out.thighRPitch = -s * 24f; out.shinRPitch = 18f
            }
            AnimState.VICTORY -> {
                when (victoryVariant % 3) {
                    1 -> { // Tactical salute
                        out.armRPitch = -125f; out.forearmRPitch = -95f; out.armRRoll = -12f
                        out.armLPitch = 6f; out.forearmLPitch = -12f; out.armLRoll = 12f
                    }
                    2 -> { // Fist pump celebration
                        out.armRPitch = -145f + s * 12f; out.forearmRPitch = -25f; out.armRRoll = -18f
                        out.armLPitch = -145f - s * 12f; out.forearmLPitch = -25f; out.armLRoll = 18f
                    }
                    else -> { // Champion hero raise
                        out.torsoPitch = -6f
                        out.armRPitch = -150f; out.forearmRPitch = -18f; out.armRRoll = -22f
                        out.armLPitch = -25f; out.forearmLPitch = -40f; out.armLRoll = 16f
                    }
                }
                out.thighLPitch = -4f; out.thighRPitch = 4f; out.shinLPitch = 0f; out.shinRPitch = 0f
            }
            AnimState.DEFEAT -> {
                out.pelvisY = 0.58f
                out.torsoPitch = 28f
                out.headPitch = 24f
                out.armLPitch = -20f; out.forearmLPitch = -60f; out.armLRoll = 10f
                out.armRPitch = -20f; out.forearmRPitch = -60f; out.armRRoll = -10f
                out.thighLPitch = -75f; out.shinLPitch = 110f
                out.thighRPitch = -75f; out.shinRPitch = 110f
            }
            AnimState.DEATH -> {
                out.pelvisY = 0.16f
                out.pelvisPitch = -88f
                out.bodyRoll = 18f
                out.armLPitch = -25f; out.armLRoll = 48f; out.forearmLPitch = -15f
                out.armRPitch = -18f; out.armRRoll = -52f; out.forearmRPitch = -10f
                out.thighLPitch = -12f; out.thighRPitch = 16f; out.shinLPitch = 14f; out.shinRPitch = 8f
            }
        }
    }
}

/**
 * Renders an articulated 3D human using hierarchical bone transforms,
 * drawing weapon attached cleanly to the right hand.
 */
object HumanoidRenderer {
    private val matRoot = FloatArray(16)
    private val matPelvis = FloatArray(16)
    private val matTorso = FloatArray(16)
    private val matHead = FloatArray(16)
    private val matArm = FloatArray(16)
    private val matForearm = FloatArray(16)
    private val matWeapon = FloatArray(16)
    private val matThigh = FloatArray(16)
    private val matShin = FloatArray(16)
    private val matBoot = FloatArray(16)
    private val mvp = FloatArray(16)

    fun drawCharacter(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        meshes: HumanoidMeshSet,
        pose: HumanoidPose,
        worldX: Float,
        worldY: Float,
        worldZ: Float,
        yawDeg: Float,
        weaponMesh: GpuMesh?,
        isShadowPass: Boolean = false,
    ) {
        Matrix.setIdentityM(matRoot, 0)
        Matrix.translateM(matRoot, 0, worldX, worldY, worldZ)
        Matrix.rotateM(matRoot, 0, yawDeg, 0f, 1f, 0f)

        // Pelvis
        Matrix.setIdentityM(matPelvis, 0)
        Matrix.translateM(matPelvis, 0, 0f, pose.pelvisY, 0f)
        Matrix.rotateM(matPelvis, 0, pose.pelvisPitch, 1f, 0f, 0f)
        Matrix.rotateM(matPelvis, 0, pose.bodyRoll, 0f, 0f, 1f)
        Matrix.multiplyMM(matPelvis, 0, matRoot, 0, matPelvis.copyOf(), 0)
        drawPart(shader, vpMatrix, matPelvis, meshes.pelvis)

        // Torso + Jacket + Vest + Backpack
        Matrix.setIdentityM(matTorso, 0)
        Matrix.translateM(matTorso, 0, 0f, 0.08f, 0f)
        Matrix.rotateM(matTorso, 0, pose.torsoYaw, 0f, 1f, 0f)
        Matrix.rotateM(matTorso, 0, pose.torsoPitch, 1f, 0f, 0f)
        Matrix.multiplyMM(matTorso, 0, matPelvis, 0, matTorso.copyOf(), 0)
        drawPart(shader, vpMatrix, matTorso, meshes.torso)
        meshes.jacketMesh?.let { drawPart(shader, vpMatrix, matTorso, it) }
        meshes.vestMesh?.let { drawPart(shader, vpMatrix, matTorso, it) }
        meshes.backpackMesh?.let { drawPart(shader, vpMatrix, matTorso, it) }

        // Neck & Head + Face + Hair + Helmet + Mask + Glasses
        Matrix.setIdentityM(matHead, 0)
        Matrix.translateM(matHead, 0, 0f, 0.44f, 0f)
        drawPart(shader, vpMatrix, matTorso.mulLocal(0f, 0.44f, 0f), meshes.neck)

        Matrix.setIdentityM(matHead, 0)
        Matrix.translateM(matHead, 0, 0f, 0.51f, 0f)
        Matrix.rotateM(matHead, 0, pose.headYaw, 0f, 1f, 0f)
        Matrix.rotateM(matHead, 0, pose.headPitch, 1f, 0f, 0f)
        Matrix.multiplyMM(matHead, 0, matTorso, 0, matHead.copyOf(), 0)
        drawPart(shader, vpMatrix, matHead, meshes.headWithFace)
        if (!isShadowPass && pose.blinkScale > 0.5f) {
            drawPart(shader, vpMatrix, matHead, meshes.eyelids)
        }
        if (!isShadowPass) {
            val matTalk = matHead.copyOf()
            Matrix.translateM(matTalk, 0, 0f, -pose.talkOffset, 0f)
            drawPart(shader, vpMatrix, matTalk, meshes.mouthTalk)
        }
        if (meshes.appearance.helmetLevel == 0) {
            meshes.hair?.let { drawPart(shader, vpMatrix, matHead, it) }
        }
        meshes.beard?.let { drawPart(shader, vpMatrix, matHead, it) }
        meshes.helmetMesh?.let { drawPart(shader, vpMatrix, matHead, it) }
        meshes.maskMesh?.let { drawPart(shader, vpMatrix, matHead, it) }
        meshes.glassesMesh?.let { drawPart(shader, vpMatrix, matHead, it) }

        val shoulderX = if (meshes.appearance.gender == Gender.FEMALE) 0.175f else 0.205f

        // Left Arm + Forearm
        buildLimbChain(
            parent = matTorso,
            tx = -shoulderX, ty = 0.36f, tz = 0f,
            pitch1 = pose.armLPitch, roll1 = pose.armLRoll,
            len1 = -0.27f, pitch2 = pose.forearmLPitch,
            mesh1 = meshes.upperArmL, mesh2 = meshes.forearmL,
            shader = shader, vpMatrix = vpMatrix,
        )

        // Right Arm + Forearm + Held Weapon IK Mount
        Matrix.setIdentityM(matArm, 0)
        Matrix.translateM(matArm, 0, shoulderX, 0.36f, 0f)
        Matrix.rotateM(matArm, 0, pose.armRPitch, 1f, 0f, 0f)
        Matrix.rotateM(matArm, 0, pose.armRRoll, 0f, 0f, 1f)
        Matrix.multiplyMM(matArm, 0, matTorso, 0, matArm.copyOf(), 0)
        drawPart(shader, vpMatrix, matArm, meshes.upperArmR)

        Matrix.setIdentityM(matForearm, 0)
        Matrix.translateM(matForearm, 0, 0f, -0.27f, 0f)
        Matrix.rotateM(matForearm, 0, pose.forearmRPitch, 1f, 0f, 0f)
        Matrix.multiplyMM(matForearm, 0, matArm, 0, matForearm.copyOf(), 0)
        drawPart(shader, vpMatrix, matForearm, meshes.forearmR)

        if (weaponMesh != null && !isShadowPass) {
            Matrix.setIdentityM(matWeapon, 0)
            Matrix.translateM(matWeapon, 0, 0f, -0.27f, 0.03f)
            Matrix.rotateM(matWeapon, 0, 82f, 1f, 0f, 0f)
            Matrix.multiplyMM(matWeapon, 0, matForearm, 0, matWeapon.copyOf(), 0)
            drawPart(shader, vpMatrix, matWeapon, weaponMesh)
        }

        // Left Leg -> Shin -> Boot
        drawLeg(shader, vpMatrix, matPelvis, -0.095f, pose.thighLPitch, pose.shinLPitch, meshes.thighL, meshes.shinL, meshes.bootL)
        // Right Leg -> Shin -> Boot
        drawLeg(shader, vpMatrix, matPelvis, 0.095f, pose.thighRPitch, pose.shinRPitch, meshes.thighR, meshes.shinR, meshes.bootR)
    }

    private fun buildLimbChain(
        parent: FloatArray,
        tx: Float, ty: Float, tz: Float,
        pitch1: Float, roll1: Float,
        len1: Float, pitch2: Float,
        mesh1: GpuMesh, mesh2: GpuMesh,
        shader: ShaderProgram, vpMatrix: FloatArray,
    ) {
        Matrix.setIdentityM(matArm, 0)
        Matrix.translateM(matArm, 0, tx, ty, tz)
        Matrix.rotateM(matArm, 0, pitch1, 1f, 0f, 0f)
        Matrix.rotateM(matArm, 0, roll1, 0f, 0f, 1f)
        Matrix.multiplyMM(matArm, 0, parent, 0, matArm.copyOf(), 0)
        drawPart(shader, vpMatrix, matArm, mesh1)

        Matrix.setIdentityM(matForearm, 0)
        Matrix.translateM(matForearm, 0, 0f, len1, 0f)
        Matrix.rotateM(matForearm, 0, pitch2, 1f, 0f, 0f)
        Matrix.multiplyMM(matForearm, 0, matArm, 0, matForearm.copyOf(), 0)
        drawPart(shader, vpMatrix, matForearm, mesh2)
    }

    private fun drawLeg(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        pelvis: FloatArray,
        hipX: Float,
        thighPitch: Float,
        shinPitch: Float,
        thigh: GpuMesh,
        shin: GpuMesh,
        boot: GpuMesh,
    ) {
        Matrix.setIdentityM(matThigh, 0)
        Matrix.translateM(matThigh, 0, hipX, -0.04f, 0f)
        Matrix.rotateM(matThigh, 0, thighPitch, 1f, 0f, 0f)
        Matrix.multiplyMM(matThigh, 0, pelvis, 0, matThigh.copyOf(), 0)
        drawPart(shader, vpMatrix, matThigh, thigh)

        Matrix.setIdentityM(matShin, 0)
        Matrix.translateM(matShin, 0, 0f, -0.41f, 0f)
        Matrix.rotateM(matShin, 0, shinPitch, 1f, 0f, 0f)
        Matrix.multiplyMM(matShin, 0, matThigh, 0, matShin.copyOf(), 0)
        drawPart(shader, vpMatrix, matShin, shin)

        Matrix.setIdentityM(matBoot, 0)
        Matrix.translateM(matBoot, 0, 0f, -0.39f, 0f)
        Matrix.multiplyMM(matBoot, 0, matShin, 0, matBoot.copyOf(), 0)
        drawPart(shader, vpMatrix, matBoot, boot)
    }

    private fun FloatArray.mulLocal(x: Float, y: Float, z: Float): FloatArray {
        val out = this.copyOf()
        Matrix.translateM(out, 0, x, y, z)
        return out
    }

    private fun drawPart(shader: ShaderProgram, vpMatrix: FloatArray, model: FloatArray, mesh: GpuMesh) {
        Matrix.multiplyMM(mvp, 0, vpMatrix, 0, model, 0)
        GLES30.glUniformMatrix4fv(shader.uModelMatrix, 1, false, model, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpMatrix, 1, false, mvp, 0)
        mesh.draw()
    }
}
