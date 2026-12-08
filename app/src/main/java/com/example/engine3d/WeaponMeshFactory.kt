package com.example.engine3d

import com.example.model.AttachmentType
import com.example.model.WeaponCategory
import com.example.model.WeaponSpec

object WeaponMeshFactory {
    fun buildWeaponMesh(spec: WeaponSpec, attachment: AttachmentType = AttachmentType.NONE): GpuMesh {
        val b = MeshBuilder()
        val body = spec.primaryColor
        val accent = spec.accentColor
        val steel = 0xFF1A1E24.toInt()
        val lens = 0xFF38BDF8.toInt()

        when (spec.category) {
            WeaponCategory.MELEE -> {
                // Tactical Combat Katana / Blade
                b.addBox(0f, 0f, -0.06f, 0.026f, 0.032f, 0.16f, 0xFF1F242D.toInt(), roughness = 0.6f)
                b.addBox(0f, 0f, 0.03f, 0.056f, 0.056f, 0.016f, accent, roughness = 0.25f, metallic = 0.85f)
                b.addBox(0f, 0.005f, 0.36f, 0.012f, 0.036f, 0.64f, body, roughness = 0.18f, metallic = 0.92f)
            }
            WeaponCategory.PISTOL -> {
                b.addBox(0f, -0.045f, -0.02f, 0.030f, 0.095f, 0.042f, steel, roughness = 0.55f)
                b.addBox(0f, 0.015f, 0.06f, 0.032f, 0.038f, 0.20f, body, roughness = 0.30f, metallic = 0.82f)
                b.addCylinderZ(0f, 0.018f, 0.16f, 0.21f, 0.010f, 0.010f, steel)
                if (attachment == AttachmentType.SUPPRESSOR) {
                    b.addCylinderZ(0f, 0.018f, 0.21f, 0.33f, 0.018f, 0.018f, 0xFF111827.toInt())
                }
            }
            WeaponCategory.SMG -> {
                b.addBox(0f, -0.05f, -0.01f, 0.034f, 0.10f, 0.045f, steel, roughness = 0.6f)
                b.addBox(0f, 0.015f, 0.06f, 0.046f, 0.068f, 0.30f, body, roughness = 0.38f, metallic = 0.65f)
                b.addBox(0f, -0.06f, 0.12f, 0.028f, 0.14f, 0.036f, accent, roughness = 0.45f, metallic = 0.5f)
                b.addBox(0f, 0.012f, -0.16f, 0.032f, 0.055f, 0.16f, steel, roughness = 0.5f)
                b.addCylinderZ(0f, 0.018f, 0.21f, 0.34f, 0.014f, 0.014f, steel)
                addAttachmentMeshes(b, attachment, topY = 0.058f, barrelEndZ = 0.34f, gripZ = 0.17f, steel, accent, lens)
            }
            WeaponCategory.SHOTGUN -> {
                b.addBox(0f, -0.04f, -0.06f, 0.038f, 0.09f, 0.05f, steel)
                b.addBox(0f, 0.015f, -0.22f, 0.042f, 0.068f, 0.24f, accent, roughness = 0.5f)
                b.addBox(0f, 0.018f, 0.09f, 0.048f, 0.064f, 0.34f, body, roughness = 0.35f, metallic = 0.72f)
                b.addCylinderZ(0f, 0.030f, 0.25f, 0.62f, 0.016f, 0.015f, steel)
                b.addCylinderZ(0f, 0.004f, 0.25f, 0.54f, 0.014f, 0.014f, body)
                // Pump grip
                b.addBox(0f, -0.008f, 0.36f, 0.044f, 0.042f, 0.16f, 0xFF111827.toInt(), roughness = 0.7f)
            }
            WeaponCategory.SNIPER -> {
                // Sniper body + heavy fluted barrel + bipod + scope
                b.addBox(0f, -0.04f, -0.04f, 0.038f, 0.095f, 0.048f, steel)
                b.addBox(0f, 0.010f, -0.24f, 0.040f, 0.075f, 0.28f, body, roughness = 0.45f)
                b.addBox(0f, 0.018f, 0.14f, 0.052f, 0.072f, 0.44f, body, roughness = 0.38f, metallic = 0.65f)
                b.addBox(0f, -0.06f, 0.10f, 0.032f, 0.09f, 0.068f, steel)
                b.addCylinderZ(0f, 0.028f, 0.36f, 0.88f, 0.016f, 0.014f, steel)
                // Muzzle brake
                b.addBox(0f, 0.028f, 0.90f, 0.036f, 0.030f, 0.07f, accent, roughness = 0.25f, metallic = 0.85f)
                // Long range scope always visible on sniper
                b.addCylinderZ(0f, 0.078f, 0.03f, 0.34f, 0.020f, 0.024f, steel)
                b.addCylinderZ(0f, 0.078f, 0.335f, 0.345f, 0.021f, 0.021f, lens, roughness = 0.1f, metallic = 0.9f)
                if (attachment == AttachmentType.SUPPRESSOR) {
                    b.addCylinderZ(0f, 0.028f, 0.92f, 1.08f, 0.022f, 0.022f, 0xFF0F172A.toInt())
                }
            }
            WeaponCategory.ASSAULT_RIFLE -> {
                // Stock, receiver, curved mag, handguard, barrel
                b.addBox(0f, 0.010f, -0.22f, 0.038f, 0.076f, 0.24f, steel, roughness = 0.55f)
                b.addBox(0f, -0.045f, -0.04f, 0.034f, 0.095f, 0.045f, steel)
                b.addBox(0f, 0.018f, 0.10f, 0.046f, 0.068f, 0.32f, body, roughness = 0.34f, metallic = 0.72f)
                b.addBox(0f, -0.065f, 0.13f, 0.030f, 0.145f, 0.062f, accent, roughness = 0.42f, metallic = 0.55f)
                // Handguard rail
                b.addBox(0f, 0.020f, 0.34f, 0.042f, 0.050f, 0.22f, MeshBuilder.shadeColor(body, 0.85f), roughness = 0.40f, metallic = 0.65f)
                b.addCylinderZ(0f, 0.024f, 0.44f, 0.64f, 0.012f, 0.012f, steel)
                addAttachmentMeshes(b, attachment, topY = 0.064f, barrelEndZ = 0.64f, gripZ = 0.33f, steel, accent, lens)
            }
        }
        return b.build()
    }

