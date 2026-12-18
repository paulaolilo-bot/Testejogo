package com.example.engine

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class ShadowRiftGlSurfaceView(
    context: Context,
    val renderer: ShadowRiftGlRenderer
) : GLSurfaceView(context) {
    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}

class ShadowRiftGlRenderer(
    private val engine: RoguelikeEngine,
    private val onFrameHudTick: () -> Unit
) : GLSurfaceView.Renderer {

    private class GpuMesh(val vboId: Int, val vertexCount: Int)

    private var program = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uTintLoc = 0
    private var uFlashLoc = 0
    private var uFogColorLoc = 0
    private var uAlphaLoc = 0
    private var uUnlitLoc = 0

    // Dynamic biome/hero cached meshes
    private var builtBiomeId = -1
    private var builtHeroId = ""
    private var builtWeaponId = ""

    private var groundMesh: GpuMesh? = null
    private var heroMesh: GpuMesh? = null
    private val enemyMeshes = HashMap<EnemyKind, GpuMesh>()
    private val propMeshes = HashMap<Int, GpuMesh>()
    private var shadowMesh: GpuMesh? = null
    private var ringMesh: GpuMesh? = null
    private var orbMesh: GpuMesh? = null
    private var bladeMesh: GpuMesh? = null
    private var chestMesh: GpuMesh? = null

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val clipVec = FloatArray(4)
    private val worldVec = FloatArray(4)

    private var camX = 0f
    private var camZ = 0f
    private var viewportW = 1
    private var viewportH = 1
    private var lastFrameNs = 0L
    private var hudPushAccum = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpLoc = GLES30.glGetUniformLocation(program, "uMvp")
        uModelLoc = GLES30.glGetUniformLocation(program, "uModel")
        uTintLoc = GLES30.glGetUniformLocation(program, "uTint")
        uFlashLoc = GLES30.glGetUniformLocation(program, "uFlash")
        uFogColorLoc = GLES30.glGetUniformLocation(program, "uFogColor")
        uAlphaLoc = GLES30.glGetUniformLocation(program, "uAlpha")
        uUnlitLoc = GLES30.glGetUniformLocation(program, "uUnlit")

        shadowMesh = uploadMesh(GlMeshBuilder.buildShadowDisc())
        ringMesh = uploadMesh(GlMeshBuilder.buildRingMesh())
        orbMesh = uploadMesh(GlMeshBuilder.buildOrbMesh())
        bladeMesh = uploadMesh(GlMeshBuilder.buildSpinBladeMesh())
        chestMesh = uploadMesh(GlMeshBuilder.buildChestMesh())

        builtBiomeId = -1
        builtHeroId = ""
        builtWeaponId = ""
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 1.0f, 110f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        engine.step(dt)

        val projectedBars = ArrayList<ProjectedBar>(24)
        val projectedPopups = ArrayList<ProjectedPopup>(24)

        synchronized(engine.stateLock) {
            ensureDynamicMeshes()

            val fog = engine.currentBiome.fogColor
            GLES30.glClearColor(fog[0], fog[1], fog[2], 1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUseProgram(program)
            GLES30.glUniform3f(uFogColorLoc, fog[0], fog[1], fog[2])

            // Smooth isometric 3rd-person follow camera
            val smooth = (dt * 7.5f).coerceAtMost(1f)
            camX += (engine.playerX - camX) * smooth
            camZ += (engine.playerZ - camZ) * smooth
            val shakeX = if (engine.cameraShake > 0f) (sin(now * 0.00008f).toFloat() * engine.cameraShake * 0.5f) else 0f
            val shakeZ = if (engine.cameraShake > 0f) (cos(now * 0.00009f).toFloat() * engine.cameraShake * 0.5f) else 0f

            Matrix.setLookAtM(
                viewMatrix, 0,
                camX + shakeX, 16.5f, camZ + 11.8f + shakeZ,
                camX, 0.6f, camZ - 0.5f,
                0f, 1f, 0f
            )
            Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)

            // 1. Ground & Cliffs
            groundMesh?.let {
                Matrix.setIdentityM(modelMatrix, 0)
                drawMesh(it, 1f, 1f, 1f, 0f, 1f, unlit = false)
            }

            // 2. Ground shadows + Telegraphs + Shockwaves
            GLES30.glDepthMask(false)
            shadowMesh?.let { sh ->
                drawTransform(sh, engine.playerX, 0.02f, engine.playerZ, 0f, 0.95f, 1f, 0.95f, 1f, 1f, 1f, 0f, 0.42f, unlit = true)
                for (obs in engine.obstacles) {
                    drawTransform(sh, obs.x + 0.35f, 0.02f, obs.z + 0.35f, 0f, obs.radius * 1.15f, 1f, obs.radius * 1.15f, 1f, 1f, 1f, 0f, 0.35f, unlit = true)
                }
                for (e in engine.enemies) {
                    drawTransform(sh, e.x + 0.15f, 0.02f, e.z + 0.15f, 0f, e.radius * 1.1f, 1f, e.radius * 1.1f, 1f, 1f, 1f, 0f, 0.38f, unlit = true)
                }
            }

            ringMesh?.let { ring ->
                // Repulsor aura indicator
                if ((engine.skillLevels["repulsor_field"] ?: 0) > 0 || engine.skillLevels.containsKey("evo_astral_fortress")) {
                    val auraRad = if (engine.skillLevels.containsKey("evo_astral_fortress")) 4.8f else 3.4f
                    drawTransform(ring, engine.playerX, 0.04f, engine.playerZ, 0f, auraRad, 1f, auraRad, 0.22f, 0.92f, 0.78f, 0f, 0.32f, unlit = true)
                }
                // Shield indicator ring
                if (engine.playerShield > 1f) {
                    drawTransform(ring, engine.playerX, 0.08f, engine.playerZ, 0f, 1.35f, 1f, 1.35f, 0.30f, 0.82f, 1f, 0f, 0.68f, unlit = true)
                }
                // Boss attack telegraphs
                for (e in engine.enemies) {
                    if (e.telegraphTimer > 0f && e.telegraphRadius > 0.1f) {
                        val pulse = 0.45f + 0.35f * sin(e.telegraphTimer * 18f)
                        drawTransform(ring, e.telegraphX, 0.06f, e.telegraphZ, 0f, e.telegraphRadius, 1f, e.telegraphRadius, 1f, 0.20f, 0.22f, 0f, pulse, unlit = true)
                    }
                }
                // Shockwaves
                for (s in engine.shockwaves) {
                    val alpha = (s.life / s.maxLife).coerceIn(0f, 1f) * 0.78f
                    drawTransform(ring, s.x, 0.09f, s.z, 0f, s.currentRadius, 1f, s.currentRadius, s.r, s.g, s.b, 0f, alpha, unlit = true)
                }
                // Arena event halos
                for (ev in engine.events) {
                    drawTransform(ring, ev.x, 0.06f, ev.z, 0f, ev.radius, 1f, ev.radius, 1f, 0.80f, 0.22f, 0f, 0.72f, unlit = true)
                }
            }
            GLES30.glDepthMask(true)

            // 3. Biome Obstacles / Props
            for (obs in engine.obstacles) {
                val mesh = propMeshes[obs.style] ?: continue
                val scale = obs.radius * 0.92f
                drawTransform(mesh, obs.x, 0f, obs.z, (obs.x * 13f) % 360f, scale, obs.height * 0.55f, scale, 1f, 1f, 1f, 0f, 1f, unlit = false)
            }

            // 4. Arena Events (Relic Chest / Shrine)
            chestMesh?.let { ch ->
                for (ev in engine.events) {
                    val rot = ev.remainingSeconds * 45f
                    drawTransform(ch, ev.x, 0f, ev.z, rot, 1.1f, 1.1f, 1.1f, 1f, 1f, 1f, 0.12f, 1f, unlit = false)
                }
            }

            // 5. Pickups (XP Gems, Gold Coins, Health Orbs)
            orbMesh?.let { orb ->
                for (pk in engine.pickups) {
                    val y = 0.42f + sin(pk.bobPhase) * 0.14f
                    val (r, g, b, sc) = when (pk.kind) {
                        PickupKind.XP_GEM -> floatArrayOf(0.16f, 0.94f, 0.64f, 0.52f)
                        PickupKind.GOLD_COIN -> floatArrayOf(1f, 0.78f, 0.18f, 0.50f)
                        PickupKind.HEALTH_ORB -> floatArrayOf(1f, 0.30f, 0.42f, 0.62f)
                        PickupKind.RELIC_CHEST -> floatArrayOf(0.75f, 0.48f, 1f, 0.75f)
                    }
                    drawTransform(orb, pk.x, y, pk.z, pk.bobPhase * 55f, sc, sc, sc, r, g, b, 0.25f, 1f, unlit = true)
                }
            }

            // 6. Hero 3D Model
            heroMesh?.let { hero ->
                val bobY = kotlin.math.abs(sin(engine.playerWalkCycle)) * 0.14f
                val facingDeg = Math.toDegrees(engine.playerFacing.toDouble()).toFloat() +
                    (engine.playerAttackSwing * 35f)
                drawTransform(hero, engine.playerX, bobY, engine.playerZ, facingDeg, 1.05f, 1.05f, 1.05f, 1f, 1f, 1f, engine.playerHitFlash, 1f, unlit = false)
            }

            // Project Hero HP bar
            projectToScreen(engine.playerX, 2.75f, engine.playerZ)?.let { (sx, sy) ->
                projectedBars.add(
                    ProjectedBar(
                        id = 0,
                        screenX = sx,
                        screenY = sy,
                        hpFraction = (engine.playerHp / engine.playerMaxHp).coerceIn(0f, 1f),
                        hpText = formatCompactNumber(engine.playerHp),
                        isHero = true,
                        isElite = false,
                        shieldFraction = if (engine.playerMaxHp > 0f) (engine.playerShield / engine.playerMaxHp).coerceIn(0f, 1f) else 0f
                    )
                )
            }

            // 7. Orbital Blades 3D VFX
            val orbitalLv = engine.skillLevels["orbital_blades"] ?: 0
            val hasVortex = engine.skillLevels.containsKey("evo_jade_vortex")
            if (orbitalLv > 0 || hasVortex) {
                bladeMesh?.let { bm ->
                    val count = if (hasVortex) 6 else (2 + orbitalLv)
                    val orbitRad = (if (hasVortex) 4.1f else 2.8f) * (1f + (engine.skillLevels["mod_reach"] ?: 0) * 0.22f)
                    val bladeScale = if (hasVortex) 1.45f else 1.0f
                    for (i in 0 until count) {
                        val a = engine.orbitalAngle + i * (2f * PI.toFloat() / count)
                        val bx = engine.playerX + cos(a) * orbitRad
                        val bz = engine.playerZ + sin(a) * orbitRad
                        drawTransform(bm, bx, 0.95f, bz, -Math.toDegrees(a.toDouble()).toFloat(), bladeScale, bladeScale, bladeScale, 0.2f, 1f, 0.72f, 0.3f, 1f, unlit = true)
                    }
                }
            }

            // 8. Enemies & Boss + Projected HP Bars
            for (e in engine.enemies) {
                val mesh = enemyMeshes[e.kind] ?: continue
                val hopY = kotlin.math.abs(sin(e.animPhase)) * (if (e.kind == EnemyKind.BOSS) 0.16f else 0.10f)
                val deg = Math.toDegrees(e.facingAngle.toDouble()).toFloat()
                drawTransform(mesh, e.x, hopY, e.z, deg, 1f, 1f, 1f, 1f, 1f, 1f, e.hitFlash, 1f, unlit = false)

                if (e.kind != EnemyKind.BOSS && projectedBars.size < 16) {
                    val barY = if (e.kind == EnemyKind.ELITE) 2.5f else 1.85f
                    projectToScreen(e.x, barY, e.z)?.let { (sx, sy) ->
                        if (sx in 0.04f..0.96f && sy in 0.14f..0.88f) {
                            projectedBars.add(
                                ProjectedBar(
                                    id = e.id,
                                    screenX = sx,
                                    screenY = sy,
                                    hpFraction = (e.hp / e.maxHp).coerceIn(0f, 1f),
                                    hpText = formatCompactNumber(e.hp),
                                    isHero = false,
                                    isElite = e.kind == EnemyKind.ELITE,
                                    lootBonusText = if (e.kind == EnemyKind.ELITE) "+1" else null
                                )
                            )
                        }
                    }
                }
            }

            // 9. Projectiles, Lightning & Particles
            orbMesh?.let { orb ->
                for (p in engine.projectiles) {
                    val sc = if (p.style == 2) 1.35f else if (p.isEnemy) 0.72f else 0.62f
                    val mesh = if (p.style == 1 || p.style == 2) (bladeMesh ?: orb) else orb
                    val deg = Math.toDegrees(atan2(p.vx, p.vz).toDouble()).toFloat()
                    drawTransform(mesh, p.x, p.y, p.z, deg, sc, sc, sc, p.colorR, p.colorG, p.colorB, 0.35f, 1f, unlit = true)
                }
                for (lb in engine.lightningBeams) {
                    val mx = (lb.x1 + lb.x2) * 0.5f
                    val mz = (lb.z1 + lb.z2) * 0.5f
                    val len = hypot(lb.x2 - lb.x1, lb.z2 - lb.z1)
                    val deg = Math.toDegrees(atan2(lb.x2 - lb.x1, lb.z2 - lb.z1).toDouble()).toFloat()
                    drawTransform(orb, mx, 1.1f, mz, deg, 0.22f, 0.22f, len * 1.15f, 0.65f, 0.52f, 1f, 0.6f, (lb.life / lb.maxLife).coerceIn(0f, 1f), unlit = true)
                }
                for (pt in engine.particles) {
                    val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                    drawTransform(orb, pt.x, pt.y, pt.z, 0f, pt.scale, pt.scale, pt.scale, pt.r, pt.g, pt.b, 0.4f, a, unlit = true)
                }
            }

            // 10. Project Floating Damage / Loot Popups
            for (pop in engine.popups) {
                projectToScreen(pop.worldX, pop.worldY, pop.worldZ)?.let { (sx, sy) ->
                    if (sx in 0.02f..0.98f && sy in 0.08f..0.92f) {
                        projectedPopups.add(
                            ProjectedPopup(
                                id = pop.id,
                                screenX = sx,
                                screenY = sy,
                                text = pop.text,
                                isCrit = pop.isCrit,
                                isHeal = pop.isHeal,
                                isLoot = pop.isLoot,
                                alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                            )
                        )
                    }
                }
            }
        }

        engine.latestProjectedBars = projectedBars
        engine.latestProjectedPopups = projectedPopups

        hudPushAccum += dt
        if (hudPushAccum >= 0.032f) {
            hudPushAccum = 0f
            onFrameHudTick()
        }
    }

    private fun ensureDynamicMeshes() {
        val biome = engine.currentBiome
        if (builtBiomeId != biome.id) {
            builtBiomeId = biome.id
            deleteMesh(groundMesh)
            groundMesh = uploadMesh(
                GlMeshBuilder.buildGroundPlane(
                    gridHalf = 12,
                    tileSize = 2.0f,
                    cA = biome.groundColorA,
                    cB = biome.groundColorB,
                    cliff = biome.cliffColor
                )
            )
            propMeshes.values.forEach { deleteMesh(it) }
            propMeshes.clear()
            for (style in 0..2) {
                propMeshes[style] = uploadMesh(GlMeshBuilder.buildPropMesh(style, biome.propColorA, biome.propColorB))
            }
            enemyMeshes.values.forEach { deleteMesh(it) }
            enemyMeshes.clear()
            for (kind in EnemyKind.entries) {
                val tint = if (kind == EnemyKind.BOSS) biome.bossTint else biome.enemyTint
                enemyMeshes[kind] = uploadMesh(GlMeshBuilder.buildEnemyMesh(kind, tint))
            }
        }
        val hero = engine.currentHero
        val weapon = engine.currentWeapon
        if (builtHeroId != hero.id || builtWeaponId != weapon.id) {
            builtHeroId = hero.id
            builtWeaponId = weapon.id
            deleteMesh(heroMesh)
            heroMesh = uploadMesh(GlMeshBuilder.buildHeroMesh(hero.bodyColor, hero.veinColor, weapon.bladeColor))
        }
    }

    private fun drawTransform(
        mesh: GpuMesh,
        tx: Float, ty: Float, tz: Float,
        rotYDeg: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        flash: Float,
        alpha: Float,
        unlit: Boolean
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMesh(mesh, r, g, b, flash, alpha, unlit)
    }

    private fun drawMesh(
        mesh: GpuMesh,
        r: Float, g: Float, b: Float,
        flash: Float,
        alpha: Float,
        unlit: Boolean
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(uTintLoc, r, g, b)
        GLES30.glUniform1f(uFlashLoc, flash)
        GLES30.glUniform1f(uAlphaLoc, alpha)
        GLES30.glUniform1f(uUnlitLoc, if (unlit) 1f else 0f)

        val stride = GlMeshBuilder.FLOATS_PER_VERTEX * 4
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mesh.vboId)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 24)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private fun projectToScreen(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
        worldVec[0] = wx; worldVec[1] = wy; worldVec[2] = wz; worldVec[3] = 1f
        Matrix.multiplyMV(clipVec, 0, viewProjMatrix, 0, worldVec, 0)
        val w = clipVec[3]
        if (w <= 0.1f) return null
        val ndcX = clipVec[0] / w
        val ndcY = clipVec[1] / w
        val sx = (ndcX + 1f) * 0.5f
        val sy = (1f - ndcY) * 0.5f
        return sx to sy
    }

    private fun uploadMesh(vertices: FloatArray): GpuMesh {
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        val vbo = ids[0]
        val buf = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(vertices)
        buf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        return GpuMesh(vbo, vertices.size / GlMeshBuilder.FLOATS_PER_VERTEX)
    }

    private fun deleteMesh(mesh: GpuMesh?) {
        if (mesh != null) {
            GLES30.glDeleteBuffers(1, intArrayOf(mesh.vboId), 0)
        }
    }

    private fun buildProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec3 aColor;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            out vec3 vNormal;
            out vec3 vColor;
            out float vDist;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                gl_Position = uMvp * vec4(aPos, 1.0);
                vNormal = mat3(uModel) * aNormal;
                vColor = aColor;
                vDist = gl_Position.w;
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision mediump float;
            in vec3 vNormal;
            in vec3 vColor;
            in float vDist;
            uniform vec3 uTint;
            uniform float uFlash;
            uniform vec3 uFogColor;
            uniform float uAlpha;
            uniform float uUnlit;
            out vec4 fragColor;
            void main() {
                vec3 baseCol = vColor * uTint;
                vec3 n = normalize(vNormal);
                vec3 sunDir = normalize(vec3(0.45, 0.85, 0.35));
                float diff = max(dot(n, sunDir), 0.0);
                float hemi = n.y * 0.5 + 0.5;
                vec3 lit = baseCol * (0.44 + 0.20 * hemi + 0.56 * diff);
                vec3 color = mix(lit, baseCol, uUnlit);
                color = mix(color, vec3(1.0, 0.96, 0.88), clamp(uFlash, 0.0, 1.0));
                float fogFactor = clamp((vDist - 24.0) / 38.0, 0.0, 0.65);
                color = mix(color, uFogColor, fogFactor);
                fragColor = vec4(color, uAlpha);
            }
        """
    }
}
