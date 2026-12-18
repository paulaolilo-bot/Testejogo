package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Procedural low-poly 3D mesh builder outputting interleaved floats:
 * [x, y, z, nx, ny, nz, r, g, b] (9 floats per vertex, GL_TRIANGLES)
 */
object GlMeshBuilder {

    const val FLOATS_PER_VERTEX = 9

    private class MeshAcc {
        private var data = FloatArray(1024)
        private var count = 0

        fun addTri(
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            r: Float, g: Float, b: Float
        ) {
            val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
            val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len > 1e-5f) {
                nx /= len; ny /= len; nz /= len
            } else {
                nx = 0f; ny = 1f; nz = 0f
            }
            pushVertex(x1, y1, z1, nx, ny, nz, r, g, b)
            pushVertex(x2, y2, z2, nx, ny, nz, r, g, b)
            pushVertex(x3, y3, z3, nx, ny, nz, r, g, b)
        }

        private fun pushVertex(
            x: Float, y: Float, z: Float,
            nx: Float, ny: Float, nz: Float,
            r: Float, g: Float, b: Float
        ) {
            if (count + 9 > data.size) {
                data = data.copyOf(data.size * 2)
            }
            data[count++] = x; data[count++] = y; data[count++] = z
            data[count++] = nx; data[count++] = ny; data[count++] = nz
            data[count++] = r; data[count++] = g; data[count++] = b
        }

        fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
            val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
            val x0 = cx - hx; val x1 = cx + hx
            val y0 = cy - hy; val y1 = cy + hy
            val z0 = cz - hz; val z1 = cz + hz
            // Top
            addTri(x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b)
            addTri(x0, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b)
            // Bottom
            addTri(x0, y0, z0, x1, y0, z0, x1, y0, z1, r * 0.7f, g * 0.7f, b * 0.7f)
            addTri(x0, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.7f, g * 0.7f, b * 0.7f)
            // Front (+Z)
            addTri(x0, y0, z1, x1, y0, z1, x1, y1, z1, r, g, b)
            addTri(x0, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b)
            // Back (-Z)
            addTri(x1, y0, z0, x0, y0, z0, x0, y1, z0, r * 0.9f, g * 0.9f, b * 0.9f)
            addTri(x1, y0, z0, x0, y1, z0, x1, y1, z0, r * 0.9f, g * 0.9f, b * 0.9f)
            // Right (+X)
            addTri(x1, y0, z1, x1, y0, z0, x1, y1, z0, r * 0.95f, g * 0.95f, b * 0.95f)
            addTri(x1, y0, z1, x1, y1, z0, x1, y1, z1, r * 0.95f, g * 0.95f, b * 0.95f)
            // Left (-X)
            addTri(x0, y0, z0, x0, y0, z1, x0, y1, z1, r * 0.95f, g * 0.95f, b * 0.95f)
            addTri(x0, y0, z0, x0, y1, z1, x0, y1, z0, r * 0.95f, g * 0.95f, b * 0.95f)
        }

        fun addCone(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, sides: Int, r: Float, g: Float, b: Float) {
            val topY = baseY + height
            for (i in 0 until sides) {
                val a0 = i * (2f * PI.toFloat() / sides)
                val a1 = (i + 1) * (2f * PI.toFloat() / sides)
                val x0 = cx + cos(a0) * radius; val z0 = cz + sin(a0) * radius
                val x1 = cx + cos(a1) * radius; val z1 = cz + sin(a1) * radius
                addTri(x0, baseY, z0, x1, baseY, z1, cx, topY, cz, r, g, b)
            }
        }

        fun addPrism(cx: Float, baseY: Float, cz: Float, radBot: Float, radTop: Float, height: Float, sides: Int, r: Float, g: Float, b: Float) {
            val topY = baseY + height
            for (i in 0 until sides) {
                val a0 = i * (2f * PI.toFloat() / sides)
                val a1 = (i + 1) * (2f * PI.toFloat() / sides)
                val bx0 = cx + cos(a0) * radBot; val bz0 = cz + sin(a0) * radBot
                val bx1 = cx + cos(a1) * radBot; val bz1 = cz + sin(a1) * radBot
                val tx0 = cx + cos(a0) * radTop; val tz0 = cz + sin(a0) * radTop
                val tx1 = cx + cos(a1) * radTop; val tz1 = cz + sin(a1) * radTop
                addTri(bx0, baseY, bz0, bx1, baseY, bz1, tx1, topY, tz1, r, g, b)
                addTri(bx0, baseY, bz0, tx1, topY, tz1, tx0, topY, tz0, r, g, b)
                addTri(cx, topY, cz, tx0, topY, tz0, tx1, topY, tz1, r * 1.05f, g * 1.05f, b * 1.05f)
            }
        }

        fun addOctahedron(cx: Float, cy: Float, cz: Float, rad: Float, heightHalf: Float, r: Float, g: Float, b: Float) {
            val pts = arrayOf(
                floatArrayOf(cx + rad, cy, cz),
                floatArrayOf(cx, cy, cz + rad),
                floatArrayOf(cx - rad, cy, cz),
                floatArrayOf(cx, cy, cz - rad)
            )
            for (i in 0 until 4) {
                val p0 = pts[i]
                val p1 = pts[(i + 1) % 4]
                addTri(p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], cx, cy + heightHalf, cz, r, g, b)
                addTri(p1[0], p1[1], p1[2], p0[0], p0[1], p0[2], cx, cy - heightHalf, cz, r * 0.8f, g * 0.8f, b * 0.8f)
            }
        }

        fun toArray(): FloatArray = data.copyOf(count)
    }

    fun buildGroundPlane(gridHalf: Int, tileSize: Float, cA: FloatArray, cB: FloatArray, cliff: FloatArray): FloatArray {
        val acc = MeshAcc()
        for (gx in -gridHalf until gridHalf) {
            for (gz in -gridHalf until gridHalf) {
                val x0 = gx * tileSize
                val x1 = x0 + tileSize
                val z0 = gz * tileSize
                val z1 = z0 + tileSize
                val hash = ((gx * 37 + gz * 17) and 3)
                val col = if ((gx + gz) % 2 == 0) cA else cB
                val tint = 0.94f + hash * 0.03f
                val r = (col[0] * tint).coerceAtMost(1f)
                val g = (col[1] * tint).coerceAtMost(1f)
                val b = (col[2] * tint).coerceAtMost(1f)
                acc.addTri(x0, 0f, z1, x1, 0f, z1, x1, 0f, z0, r, g, b)
                acc.addTri(x0, 0f, z1, x1, 0f, z0, x0, 0f, z0, r, g, b)
            }
        }
        // Canyon perimeter cliffs around the arena
        val wallDist = gridHalf * tileSize + 1.5f
        val wallLen = gridHalf * tileSize * 2f + 6f
        acc.addBox(0f, 2.2f, -wallDist, wallLen, 4.8f, 3.2f, cliff[0], cliff[1], cliff[2])
        acc.addBox(0f, 2.2f, wallDist, wallLen, 4.8f, 3.2f, cliff[0], cliff[1], cliff[2])
        acc.addBox(-wallDist, 2.2f, 0f, 3.2f, 4.8f, wallLen, cliff[0], cliff[1], cliff[2])
        acc.addBox(wallDist, 2.2f, 0f, 3.2f, 4.8f, wallLen, cliff[0], cliff[1], cliff[2])

        // Central runic rift floor accent
        acc.addPrism(0f, 0.01f, 0f, 3.2f, 2.8f, 0.06f, 12, 0.14f, 0.85f, 0.62f)
        return acc.toArray()
    }

    /**
     * Dark muscular runic hero mesh inspired by reference screenshot:
     * sculpted torso, broad shoulders, pale glowing back/chest runic markings,
     * legs, arms, emerald jade weapon + floating curved tail blade!
     */
    fun buildHeroMesh(body: FloatArray, vein: FloatArray, blade: FloatArray): FloatArray {
        val acc = MeshAcc()
        val br = body[0]; val bg = body[1]; val bb = body[2]
        val vr = vein[0]; val vg = vein[1]; val vb = vein[2]
        val wr = blade[0]; val wg = blade[1]; val wb = blade[2]

        // Legs
        acc.addBox(-0.22f, 0.38f, 0f, 0.24f, 0.76f, 0.26f, br, bg, bb)
        acc.addBox(0.22f, 0.38f, 0f, 0.24f, 0.76f, 0.26f, br, bg, bb)
        // Muscular V-taper torso
        acc.addBox(0f, 1.05f, 0f, 0.68f, 0.72f, 0.42f, br, bg, bb)
        // Broad shoulders
        acc.addBox(-0.48f, 1.26f, 0f, 0.32f, 0.30f, 0.34f, br * 1.15f, bg * 1.15f, bb * 1.15f)
        acc.addBox(0.48f, 1.26f, 0f, 0.32f, 0.30f, 0.34f, br * 1.15f, bg * 1.15f, bb * 1.15f)
        // Glowing pale runic veins on back and chest (signature look!)
        acc.addBox(0f, 1.14f, -0.22f, 0.12f, 0.42f, 0.05f, vr, vg, vb)
        acc.addBox(-0.18f, 1.22f, -0.22f, 0.16f, 0.09f, 0.05f, vr, vg, vb)
        acc.addBox(0.18f, 1.22f, -0.22f, 0.16f, 0.09f, 0.05f, vr, vg, vb)
        acc.addBox(0f, 1.14f, 0.22f, 0.12f, 0.38f, 0.05f, vr, vg, vb)
        // Arms
        acc.addBox(-0.56f, 0.90f, 0.05f, 0.22f, 0.56f, 0.24f, br, bg, bb)
        acc.addBox(0.56f, 0.90f, 0.12f, 0.22f, 0.56f, 0.24f, br, bg, bb)
        // Head + glowing eyes
        acc.addBox(0f, 1.62f, 0.02f, 0.38f, 0.38f, 0.38f, br * 1.1f, bg * 1.1f, bb * 1.1f)
        acc.addBox(-0.09f, 1.65f, 0.22f, 0.08f, 0.06f, 0.04f, wr, wg, wb)
        acc.addBox(0.09f, 1.65f, 0.22f, 0.08f, 0.06f, 0.04f, wr, wg, wb)
        // Right-hand Jade Battle Axe / Weapon
        acc.addBox(0.62f, 0.78f, 0.48f, 0.09f, 0.09f, 0.95f, 0.46f, 0.34f, 0.20f)
        acc.addBox(0.62f, 0.82f, 0.92f, 0.44f, 0.34f, 0.22f, wr, wg, wb)
        // Curved symbiote tail-blade rising above left shoulder (directly from reference!)
        acc.addBox(-0.34f, 1.38f, -0.26f, 0.14f, 0.52f, 0.14f, br * 1.3f, bg * 1.4f, bb * 1.7f)
        acc.addBox(-0.36f, 1.88f, -0.34f, 0.12f, 0.56f, 0.12f, br * 1.3f, bg * 1.4f, bb * 1.7f)
        acc.addCone(-0.36f, 2.15f, -0.34f, 0.18f, 0.55f, 4, wr, wg, wb)
        return acc.toArray()
    }

    fun buildEnemyMesh(kind: EnemyKind, tint: FloatArray): FloatArray {
        val acc = MeshAcc()
        val r = tint[0]; val g = tint[1]; val b = tint[2]
        when (kind) {
            EnemyKind.SWARMER -> {
                acc.addBox(0f, 0.42f, 0f, 0.56f, 0.52f, 0.56f, r, g, b)
                acc.addCone(0f, 0.68f, 0f, 0.35f, 0.42f, 5, r * 1.15f, g * 1.15f, b * 1.15f)
                acc.addBox(0f, 0.48f, 0.30f, 0.26f, 0.10f, 0.08f, 1f, 0.92f, 0.35f)
            }
            EnemyKind.BRUTE -> {
                acc.addBox(0f, 0.72f, 0f, 0.96f, 0.98f, 0.78f, r * 0.85f, g * 0.85f, b * 0.85f)
                acc.addBox(-0.62f, 0.82f, 0.08f, 0.32f, 0.72f, 0.34f, r, g, b)
                acc.addBox(0.62f, 0.82f, 0.08f, 0.32f, 0.72f, 0.34f, r, g, b)
                acc.addBox(0f, 1.38f, 0.06f, 0.48f, 0.42f, 0.44f, r * 1.1f, g * 1.1f, b * 1.1f)
            }
            EnemyKind.SPITTER -> {
                acc.addOctahedron(0f, 0.85f, 0f, 0.55f, 0.68f, r, g, b)
                acc.addOctahedron(0f, 1.60f, 0f, 0.26f, 0.30f, 1f, 0.85f, 0.3f)
            }
            EnemyKind.DASHER -> {
                acc.addCone(0f, 0.25f, 0f, 0.55f, 0.95f, 4, r, g, b)
                acc.addBox(0f, 0.55f, 0.32f, 0.28f, 0.22f, 0.46f, 1f, 0.6f, 0.2f)
            }
            EnemyKind.SPLITTER -> {
                acc.addPrism(0f, 0.1f, 0f, 0.68f, 0.52f, 0.82f, 6, r, g, b)
                acc.addOctahedron(0f, 1.15f, 0f, 0.38f, 0.35f, 0.3f, 0.95f, 0.65f)
            }
            EnemyKind.ELITE -> {
                acc.addBox(0f, 0.95f, 0f, 1.18f, 1.24f, 0.95f, 0.24f, 0.16f, 0.34f)
                acc.addBox(0f, 1.05f, 0.48f, 0.48f, 0.44f, 0.12f, 1f, 0.74f, 0.16f)
                acc.addCone(-0.55f, 1.55f, 0f, 0.22f, 0.62f, 4, 1f, 0.65f, 0.15f)
                acc.addCone(0.55f, 1.55f, 0f, 0.22f, 0.62f, 4, 1f, 0.65f, 0.15f)
            }
            EnemyKind.BOSS -> {
                // Massive obsidian horned Titan Boss
                acc.addBox(-0.62f, 0.68f, 0f, 0.66f, 1.36f, 0.72f, 0.16f, 0.15f, 0.19f)
                acc.addBox(0.62f, 0.68f, 0f, 0.66f, 1.36f, 0.72f, 0.16f, 0.15f, 0.19f)
                acc.addBox(0f, 1.90f, 0f, 1.88f, 1.48f, 1.24f, 0.18f, 0.16f, 0.20f)
                // Glowing core cracks
                acc.addBox(0f, 1.92f, 0.64f, 0.62f, 0.68f, 0.10f, r, g, b)
                // Giant shoulders & curved stone horns
                acc.addBox(-1.26f, 2.25f, 0f, 0.80f, 0.78f, 0.88f, 0.22f, 0.19f, 0.24f)
                acc.addBox(1.26f, 2.25f, 0f, 0.80f, 0.78f, 0.88f, 0.22f, 0.19f, 0.24f)
                acc.addBox(-1.35f, 1.30f, 0.25f, 0.56f, 1.24f, 0.56f, 0.18f, 0.16f, 0.20f)
                acc.addBox(1.35f, 1.30f, 0.25f, 0.56f, 1.24f, 0.56f, 0.18f, 0.16f, 0.20f)
                acc.addBox(0f, 2.95f, 0.10f, 0.88f, 0.82f, 0.88f, 0.16f, 0.15f, 0.18f)
                acc.addCone(-0.56f, 3.25f, 0.05f, 0.26f, 0.96f, 4, r, g, b)
                acc.addCone(0.56f, 3.25f, 0.05f, 0.26f, 0.96f, 4, r, g, b)
            }
        }
        return acc.toArray()
    }

    fun buildPropMesh(style: Int, colA: FloatArray, colB: FloatArray): FloatArray {
        val acc = MeshAcc()
        when (style) {
            0 -> { // Stylized faceted canyon rock/boulder
                acc.addPrism(0f, 0f, 0f, 1.0f, 0.68f, 1.05f, 6, colB[0], colB[1], colB[2])
                acc.addPrism(0.45f, 0f, 0.35f, 0.55f, 0.32f, 0.62f, 5, colB[0] * 0.88f, colB[1] * 0.88f, colB[2] * 0.88f)
            }
            1 -> { // Stylized layered low-poly tree / glowing totem (nod to reference!)
                acc.addPrism(0f, 0f, 0f, 0.28f, 0.20f, 0.72f, 6, 0.42f, 0.26f, 0.16f)
                acc.addCone(0f, 0.55f, 0f, 1.05f, 1.15f, 7, colA[0], colA[1], colA[2])
                acc.addCone(0f, 1.25f, 0f, 0.78f, 0.95f, 7, colA[0] * 1.08f, colA[1] * 1.08f, colA[2] * 1.08f)
                acc.addOctahedron(0f, 2.28f, 0f, 0.18f, 0.20f, 1f, 0.85f, 0.25f)
            }
            else -> { // Ancient ruin pillar / glowing crystal spire
                acc.addBox(0f, 0.35f, 0f, 1.15f, 0.70f, 1.15f, colB[0], colB[1], colB[2])
                acc.addPrism(0f, 0.70f, 0f, 0.48f, 0.38f, 1.65f, 6, colB[0] * 0.9f, colB[1] * 0.9f, colB[2] * 0.9f)
                acc.addOctahedron(0f, 2.55f, 0f, 0.32f, 0.46f, colA[0], colA[1], colA[2])
            }
        }
        return acc.toArray()
    }

    fun buildRingMesh(innerRatio: Float = 0.78f, sides: Int = 24): FloatArray {
        val acc = MeshAcc()
        for (i in 0 until sides) {
            val a0 = i * (2f * PI.toFloat() / sides)
            val a1 = (i + 1) * (2f * PI.toFloat() / sides)
            val ox0 = cos(a0); val oz0 = sin(a0)
            val ox1 = cos(a1); val oz1 = sin(a1)
            val ix0 = ox0 * innerRatio; val iz0 = oz0 * innerRatio
            val ix1 = ox1 * innerRatio; val iz1 = oz1 * innerRatio
            acc.addTri(ix0, 0.04f, iz0, ox0, 0.04f, oz0, ox1, 0.04f, oz1, 1f, 1f, 1f)
            acc.addTri(ix0, 0.04f, iz0, ox1, 0.04f, oz1, ix1, 0.04f, iz1, 1f, 1f, 1f)
        }
        return acc.toArray()
    }

    fun buildShadowDisc(sides: Int = 16): FloatArray {
        val acc = MeshAcc()
        for (i in 0 until sides) {
            val a0 = i * (2f * PI.toFloat() / sides)
            val a1 = (i + 1) * (2f * PI.toFloat() / sides)
            acc.addTri(0f, 0.02f, 0f, cos(a0), 0.02f, sin(a0), cos(a1), 0.02f, sin(a1), 0.04f, 0.03f, 0.04f)
        }
        return acc.toArray()
    }

    fun buildOrbMesh(): FloatArray {
        val acc = MeshAcc()
        acc.addOctahedron(0f, 0f, 0f, 0.45f, 0.45f, 1f, 1f, 1f)
        return acc.toArray()
    }

    fun buildSpinBladeMesh(): FloatArray {
        val acc = MeshAcc()
        acc.addBox(0f, 0f, 0f, 0.95f, 0.14f, 0.34f, 0.15f, 0.96f, 0.65f)
        acc.addCone(0.48f, -0.04f, 0f, 0.16f, 0.32f, 4, 0.85f, 1f, 0.92f)
        return acc.toArray()
    }

    fun buildChestMesh(): FloatArray {
        val acc = MeshAcc()
        acc.addBox(0f, 0.40f, 0f, 1.05f, 0.65f, 0.78f, 0.55f, 0.24f, 0.12f)
        acc.addBox(0f, 0.78f, 0f, 1.12f, 0.26f, 0.84f, 0.96f, 0.72f, 0.18f)
        acc.addOctahedron(0f, 1.30f, 0f, 0.24f, 0.32f, 0.18f, 0.96f, 0.68f)
        return acc.toArray()
    }
}
