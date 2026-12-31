package io.github.dhritishkalita.digit.gl

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import io.github.dhritishkalita.digit.data.DigitMaterial
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

/**
 * Digit.'s 100% original fullscreen OpenGL ES 3.0 PBR + procedural shader renderer.
 * Zero external image textures required — every studio reflection, aurora ribbon,
 * cyanotype grid, magma vein, ink crosshatch, and oilslick rainbow is synthesized in GLSL.
 */
class Digit3DRenderer(
    context: Context,
    initialMaterial: DigitMaterial
) : GLSurfaceView.Renderer {

    private val meshLoader = MeshLoader(context.applicationContext)
    private val density = context.resources.displayMetrics.density.coerceIn(1f, 4f)

    @Volatile private var requestedMaterial: DigitMaterial = initialMaterial
    private var activeMaterial: DigitMaterial = initialMaterial

    @Volatile private var displayText: String = "0"
    @Volatile private var highlighted: Boolean = false
    @Volatile private var tiltX: Float = 0f
    @Volatile private var tiltY: Float = 0f
    @Volatile private var tiltEnabled: Boolean = true

    @Volatile private var heroLeftPx: Int = 0
    @Volatile private var heroTopPx: Int = 0
    @Volatile private var heroWidthPx: Int = 0
    @Volatile private var heroHeightPx: Int = 0

    @Volatile var spinYaw: Float = 0f
    @Volatile var spinPitch: Float = 0f
    @Volatile var spinVelYaw: Float = 0f
    @Volatile var spinVelPitch: Float = 0f
    @Volatile var isDragging: Boolean = false

    private var bounceImpulse = 0f
    private var shakeTime = 0f
    private var swapTime = 1f
    private var entranceTime = 0f
    private var startNs = System.nanoTime()
    private var lastNs = System.nanoTime()

    private var viewportW = 1
    private var viewportH = 1

    private var glyphProg = 0
    private var bgProg = 0
    private var edgeProg = 0
    private var particleProg = 0
    private var shadowBlurProg = 0
    private var shadowCompProg = 0
    private var quadVao = 0
    private var quadVbo = 0
    private var particleVao = 0
    private var particleVbo = 0
    private var shadowFboA = 0
    private var shadowTexA = 0
    private var shadowFboB = 0
    private var shadowTexB = 0
    private var shadowReady = false
    private val shadowRes = 512
    private val shadowProj = FloatArray(16)
    private val shadowVp = FloatArray(16)

    private val glyphs = HashMap<String, LoadedMesh>()

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val shadowModel = FloatArray(16)
    private val shadowMvp = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private val vp = FloatArray(16)

    // Uniform locations
    private var uMvp = 0; private var uModel = 0; private var uTime = 0; private var uMode = 0
    private var uHighlight = 0; private var uBaseColor = 0; private var uHiColor = 0
    private var uLightDir = 0; private var uCamPos = 0; private var uRoughness = 0
    private var uMetalness = 0; private var uGlyphIndex = 0
    private var uBgMode = 0; private var uBgTime = 0; private var uBgColor = 0
    private var uBgTilt = 0; private var uBgCenter = 0
    private var uEdgeMvp = 0; private var uEdgeColor = 0
    private var uPartMvp = 0; private var uPartPointScale = 0
    private var uBlurTex = 0; private var uBlurDir = 0
    private var uCompTex = 0; private var uCompColor = 0; private var uCompStrength = 0

    private class Spark {
        var x = 0f; var y = 0f; var z = 0f
        var vx = 0f; var vy = 0f; var vz = 0f
        var life = 0f; var maxLife = 1f
        var r = 1f; var g = 1f; var b = 1f
    }

    private val sparks = Array(64) { Spark() }
    private val sparkFloats = FloatArray(64 * 7)
    private val sparkBuf: FloatBuffer = ByteBuffer.allocateDirect(sparkFloats.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    fun setMaterial(material: DigitMaterial) { requestedMaterial = material }
    fun setDisplayText(text: String, isResult: Boolean) { displayText = text.ifEmpty { "0" }; highlighted = isResult }
    fun setTilt(x: Float, y: Float, enabled: Boolean) { tiltX = x; tiltY = y; tiltEnabled = enabled }

    fun setHeroBounds(leftPx: Int, topPx: Int, widthPx: Int, heightPx: Int) {
        heroLeftPx = leftPx.coerceAtLeast(0)
        heroTopPx = topPx.coerceAtLeast(0)
        heroWidthPx = widthPx.coerceAtLeast(0)
        heroHeightPx = heightPx.coerceAtLeast(0)
    }

    fun isInsideHero(x: Float, y: Float): Boolean {
        if (heroWidthPx <= 32 || heroHeightPx <= 32) return true
        return x >= heroLeftPx && x <= (heroLeftPx + heroWidthPx) &&
            y >= heroTopPx && y <= (heroTopPx + heroHeightPx)
    }

    fun triggerBounce(amount: Float = 0.22f) { bounceImpulse = max(bounceImpulse, amount) }
    fun triggerShake() { shakeTime = 0.38f }

    fun triggerEqualsBurst() {
        bounceImpulse = max(bounceImpulse, 0.34f)
        val a = activeMaterial.equalsColor
        val b = activeMaterial.operatorColor
        for (s in sparks) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 2.8f + Random.nextFloat() * 5.6f
            s.x = (Random.nextFloat() - 0.5f) * 2.4f
            s.y = (Random.nextFloat() - 0.5f) * 1.1f
            s.z = 0.65f + Random.nextFloat() * 0.7f
            s.vx = cos(ang) * spd
            s.vy = sin(ang) * spd * 0.9f + 1.4f
            s.vz = (Random.nextFloat() - 0.25f) * 4.5f
            s.maxLife = 0.52f + Random.nextFloat() * 0.44f
            s.life = s.maxLife
            val c = if (Random.nextBoolean()) a else b
            s.r = c.red; s.g = c.green; s.b = c.blue
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        glyphProg = link(GLYPH_VERT, GLYPH_FRAG)
        bgProg = link(BG_VERT, BG_FRAG)
        edgeProg = link(EDGE_VERT, EDGE_FRAG)
        particleProg = link(PART_VERT, PART_FRAG)
        shadowBlurProg = link(SHADOW_QUAD_VERT, SHADOW_BLUR_FRAG)
        shadowCompProg = link(SHADOW_QUAD_VERT, SHADOW_COMP_FRAG)

        uMvp = GLES30.glGetUniformLocation(glyphProg, "uMvp")
        uModel = GLES30.glGetUniformLocation(glyphProg, "uModel")
        uTime = GLES30.glGetUniformLocation(glyphProg, "uTime")
        uMode = GLES30.glGetUniformLocation(glyphProg, "uMode")
        uHighlight = GLES30.glGetUniformLocation(glyphProg, "uHighlight")
        uBaseColor = GLES30.glGetUniformLocation(glyphProg, "uBaseColor")
        uHiColor = GLES30.glGetUniformLocation(glyphProg, "uHiColor")
        uLightDir = GLES30.glGetUniformLocation(glyphProg, "uLightDir")
        uCamPos = GLES30.glGetUniformLocation(glyphProg, "uCamPos")
        uRoughness = GLES30.glGetUniformLocation(glyphProg, "uRoughness")
        uMetalness = GLES30.glGetUniformLocation(glyphProg, "uMetalness")
        uGlyphIndex = GLES30.glGetUniformLocation(glyphProg, "uGlyphIndex")

        uBgMode = GLES30.glGetUniformLocation(bgProg, "uMode")
        uBgTime = GLES30.glGetUniformLocation(bgProg, "uTime")
        uBgColor = GLES30.glGetUniformLocation(bgProg, "uBgColor")
        uBgTilt = GLES30.glGetUniformLocation(bgProg, "uTilt")
        uBgCenter = GLES30.glGetUniformLocation(bgProg, "uCenter")

        uEdgeMvp = GLES30.glGetUniformLocation(edgeProg, "uMvp")
        uEdgeColor = GLES30.glGetUniformLocation(edgeProg, "uColor")

        uPartMvp = GLES30.glGetUniformLocation(particleProg, "uMvp")
        uPartPointScale = GLES30.glGetUniformLocation(particleProg, "uPointScale")

        uBlurTex = GLES30.glGetUniformLocation(shadowBlurProg, "uTex")
        uBlurDir = GLES30.glGetUniformLocation(shadowBlurProg, "uDir")
        uCompTex = GLES30.glGetUniformLocation(shadowCompProg, "uTex")
        uCompColor = GLES30.glGetUniformLocation(shadowCompProg, "uColor")
        uCompStrength = GLES30.glGetUniformLocation(shadowCompProg, "uStrength")

        initQuad()
        initParticles()
        initShadowFbos()

        glyphs.clear()
        val keys = listOf(
            "0", "1", "2", "3", "4", "5", "6", "7", "8", "9",
            "plus", "minus", "mul", "div", "period", "comma", "percent",
            "lparen", "rparen", "equals", "colon", "bang",
            "E", "T", "O", "B", "I", "G", "R", "S"
        )
        for (k in keys) {
            meshLoader.loadGlyph("glyph-$k")?.let { glyphs[k] = it }
        }
        activeMaterial = requestedMaterial
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportW, viewportH)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastNs = now
        val elapsed = ((now - startNs) / 1_000_000_000.0).toFloat()

        val desired = requestedMaterial
        if (desired.id != activeMaterial.id) {
            activeMaterial = desired
            swapTime = 0f
        }
        swapTime = (swapTime + dt * 2.2f).coerceAtMost(1f)
        entranceTime = (entranceTime + dt * 2.4f).coerceAtMost(1f)

        if (!isDragging) {
            spinYaw += spinVelYaw * dt
            spinPitch += spinVelPitch * dt
            val damp = exp(-4.8f * dt)
            spinVelYaw *= damp
            spinVelPitch *= damp
            spinYaw -= spinYaw * (dt * 2.4f)
            spinPitch -= spinPitch * (dt * 2.4f)
            if (abs(spinYaw) < 0.05f && abs(spinVelYaw) < 0.2f) spinYaw = 0f
            if (abs(spinPitch) < 0.05f && abs(spinVelPitch) < 0.2f) spinPitch = 0f
        }

        bounceImpulse = (bounceImpulse - dt * 1.5f).coerceAtLeast(0f)
        shakeTime = (shakeTime - dt).coerceAtLeast(0f)

        val bg = activeMaterial.bgFloat
        GLES30.glViewport(0, 0, viewportW, viewportH)
        GLES30.glClearColor(bg[0], bg[1], bg[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val hLeft = if (heroWidthPx > 32) heroLeftPx.coerceIn(0, viewportW - 1) else 0
        val hTop = if (heroHeightPx > 32) heroTopPx.coerceIn(0, viewportH - 1) else (viewportH * 0.14f).toInt()
        val hWidth = if (heroWidthPx > 32) heroWidthPx.coerceIn(1, viewportW - hLeft) else viewportW
        val hHeight = if (heroHeightPx > 32) heroHeightPx.coerceIn(1, viewportH - hTop) else (viewportH * 0.52f).toInt()
        val hBottom = (viewportH - (hTop + hHeight)).coerceAtLeast(0)
        val cUvX = (hLeft + hWidth * 0.5f) / viewportW.toFloat()
        val cUvY = (hTop + hHeight * 0.5f) / viewportH.toFloat()

        val mode = activeMaterial.shaderMode
        drawBackdrop(mode, elapsed, bg, cUvX, cUvY)

        GLES30.glViewport(hLeft, hBottom, hWidth, hHeight)
        val aspect = hWidth.toFloat() / hHeight.toFloat()
        val fov = 56f
        Matrix.perspectiveM(proj, 0, fov, aspect, 0.5f, 60f)

        val shakeX = if (shakeTime > 0f) sin(elapsed * 68f) * shakeTime * 0.6f else 0f
        val shakeY = if (shakeTime > 0f) cos(elapsed * 55f) * shakeTime * 0.35f else 0f
        val camZ = 11.4f
        Matrix.setLookAtM(view, 0, shakeX, shakeY, camZ, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        val effTx = if (tiltEnabled) tiltX.coerceIn(-1f, 1f) else 0f
        val effTy = if (tiltEnabled) tiltY.coerceIn(-1f, 1f) else 0f
        val lx = sin(elapsed * 0.72f) * 0.52f + effTx * 0.45f
        val ly = 0.58f + cos(elapsed * 0.52f) * 0.16f + effTy * 0.25f
        val ll = sqrt(lx * lx + ly * ly + 0.92f * 0.92f)

        val eScale = 0.88f + 0.12f * easeOutBack(entranceTime)
        val sScale = 0.90f + 0.10f * easeOutBack(swapTime)
        val bScale = 1f + sin(bounceImpulse * PI.toFloat() * 2.2f) * bounceImpulse * 0.14f
        val yawOffset = (1f - swapTime) * (1f - swapTime) * 30f + (1f - entranceTime) * (1f - entranceTime) * 14f

        val text = sanitize(displayText)
        val gap = 0.28f
        var totalW = 0f
        var maxYAbs = 4.1f
        val widths = FloatArray(text.length)
        val visible = BooleanArray(text.length)
        for (i in text.indices) {
            val ch = text[i]
            val m = if (ch == ' ') null else glyphFor(ch)
            val isVis = ch == ' ' || m != null
            visible[i] = isVis
            val w = when {
                ch == ' ' -> 1.2f
                m != null -> {
                    maxYAbs = max(maxYAbs, max(abs(m.minY), abs(m.maxY)))
                    m.width
                }
                else -> 0f
            }
            widths[i] = w
            if (isVis) totalW += w
        }
        val visCount = visible.count { it }
        if (visCount > 1) totalW += gap * (visCount - 1)

        val halfW = camZ * tan(Math.toRadians((fov * 0.5f).toDouble())).toFloat() * aspect
        val halfH = camZ * tan(Math.toRadians((fov * 0.5f).toDouble())).toFloat()
        val fitW = if (totalW > 0.01f) (halfW * 1.46f) / totalW else 1f
        val fitH = (halfH * 0.72f) / maxYAbs
        val fit = minOf(fitW, fitH, 1.15f) * eScale * sScale * bScale

        val yaw = spinYaw + yawOffset + effTx * 13f
        val pitch = spinPitch - effTy * 9f

        val base = activeMaterial.baseRgb
        val hi = activeMaterial.highlightRgb

        GLES30.glUseProgram(glyphProg)
        GLES30.glUniform1f(uTime, elapsed)
        GLES30.glUniform1i(uMode, mode)
        GLES30.glUniform1f(uHighlight, if (highlighted) 1f else 0f)
        GLES30.glUniform3f(uBaseColor, base[0], base[1], base[2])
        GLES30.glUniform3f(uHiColor, hi[0], hi[1], hi[2])
        GLES30.glUniform3f(uLightDir, lx / ll, ly / ll, 0.92f / ll)
        GLES30.glUniform3f(uCamPos, shakeX, shakeY, camZ)
        GLES30.glUniform1f(uRoughness, activeMaterial.roughness)
        GLES30.glUniform1f(uMetalness, activeMaterial.metalness)

        val isWire = mode == 10 || mode == 16
        val drawStudioShadow = shadowReady && activeMaterial.isLightBackdrop && mode !in setOf(8, 10, 16)
        if (drawStudioShadow) {
            renderBlurredStudioShadow(
                text, visible, widths, totalW, gap, elapsed, fit, yaw, pitch,
                hLeft, hBottom, hWidth, hHeight, mode, fov, camZ, shakeX, shakeY
            )
        }

        var cursorX = -totalW * 0.5f
        for (i in text.indices) {
            if (!visible[i]) continue
            val ch = text[i]
            val w = widths[i]
            val cx = cursorX + w * 0.5f
            cursorX += w + gap
            val mesh = glyphFor(ch) ?: continue

            val waveY = sin(elapsed * 1.15f + i * 0.42f) * 0.06f
            Matrix.setIdentityM(model, 0)
            Matrix.rotateM(model, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, pitch, 1f, 0f, 0f)
            Matrix.scaleM(model, 0, fit, fit, fit)
            Matrix.translateM(model, 0, cx, waveY, 0f)
            Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)

            if (isWire) {
                GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL)
                GLES30.glPolygonOffset(1.4f, 1.4f)
            }

            GLES30.glUseProgram(glyphProg)
            GLES30.glUniform1f(uGlyphIndex, i.toFloat())
            GLES30.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
            GLES30.glUniformMatrix4fv(uModel, 1, false, model, 0)
            GLES30.glBindVertexArray(mesh.vao)
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, mesh.indexCount, GLES30.GL_UNSIGNED_INT, 0)
            GLES30.glBindVertexArray(0)

            if (isWire && mesh.edgeVao != 0 && mesh.edgeCount > 0) {
                GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL)
                GLES30.glUseProgram(edgeProg)
                GLES30.glUniformMatrix4fv(uEdgeMvp, 1, false, mvp, 0)
                if (mode == 16) GLES30.glUniform4f(uEdgeColor, 0.72f, 0.93f, 1.0f, 0.95f)
                else if (highlighted) GLES30.glUniform4f(uEdgeColor, 1f, 1f, 1f, 0.98f)
                else GLES30.glUniform4f(uEdgeColor, 0.76f, 0.80f, 0.88f, 0.90f)
                GLES30.glLineWidth(2.0f)
                GLES30.glBindVertexArray(mesh.edgeVao)
                GLES30.glDrawElements(GLES30.GL_LINES, mesh.edgeCount, GLES30.GL_UNSIGNED_INT, 0)
                GLES30.glBindVertexArray(0)
            }
        }

        drawSparks(dt)
    }

    private fun renderBlurredStudioShadow(
        text: String,
        visible: BooleanArray,
        widths: FloatArray,
        totalW: Float,
        gap: Float,
        elapsed: Float,
        fit: Float,
        yaw: Float,
        pitch: Float,
        hLeft: Int,
        hBottom: Int,
        hWidth: Int,
        hHeight: Int,
        mode: Int,
        fov: Float,
        camZ: Float,
        shakeX: Float,
        shakeY: Float
    ) {
        // Compute a generous FULL-SCREEN padded perspective frustum so the shadow NEVER clips at hero edges!
        val fullAspect = viewportW.toFloat() / viewportH.toFloat()
        val halfHFull = camZ * tan(Math.toRadians((fov * 0.5f).toDouble())).toFloat()
        val heroCenterX = hLeft + hWidth * 0.5f
        val heroCenterY = hBottom + hHeight * 0.5f
        val heroScale = hHeight.toFloat() / viewportH.toFloat()
        // Map hero's world-space height directly into full-screen NDC without any box scissor!
        val effHalfH = halfHFull / heroScale.coerceAtLeast(0.1f)
        val effHalfW = effHalfH * fullAspect
        val offsetYWorld = ((viewportH * 0.5f) - heroCenterY) / viewportH.toFloat() * 2f * effHalfH
        val offsetXWorld = ((viewportW * 0.5f) - heroCenterX) / viewportW.toFloat() * 2f * effHalfW
        val near = 0.5f
        val nScale = near / camZ
        Matrix.frustumM(
            shadowProj, 0,
            (-effHalfW + offsetXWorld) * nScale,
            (effHalfW + offsetXWorld) * nScale,
            (-effHalfH + offsetYWorld) * nScale,
            (effHalfH + offsetYWorld) * nScale,
            near, 60f
        )
        Matrix.multiplyMM(shadowVp, 0, shadowProj, 0, view, 0)

        // 1. Stamp crisp glyph silhouette across the FULL padded screen space (zero border clipping!)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFboA)
        GLES30.glViewport(0, 0, shadowRes, shadowRes)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(edgeProg)
        GLES30.glUniform4f(uEdgeColor, 1f, 1f, 1f, 1f)
        var sCursorX = -totalW * 0.5f
        for (i in text.indices) {
            if (!visible[i]) continue
            val ch = text[i]
            val w = widths[i]
            val cx = sCursorX + w * 0.5f
            sCursorX += w + gap
            val mesh = glyphFor(ch) ?: continue
            val waveY = sin(elapsed * 1.15f + i * 0.42f) * 0.06f
            Matrix.setIdentityM(shadowModel, 0)
            Matrix.rotateM(shadowModel, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(shadowModel, 0, pitch, 1f, 0f, 0f)
            Matrix.scaleM(shadowModel, 0, fit, fit, fit)
            Matrix.translateM(shadowModel, 0, cx, waveY, 0f)
            Matrix.multiplyMM(shadowMvp, 0, shadowVp, 0, shadowModel, 0)
            GLES30.glUniformMatrix4fv(uEdgeMvp, 1, false, shadowMvp, 0)
            GLES30.glBindVertexArray(mesh.vao)
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, mesh.indexCount, GLES30.GL_UNSIGNED_INT, 0)
            GLES30.glBindVertexArray(0)
        }

        // 2. Single crisp tight separable Gaussian blur (keeps shadow sculpted, NOT muddy soot!)
        val step = 1.55f / shadowRes.toFloat()
        GLES30.glUseProgram(shadowBlurProg)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glUniform1i(uBlurTex, 0)
        GLES30.glBindVertexArray(quadVao)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFboB)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTexA)
        GLES30.glUniform2f(uBlurDir, step, 0f)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFboA)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTexB)
        GLES30.glUniform2f(uBlurDir, 0f, step * fullAspect)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        // 3. Composite seamlessly over the FULL viewport (ZERO hard horizontal/rectangular seam!)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        val (sr, sg, sb, strength) = when (mode) {
            1 -> floatArrayOf(0.46f, 0.21f, 0.01f, 0.68f)   // Solar Amber: warm sculpted umber
            6 -> floatArrayOf(0.38f, 0.30f, 0.16f, 0.38f)   // Bullion: warm linen champagne
            7 -> floatArrayOf(0.14f, 0.25f, 0.15f, 0.40f)   // Canopy: soft sage-forest
            13 -> floatArrayOf(0.24f, 0.28f, 0.50f, 0.32f)  // Prism: cool indigo mist
            4 -> floatArrayOf(0.14f, 0.14f, 0.16f, 0.28f)   // Crosshatch: pencil graphite
            else -> floatArrayOf(0.12f, 0.12f, 0.16f, 0.32f)
        }
        GLES30.glUseProgram(shadowCompProg)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTexA)
        GLES30.glUniform1i(uCompTex, 0)
        GLES30.glUniform3f(uCompColor, sr, sg, sb)
        GLES30.glUniform1f(uCompStrength, strength)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)

        // Restore hero viewport for crisp 3D glyph rendering
        GLES30.glViewport(hLeft, hBottom, hWidth, hHeight)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun initShadowFbos() {
        val fbos = IntArray(2)
        val texs = IntArray(2)
        GLES30.glGenFramebuffers(2, fbos, 0)
        GLES30.glGenTextures(2, texs, 0)
        for (i in 0..1) {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texs[i])
            GLES30.glTexImage2D(
                GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, shadowRes, shadowRes, 0,
                GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null
            )
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbos[i])
            GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, texs[i], 0)
            if (GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) != GLES30.GL_FRAMEBUFFER_COMPLETE) {
                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
                shadowReady = false
                return
            }
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        shadowFboA = fbos[0]; shadowTexA = texs[0]
        shadowFboB = fbos[1]; shadowTexB = texs[1]
        shadowReady = true
    }

    private fun drawBackdrop(mode: Int, elapsed: Float, bg: FloatArray, cx: Float, cy: Float) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthMask(false)
        GLES30.glUseProgram(bgProg)
        GLES30.glUniform1i(uBgMode, mode)
        GLES30.glUniform1f(uBgTime, elapsed)
        GLES30.glUniform3f(uBgColor, bg[0], bg[1], bg[2])
        GLES30.glUniform2f(uBgTilt, if (tiltEnabled) tiltX else 0f, if (tiltEnabled) tiltY else 0f)
        GLES30.glUniform2f(uBgCenter, cx, cy)
        GLES30.glBindVertexArray(quadVao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun drawSparks(dt: Float) {
        var alive = 0
        for (s in sparks) {
            if (s.life <= 0f) continue
            s.life -= dt
            if (s.life <= 0f) continue
            s.x += s.vx * dt; s.y += s.vy * dt; s.z += s.vz * dt; s.vy -= 6.8f * dt
            val alpha = (s.life / s.maxLife).coerceIn(0f, 1f)
            val o = alive * 7
            sparkFloats[o] = s.x; sparkFloats[o + 1] = s.y; sparkFloats[o + 2] = s.z
            sparkFloats[o + 3] = s.r; sparkFloats[o + 4] = s.g; sparkFloats[o + 5] = s.b
            sparkFloats[o + 6] = alpha
            alive++
        }
        if (alive == 0) return
        sparkBuf.clear(); sparkBuf.put(sparkFloats, 0, alive * 7); sparkBuf.flip()
        GLES30.glUseProgram(particleProg)
        GLES30.glUniformMatrix4fv(uPartMvp, 1, false, vp, 0)
        GLES30.glUniform1f(uPartPointScale, density)
        GLES30.glBindVertexArray(particleVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, particleVbo)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, alive * 7 * 4, sparkBuf)
        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, alive)
        GLES30.glBindVertexArray(0)
    }

    private fun glyphFor(ch: Char): LoadedMesh? {
        val key = when (ch) {
            in '0'..'9' -> ch.toString()
            '+' -> "plus"
            '-', '−' -> "minus"
            '×', '*' -> "mul"
            '÷', '/' -> "div"
            '.' -> "period"
            ',' -> "comma"
            '%' -> "percent"
            '(' -> "lparen"
            ')' -> "rparen"
            '=' -> "equals"
            ':' -> "colon"
            '!' -> "bang"
            'e', 'E' -> "E"
            'T', 'O', 'B', 'I', 'G', 'R', 'S' -> ch.toString()
            else -> return null
        }
        return glyphs[key] ?: glyphs["minus"]
    }

    private fun sanitize(raw: String): String =
        raw.replace('−', '-').replace("\u202F", ",").replace("\u00A0", ",").trim().take(14)

    private fun easeOutBack(t: Float): Float {
        val u = t - 1f
        return 1f + 2.70158f * u * u * u + 1.70158f * u * u
    }

    private fun initQuad() {
        val verts = floatArrayOf(-1f, -1f, 0f, 1f, 1f, -1f, 1f, 1f, -1f, 1f, 0f, 0f, 1f, 1f, 1f, 0f)
        val fb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(verts).flip()
        val va = IntArray(1); val vb = IntArray(1)
        GLES30.glGenVertexArrays(1, va, 0); GLES30.glGenBuffers(1, vb, 0)
        quadVao = va[0]; quadVbo = vb[0]
        GLES30.glBindVertexArray(quadVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, 0)
        GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, 8)
        GLES30.glBindVertexArray(0)
    }

    private fun initParticles() {
        val va = IntArray(1); val vb = IntArray(1)
        GLES30.glGenVertexArrays(1, va, 0); GLES30.glGenBuffers(1, vb, 0)
        particleVao = va[0]; particleVbo = vb[0]
        GLES30.glBindVertexArray(particleVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, particleVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, sparkFloats.size * 4, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 28, 0)
        GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 28, 12)
        GLES30.glEnableVertexAttribArray(2); GLES30.glVertexAttribPointer(2, 1, GLES30.GL_FLOAT, false, 28, 24)
        GLES30.glBindVertexArray(0)
    }

    private fun link(vSrc: String, fSrc: String): Int {
        val v = compile(GLES30.GL_VERTEX_SHADER, vSrc)
        val f = compile(GLES30.GL_FRAGMENT_SHADER, fSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, v)
        GLES30.glAttachShader(prog, f)
        GLES30.glLinkProgram(prog)
        val status = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("DigitGL", "Program link failed: ${GLES30.glGetProgramInfoLog(prog)}")
        }
        GLES30.glDeleteShader(v)
        GLES30.glDeleteShader(f)
        return prog
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("DigitGL", "Shader compile failed ($type): ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        private const val BG_VERT = """#version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUv;
            out vec2 vUv;
            void main() { vUv = aUv; gl_Position = vec4(aPos, 0.0, 1.0); }
        """

        private const val BG_FRAG = """#version 300 es
            precision highp float;
            in vec2 vUv;
            out vec4 fragColor;
            uniform int uMode;
            uniform float uTime;
            uniform vec3 uBgColor;
            uniform vec2 uTilt;
            uniform vec2 uCenter;

            void main() {
                vec2 uv = vUv;
                vec2 c = uv - vec2(uCenter.x + uTilt.x * 0.05, uCenter.y - uTilt.y * 0.05);
                float dist = length(c * vec2(1.0, 0.72));

                if (uMode == 11) {
                    vec3 col = mix(vec3(0.015, 0.02, 0.055), vec3(0.05, 0.085, 0.17), smoothstep(0.85, 0.0, dist));
                    float gx = abs(fract(uv.x * 16.0 - 0.5) - 0.5) / 0.03;
                    float gy = abs(fract((uv.y - uTime * 0.02) * 10.0 - 0.5) - 0.5) / 0.03;
                    col += vec3(0.0, 0.92, 0.85) * max(1.0 - min(gx, 1.0), 1.0 - min(gy, 1.0)) * 0.08 * (1.0 - dist * 0.65);
                    fragColor = vec4(col, 1.0); return;
                }
                if (uMode == 16) {
                    vec3 base = vec3(0.035, 0.135, 0.34);
                    float mx = 1.0 - smoothstep(0.0, 0.022, abs(fract(uv.x * 8.0) - 0.5));
                    float my = 1.0 - smoothstep(0.0, 0.022, abs(fract(uv.y * 5.0) - 0.5));
                    float nx = 1.0 - smoothstep(0.0, 0.03, abs(fract(uv.x * 32.0) - 0.5));
                    float ny = 1.0 - smoothstep(0.0, 0.03, abs(fract(uv.y * 20.0) - 0.5));
                    fragColor = vec4(mix(base * 0.84, base * 1.15, smoothstep(0.82, 0.0, dist)) + vec3(0.65, 0.88, 1.0) * (max(mx, my) * 0.16 + max(nx, ny) * 0.055), 1.0);
                    return;
                }
                if (uMode == 17) {
                    vec3 sky = mix(vec3(0.02, 0.03, 0.09), vec3(0.06, 0.075, 0.18), 1.0 - uv.y);
                    float w1 = sin(uv.x * 4.5 + uTime * 0.55 + uTilt.x * 1.4) * 0.12 + 0.38;
                    float w2 = cos(uv.x * 3.8 - uTime * 0.42) * 0.10 + 0.62;
                    sky += vec3(0.18, 0.94, 0.72) * exp(-pow((uv.y - w1) * 5.2, 2.0)) * 0.30;
                    sky += vec3(0.58, 0.34, 0.98) * exp(-pow((uv.y - w2) * 6.0, 2.0)) * 0.25;
                    fragColor = vec4(sky, 1.0); return;
                }
                if (uMode == 18) {
                    fragColor = vec4(vec3(0.77, 0.95, 0.21) * smoothstep(0.72, 0.0, dist) * 0.12, 1.0); return;
                }
                if (uMode == 14) {
                    fragColor = vec4(mix(vec3(0.03, 0.015, 0.015), vec3(0.24, 0.07, 0.03), smoothstep(0.75, 0.0, dist)), 1.0); return;
                }
                if (uMode == 15) {
                    fragColor = vec4(mix(vec3(0.025, 0.055, 0.048), vec3(0.08, 0.21, 0.16), smoothstep(0.82, 0.0, dist)), 1.0); return;
                }
                if (uMode == 7) {
                    // Procedural sunlit canopy sky (no external image!)
                    vec3 top = vec3(0.86, 0.91, 0.78);
                    vec3 mid = vec3(0.68, 0.79, 0.62);
                    vec3 bot = vec3(0.46, 0.61, 0.45);
                    vec3 col = mix(mix(top, mid, smoothstep(0.0, 0.55, uv.y)), bot, smoothstep(0.45, 1.0, uv.y));
                    col += vec3(0.95, 0.98, 0.85) * smoothstep(0.65, 0.0, dist) * 0.12;
                    fragColor = vec4(col, 1.0); return;
                }
                if (uMode == 1) {
                    // Solar Amber seamless hero glow
                    fragColor = vec4(clamp(uBgColor + vec3(1.0, 0.92, 0.38) * smoothstep(0.72, 0.0, dist) * 0.09, 0.0, 1.0), 1.0);
                    return;
                }
                if (uMode == 4) {
                    // Crosshatch subtle paper grain
                    float grain = fract(sin(dot(floor(uv * 320.0), vec2(12.9898, 78.233))) * 43758.5453) * 0.025;
                    fragColor = vec4(clamp(uBgColor - vec3(grain), 0.0, 1.0), 1.0); return;
                }
                fragColor = vec4(clamp(uBgColor + vec3(0.06) * smoothstep(0.72, 0.0, dist) * (uMode == 13 ? 0.45 : 0.75), 0.0, 1.0), 1.0);
            }
        """

        private const val GLYPH_VERT = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aUv;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            out vec3 vWorldPos;
            out vec3 vLocalPos;
            out vec3 vNormal;
            out vec2 vUv;
            void main() {
                vLocalPos = aPos;
                vWorldPos = (uModel * vec4(aPos, 1.0)).xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val GLYPH_FRAG = """#version 300 es
            precision highp float;
            in vec3 vWorldPos;
            in vec3 vLocalPos;
            in vec3 vNormal;
            in vec2 vUv;
            out vec4 fragColor;

            uniform float uTime;
            uniform int uMode;
            uniform float uHighlight;
            uniform vec3 uBaseColor;
            uniform vec3 uHiColor;
            uniform vec3 uLightDir;
            uniform vec3 uCamPos;
            uniform float uRoughness;
            uniform float uMetalness;
            uniform float uGlyphIndex;

            vec3 hueShift(float h) {
                return clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
            }

            void main() {
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 L = normalize(uLightDir);
                vec3 H = normalize(L + V);
                vec3 L2 = normalize(vec3(-0.68, -0.32, 0.72));

                float NdotL = max(dot(N, L), 0.0);
                float wrap = max((dot(N, L) + 0.30) / 1.30, 0.0);
                float hemi = N.y * 0.5 + 0.5;
                float cavityAO = mix(0.60, 1.0, smoothstep(-0.88, 0.68, vLocalPos.z));
                float NdotV = max(dot(N, V), 0.0);
                float fresnel = pow(1.0 - NdotV, 3.0);
                float rim = pow(1.0 - NdotV, 2.0);
                float rough = clamp(uRoughness, 0.06, 1.0);
                float specBroad = pow(max(dot(N, H), 0.0), mix(26.0, 8.0, rough)) * 0.24;
                float specTight = pow(max(dot(N, H), 0.0), mix(132.0, 20.0, rough)) * mix(1.12, 0.24, rough);
                float spec = specBroad + specTight;
                float fill = max(dot(N, L2), 0.0) * 0.28;
                float bevelAO = smoothstep(0.0, 0.85, abs(N.z));

                vec3 albedo = mix(uBaseColor, uHiColor, uHighlight);

                if (uMode == 1) {
                    // Refined sunlit enamel studio shading matching warm amber depth & sculpted cavity AO
                    vec3 deep = vec3(0.50, 0.21, 0.01);
                    vec3 face = mix(vec3(1.0, 0.72, 0.06), vec3(1.0, 0.34, 0.14), uHighlight * 0.42);
                    float lit = clamp(wrap * 0.68 + bevelAO * 0.26 + hemi * 0.18 + fill * 0.22, 0.0, 1.0);
                    vec3 col = mix(deep, face, lit) * cavityAO;
                    col += vec3(1.0, 0.90, 0.46) * hemi * 0.11 * bevelAO;
                    col += vec3(1.0, 0.97, 0.86) * spec * 0.68;
                    col += vec3(1.0, 0.86, 0.48) * rim * 0.16 * smoothstep(-0.2, 0.8, N.x + N.y);
                    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0); return;
                }
                if (uMode == 2) {
                    float sh = N.x * 0.36 + N.y * 0.24 + fresnel * 0.95 + uTime * 0.14;
                    vec3 irid = mix(vec3(0.95, 0.84, 0.98), hueShift(sh), 0.56 + uHighlight * 0.25);
                    fragColor = vec4(irid * (0.34 + 0.78 * NdotL + fill) + vec3(1.0) * spec + hueShift(sh + 0.32) * rim * 0.55, 1.0);
                    return;
                }
                if (uMode == 3) {
                    vec3 oil = hueShift(N.x * 0.48 + N.y * 0.32 + uTime * 0.12 + fresnel * 0.45);
                    fragColor = vec4(mix(vec3(0.14), oil, 0.86) * (0.42 + 0.68 * NdotL) + vec3(1.0) * spec * 0.95 + oil * rim * 0.42, 1.0);
                    return;
                }
                if (uMode == 4) {
                    float hatchA = step(0.42, fract((vLocalPos.x + vLocalPos.y) * 2.4));
                    float hatchB = step(0.48, fract((vLocalPos.x - vLocalPos.y) * 2.4));
                    float shade = NdotL * 0.82 + bevelAO * 0.18;
                    float ink = (1.0 - shade) * (hatchA * 0.55 + (1.0 - bevelAO) * hatchB * 0.65);
                    vec3 paper = mix(vec3(0.96, 0.96, 0.94), vec3(0.11, 0.11, 0.13), clamp(ink, 0.0, 1.0));
                    if (uHighlight > 0.5) paper = mix(paper, vec3(1.0, 0.70, 0.0), 0.26);
                    paper = mix(paper, vec3(0.06), smoothstep(0.55, 0.9, rim));
                    fragColor = vec4(paper, 1.0); return;
                }
                if (uMode == 5) {
                    // Toybox: playful glossy per-glyph candy colors!
                    vec3 candy = hueShift(mod(uGlyphIndex * 0.21 + 0.05 + uHighlight * 0.4, 1.0));
                    candy = mix(candy, vec3(1.0, 0.95, 0.92), 0.18);
                    fragColor = vec4(candy * (0.42 + 0.70 * NdotL + fill) + vec3(1.0) * spec * 1.15 + candy * rim * 0.25, 1.0);
                    return;
                }
                if (uMode == 6) {
                    float brush = sin(vWorldPos.y * 28.0 + vWorldPos.x * 4.0) * 0.04;
                    vec3 gold = mix(vec3(0.68, 0.48, 0.11), vec3(1.0, 0.85, 0.36), clamp(NdotL + brush, 0.0, 1.0));
                    fragColor = vec4(gold * (0.45 + 0.72 * NdotL + fill) + vec3(1.0, 0.96, 0.78) * spec * 1.2 + vec3(1.0, 0.82, 0.30) * rim * 0.38, 1.0);
                    return;
                }
                if (uMode == 7) {
                    vec3 moss = mix(vec3(0.18, 0.38, 0.24), vec3(0.52, 0.74, 0.40), NdotL * 0.78 + uHighlight * 0.22);
                    fragColor = vec4(moss * (0.44 + 0.68 * NdotL + fill) + vec3(1.0, 0.92, 0.68) * rim * 0.38 + vec3(0.95, 1.0, 0.88) * spec * 0.28, 1.0);
                    return;
                }
                if (uMode == 8) {
                    float zNorm = clamp((vWorldPos.z + 0.9) / 1.8, 0.0, 1.0);
                    fragColor = vec4(vec3(mix(0.08, 0.94, zNorm * 0.65 + NdotL * 0.35)), 1.0); return;
                }
                if (uMode == 9) {
                    vec3 nc = N * 0.5 + 0.5;
                    fragColor = vec4(clamp(mix(nc, nc * 1.2, uHighlight * 0.45), 0.0, 1.0), 1.0); return;
                }
                if (uMode == 10 || uMode == 16) {
                    fragColor = vec4(uMode == 16 ? vec3(0.035, 0.145, 0.36) : vec3(0.02, 0.02, 0.025), 1.0); return;
                }
                if (uMode == 11) {
                    float scan = 0.86 + 0.14 * sin(vWorldPos.y * 16.0 - uTime * 5.0);
                    vec3 col = vec3(0.06, 0.09, 0.18) * (0.55 + 0.75 * NdotL) * scan;
                    col += vec3(0.0, 0.96, 0.83) * (spec * 0.95 + max(N.y, 0.0) * 0.20 + uHighlight * 0.28);
                    col += vec3(1.0, 0.16, 0.52) * rim * 0.94;
                    fragColor = vec4(col, 1.0); return;
                }
                if (uMode == 12) {
                    vec3 R = reflect(-V, N);
                    vec3 env = mix(vec3(0.10, 0.13, 0.18), vec3(0.96, 0.98, 1.0), smoothstep(-0.25, 0.35, R.y));
                    float bands = pow(abs(sin(R.x * 6.0 + R.y * 3.0 + uTime * 0.4)), 6.0) * 0.45;
                    fragColor = vec4(env * (0.72 + 0.28 * fresnel) + vec3(0.55, 0.92, 1.0) * bands + vec3(1.0) * spec * 1.35, 1.0);
                    return;
                }
                if (uMode == 13) {
                    vec3 disp = vec3(pow(1.0 - NdotV, 2.2) * 0.55, pow(1.0 - NdotV, 2.7) * 0.65, pow(1.0 - NdotV, 1.8) * 0.92);
                    vec3 col = mix(vec3(0.76, 0.85, 0.98), vec3(0.97, 0.99, 1.0), NdotL) + disp * 0.65 + vec3(0.45, 0.35, 0.95) * fresnel * 0.5 + vec3(1.0) * spec * 1.15;
                    fragColor = vec4(mix(col, vec3(0.28, 0.24, 0.65), rim * 0.32), 0.94); return;
                }
                if (uMode == 14) {
                    float vein = pow(clamp(sin(vWorldPos.x * 3.2 + vWorldPos.y * 2.5 + uTime * 0.9) * 0.5 + 0.5, 0.0, 1.0), 3.0);
                    fragColor = vec4(vec3(0.08, 0.05, 0.045) * (0.45 + 0.9 * NdotL) + vec3(1.0, 0.38, 0.08) * (rim * 0.95 + vein * 0.24 + uHighlight * 0.32) + vec3(1.0, 0.82, 0.42) * spec * 0.85, 1.0);
                    return;
                }
                if (uMode == 15) {
                    float sss = pow(clamp(dot(V, -L) * 0.5 + 0.5, 0.0, 1.0), 2.0) * 0.32;
                    fragColor = vec4(mix(vec3(0.06, 0.28, 0.22), vec3(0.24, 0.78, 0.58), NdotL * 0.85 + sss) + vec3(0.95, 0.84, 0.48) * (spec * 0.78 + rim * 0.28), 1.0);
                    return;
                }
                if (uMode == 17) {
                    float wave = sin(vWorldPos.x * 1.4 + vWorldPos.y * 0.9 + uTime * 1.1) * 0.5 + 0.5;
                    vec3 ac = mix(vec3(0.18, 0.95, 0.74), vec3(0.68, 0.42, 1.0), wave);
                    vec3 col = mix(vec3(0.09, 0.14, 0.26), ac, 0.45 + 0.35 * rim + uHighlight * 0.22);
                    fragColor = vec4(col * (0.45 + 0.75 * NdotL) + ac * rim * 0.78 + vec3(1.0) * spec, 1.0);
                    return;
                }
                if (uMode == 18) {
                    vec3 body = vec3(0.065, 0.070, 0.065) * (0.55 + 0.95 * NdotL + fill);
                    fragColor = vec4(body + vec3(0.776, 0.945, 0.208) * (smoothstep(0.30, 0.84, rim) * 0.96 + uHighlight * 0.28) + vec3(0.95, 1.0, 0.82) * spec * 0.78, 1.0);
                    return;
                }

                // Carbon / default PBR studio
                vec3 col = albedo * (0.30 + 0.12 * hemi) + albedo * (wrap * 0.86 + fill) + vec3(1.0) * spec * (0.48 + uMetalness * 0.45) + vec3(0.76, 0.80, 0.88) * rim * (0.32 + uHighlight * 0.35);
                col *= cavityAO;
                fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """

        private const val SHADOW_QUAD_VERT = """#version 300 es
            layout(location = 0) in vec2 aPos;
            out vec2 vUv;
            void main() { vUv = aPos * 0.5 + 0.5; gl_Position = vec4(aPos, 0.0, 1.0); }
        """

        private const val SHADOW_BLUR_FRAG = """#version 300 es
            precision highp float;
            in vec2 vUv;
            uniform sampler2D uTex;
            uniform vec2 uDir;
            out vec4 fragColor;
            void main() {
                float s = texture(uTex, vUv).a * 0.2042;
                s += (texture(uTex, vUv + uDir * 1.0).a + texture(uTex, vUv - uDir * 1.0).a) * 0.1802;
                s += (texture(uTex, vUv + uDir * 2.0).a + texture(uTex, vUv - uDir * 2.0).a) * 0.1238;
                s += (texture(uTex, vUv + uDir * 3.0).a + texture(uTex, vUv - uDir * 3.0).a) * 0.0663;
                s += (texture(uTex, vUv + uDir * 4.0).a + texture(uTex, vUv - uDir * 4.0).a) * 0.0276;
                fragColor = vec4(0.0, 0.0, 0.0, s);
            }
        """

        private const val SHADOW_COMP_FRAG = """#version 300 es
            precision highp float;
            in vec2 vUv;
            uniform sampler2D uTex;
            uniform vec3 uColor;
            uniform float uStrength;
            out vec4 fragColor;
            void main() {
                // Smooth continuous 8-tap directional ray cast shadow (crisp contact + clean soft tail, zero banding!)
                float acc = 0.0;
                float wsum = 0.0;
                vec2 ray = vec2(0.026, 0.011);
                for (int i = 0; i < 8; i++) {
                    float t = float(i) / 7.0;
                    float w = exp(-t * 2.2);
                    acc += texture(uTex, vUv + ray * (0.20 + t)).a * w;
                    wsum += w;
                }
                float shadow = acc / max(wsum, 0.001);
                // Smooth full-screen edge vignette so shadow never touches a screen border
                float edge = smoothstep(0.0, 0.05, vUv.x) * smoothstep(1.0, 0.95, vUv.x) *
                    smoothstep(0.0, 0.05, vUv.y) * smoothstep(1.0, 0.95, vUv.y);
                fragColor = vec4(uColor, clamp(shadow * uStrength * edge, 0.0, 0.56));
            }
        """

        private const val EDGE_VERT = """#version 300 es
            layout(location = 0) in vec3 aPos;
            uniform mat4 uMvp;
            void main() { gl_Position = uMvp * vec4(aPos, 1.0); }
        """
        private const val EDGE_FRAG = """#version 300 es
            precision highp float;
            uniform vec4 uColor;
            out vec4 fragColor;
            void main() { fragColor = uColor; }
        """
        private const val PART_VERT = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aColor;
            layout(location = 2) in float aAlpha;
            uniform mat4 uMvp;
            uniform float uPointScale;
            out vec3 vColor;
            out float vAlpha;
            void main() { vColor = aColor; vAlpha = aAlpha; gl_PointSize = 6.5 * uPointScale; gl_Position = uMvp * vec4(aPos, 1.0); }
        """
        private const val PART_FRAG = """#version 300 es
            precision highp float;
            in vec3 vColor;
            in float vAlpha;
            out vec4 fragColor;
            void main() {
                float d = length(gl_PointCoord - vec2(0.5));
                if (d > 0.5) discard;
                fragColor = vec4(vColor, (1.0 - d * 2.0) * vAlpha);
            }
        """
    }
}