    private fun addAttachmentMeshes(
        b: MeshBuilder,
        attachment: AttachmentType,
        topY: Float,
        barrelEndZ: Float,
        gripZ: Float,
        steel: Int,
        accent: Int,
        lens: Int,
    ) {
        when (attachment) {
            AttachmentType.RED_DOT -> {
                b.addBox(0f, topY, 0.09f, 0.032f, 0.032f, 0.065f, steel)
                b.addBox(0f, topY + 0.008f, 0.11f, 0.024f, 0.020f, 0.012f, 0xFFE63946.toInt(), roughness = 0.1f, metallic = 0.9f)
            }
            AttachmentType.SCOPE_4X -> {
                b.addCylinderZ(0f, topY + 0.012f, 0.02f, 0.20f, 0.018f, 0.022f, steel)
                b.addCylinderZ(0f, topY + 0.012f, 0.195f, 0.205f, 0.019f, 0.019f, lens, roughness = 0.1f, metallic = 0.9f)
            }
            AttachmentType.SUPPRESSOR -> {
                b.addCylinderZ(0f, 0.022f, barrelEndZ, barrelEndZ + 0.16f, 0.020f, 0.020f, 0xFF0F172A.toInt())
            }
            AttachmentType.EXTENDED_MAG -> {
                b.addBox(0f, -0.14f, 0.13f, 0.030f, 0.10f, 0.062f, accent, roughness = 0.35f, metallic = 0.6f)
            }
            AttachmentType.FOREGRIP -> {
                b.addBox(0f, -0.042f, gripZ, 0.026f, 0.082f, 0.034f, accent, roughness = 0.6f)
            }
            AttachmentType.NONE -> Unit
        }
    }
}
