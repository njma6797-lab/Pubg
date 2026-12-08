package com.example.engine3d

import com.example.model.VehicleType

object VehicleMeshFactory {
    fun buildVehicleMesh(type: VehicleType): GpuMesh {
        val b = MeshBuilder()
        val tire = 0xFF111418.toInt()
        val rim = 0xFFCBD5E1.toInt()
        val glass = 0xFF38BDF8.toInt()
        val headlight = 0xFFFEF08A.toInt()
        val taillight = 0xFFE63946.toInt()

        when (type) {
            VehicleType.SEDAN -> {
                val body = 0xFF3B82F6.toInt()
                val dark = 0xFF1E293B.toInt()
                b.addBox(0f, 0.55f, 0f, 1.85f, 0.58f, 4.2f, body, roughness = 0.28f, metallic = 0.72f)
                b.addBox(0f, 1.05f, -0.25f, 1.60f, 0.52f, 2.0f, body, roughness = 0.28f, metallic = 0.72f)
                // Windows
                b.addBox(0f, 1.05f, -0.25f, 1.63f, 0.36f, 1.75f, glass, roughness = 0.12f, metallic = 0.9f)
                // Bumpers & Lights
                b.addBox(0f, 0.34f, 2.12f, 1.88f, 0.20f, 0.16f, dark, roughness = 0.6f)
                b.addBox(-0.66f, 0.62f, 2.11f, 0.34f, 0.16f, 0.08f, headlight, roughness = 0.15f)
                b.addBox(0.66f, 0.62f, 2.11f, 0.34f, 0.16f, 0.08f, headlight, roughness = 0.15f)
                b.addBox(-0.66f, 0.62f, -2.11f, 0.36f, 0.15f, 0.08f, taillight, roughness = 0.2f)
                b.addBox(0.66f, 0.62f, -2.11f, 0.36f, 0.15f, 0.08f, taillight, roughness = 0.2f)
                // Wheels
                for (wx in listOf(-0.92f, 0.92f)) {
                    for (wz in listOf(1.32f, -1.32f)) {
                        b.addWheelX(wx, 0.34f, wz, 0.28f, 0.34f, tire, rim)
                    }
                }
            }
            VehicleType.SUV_4X4 -> {
                val body = 0xFF3F4E3A.toInt()
                val rack = 0xFF1F242D.toInt()
                b.addBox(0f, 0.72f, 0f, 2.05f, 0.72f, 4.45f, body, roughness = 0.45f, metallic = 0.45f)
                b.addBox(0f, 1.32f, -0.32f, 1.86f, 0.64f, 2.65f, body, roughness = 0.45f, metallic = 0.45f)
                b.addBox(0f, 1.32f, -0.32f, 1.89f, 0.44f, 2.35f, glass, roughness = 0.14f, metallic = 0.9f)
                // Roof rack + spare wheel
                b.addBox(0f, 1.69f, -0.32f, 1.65f, 0.10f, 2.2f, rack, roughness = 0.6f, metallic = 0.6f)
                b.addWheelX(0f, 0.98f, -2.30f, 0.30f, 0.40f, tire, rim)
                b.addBox(-0.72f, 0.80f, 2.24f, 0.36f, 0.18f, 0.08f, headlight)
                b.addBox(0.72f, 0.80f, 2.24f, 0.36f, 0.18f, 0.08f, headlight)
                for (wx in listOf(-1.02f, 1.02f)) {
                    for (wz in listOf(1.42f, -1.42f)) {
                        b.addWheelX(wx, 0.42f, wz, 0.34f, 0.42f, tire, rim)
                    }
                }
            }
            VehicleType.MOTORCYCLE -> {
                val body = 0xFFE63946.toInt()
                val frame = 0xFF1E293B.toInt()
                b.addBox(0f, 0.66f, 0.05f, 0.34f, 0.44f, 1.35f, frame, roughness = 0.4f, metallic = 0.7f)
                b.addBox(0f, 0.88f, 0.25f, 0.38f, 0.28f, 0.62f, body, roughness = 0.25f, metallic = 0.7f)
                b.addBox(0f, 0.84f, -0.38f, 0.30f, 0.16f, 0.62f, 0xFF0F172A.toInt(), roughness = 0.75f)
                // Handlebars + headlight
                b.addBox(0f, 1.08f, 0.62f, 0.78f, 0.07f, 0.08f, rim, roughness = 0.25f, metallic = 0.85f)
                b.addBox(0f, 0.92f, 0.78f, 0.22f, 0.18f, 0.10f, headlight)
                b.addWheelX(0f, 0.36f, 0.84f, 0.18f, 0.36f, tire, rim)
                b.addWheelX(0f, 0.36f, -0.78f, 0.20f, 0.36f, tire, rim)
            }
            VehicleType.ARMORED_TRUCK -> {
                val armor = 0xFF2D333B.toInt()
                val trim = 0xFFD4A037.toInt()
                b.addBox(0f, 0.95f, 0f, 2.35f, 1.05f, 5.4f, armor, roughness = 0.55f, metallic = 0.55f)
                b.addBox(0f, 1.72f, 0.15f, 2.15f, 0.74f, 3.6f, armor, roughness = 0.55f, metallic = 0.55f)
                // Slotted armored windshields
                b.addBox(0f, 1.70f, 1.96f, 1.75f, 0.24f, 0.08f, glass, roughness = 0.15f, metallic = 0.9f)
                // Front bullbar
                b.addBox(0f, 0.66f, 2.78f, 2.40f, 0.44f, 0.22f, trim, roughness = 0.35f, metallic = 0.8f)
                b.addBox(-0.82f, 1.02f, 2.72f, 0.36f, 0.20f, 0.08f, headlight)
                b.addBox(0.82f, 1.02f, 2.72f, 0.36f, 0.20f, 0.08f, headlight)
                for (wx in listOf(-1.18f, 1.18f)) {
                    for (wz in listOf(1.75f, 0f, -1.75f)) {
                        b.addWheelX(wx, 0.48f, wz, 0.38f, 0.48f, tire, rim)
                    }
                }
            }
        }
        return b.build()
    }
}
