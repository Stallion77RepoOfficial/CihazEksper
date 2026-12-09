package com.cihazeksper.app.hardware

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class GpuStressDifficulty(
    val label: String,
    val knotU: Int,
    val knotV: Int,
    val terrainGrid: Int,
    val orbCount: Int,
    val orbStacks: Int,
    val orbSlices: Int,
    val shaderIters: Int,
    val overdrawPasses: Int
) {
    LOW("Düşük", 64, 16, 24, 6, 10, 14, 2, 1),
    MEDIUM("Orta", 112, 24, 40, 12, 14, 20, 4, 1),
    HIGH("Yüksek", 160, 30, 56, 18, 18, 24, 6, 1),
    ULTRA("Ultra", 200, 36, 72, 24, 20, 28, 8, 2)
}

data class GpuLiveMetrics(
    val currentFps: Int = 0,
    val avgFps: Int = 0,
    val minFps: Int = 0,
    val frameTimeMs: Float = 0f,
    val trianglesPerFrame: Int = 0,
    val gpuRenderer: String = "",
    val totalFrames: Int = 0
)

private class MeshBuffers(
    val vertexBuffer: FloatBuffer,
    val indexBuffer: ShortBuffer,
    val indexCount: Int,
    val triangleCount: Int
)

/**
 * Gercek zamanli OpenGL ES 2.0/3.0 3B stres sahnesi:
 * - Prosedurel 3B Torus Dugumu (p=3, q=5)
 * - Yorungede donen 3B kureler
 * - Vertex-shader dalgali 3B alt/ust zemin agi
 * - Coklu isik + Blinn-Phong + Fresnel + prosedurel fragment shader efekti
 */
class Gpu3DStressRenderer(
    private val difficulty: GpuStressDifficulty,
    private val onMetrics: (GpuLiveMetrics) -> Unit
) : GLSurfaceView.Renderer {

    private val running = AtomicBoolean(true)

    private var program = 0
    private var aPosition = -1
    private var aNormal = -1
    private var uMvpMatrix = -1
    private var uModelMatrix = -1
    private var uTime = -1
    private var uBaseColor = -1
    private var uWaveAmp = -1
    private var uShaderIters = -1
    private var uCameraPos = -1

    private var knotMesh: MeshBuffers? = null
    private var orbMesh: MeshBuffers? = null
    private var terrainMesh: MeshBuffers? = null

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var startTimeNs = 0L
    private var lastFrameNs = 0L
    private var lastReportNs = 0L
    private var windowFrames = 0
    private var totalFrames = 0
    private var fpsSum = 0.0
    private var fpsSamples = 0
    private var minFps = Int.MAX_VALUE
    private var gpuRendererName = ""
    private var trianglesPerFrame = 0

    fun stop() {
        running.set(false)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.035f, 0.047f, 0.075f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)

        gpuRendererName = runCatching {
            GLES20.glGetString(GLES20.GL_RENDERER)?.trim().orEmpty()
        }.getOrDefault("")

        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        if (program != 0) {
            aPosition = GLES20.glGetAttribLocation(program, "aPosition")
            aNormal = GLES20.glGetAttribLocation(program, "aNormal")
            uMvpMatrix = GLES20.glGetUniformLocation(program, "uMvpMatrix")
            uModelMatrix = GLES20.glGetUniformLocation(program, "uModelMatrix")
            uTime = GLES20.glGetUniformLocation(program, "uTime")
            uBaseColor = GLES20.glGetUniformLocation(program, "uBaseColor")
            uWaveAmp = GLES20.glGetUniformLocation(program, "uWaveAmp")
            uShaderIters = GLES20.glGetUniformLocation(program, "uShaderIters")
            uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        }

        val knot = buildTorusKnotMesh(difficulty.knotU, difficulty.knotV)
        val orb = buildSphereMesh(difficulty.orbStacks, difficulty.orbSlices)
        val terrain = buildTerrainMesh(difficulty.terrainGrid)
        knotMesh = knot
        orbMesh = orb
        terrainMesh = terrain

        val baseTris = knot.triangleCount +
            (orb.triangleCount * difficulty.orbCount) +
            (terrain.triangleCount * 2)
        trianglesPerFrame = baseTris * difficulty.overdrawPasses

        val now = System.nanoTime()
        startTimeNs = now
        lastFrameNs = now
        lastReportNs = now
        windowFrames = 0
        totalFrames = 0
        fpsSum = 0.0
        fpsSamples = 0
        minFps = Int.MAX_VALUE

        onMetrics(
            GpuLiveMetrics(
                currentFps = 0,
                avgFps = 0,
                minFps = 0,
                frameTimeMs = 0f,
                trianglesPerFrame = trianglesPerFrame,
                gpuRenderer = gpuRendererName,
                totalFrames = 0
            )
        )
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, w, h)
        val aspect = w.toFloat() / h.toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, 52f, aspect, 0.2f, 80f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0 || !running.get()) return

        val nowNs = System.nanoTime()
        val elapsedSec = ((nowNs - startTimeNs) / 1_000_000_000.0).toFloat()
        val frameDtMs = ((nowNs - lastFrameNs) / 1_000_000.0).toFloat().coerceIn(0.5f, 500f)
        lastFrameNs = nowNs

        GLES20.glUseProgram(program)

        val camAngle = elapsedSec * 0.42f
        val camDist = 6.2f + sin(elapsedSec * 0.6f) * 0.8f
        val camX = cos(camAngle) * camDist
        val camY = 1.6f + sin(elapsedSec * 0.45f) * 1.1f
        val camZ = sin(camAngle) * camDist

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        GLES20.glUniform1f(uTime, elapsedSec)
        GLES20.glUniform1f(uShaderIters, difficulty.shaderIters.toFloat())
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)

        val knot = knotMesh
        val orb = orbMesh
        val terrain = terrainMesh

        for (pass in 0 until difficulty.overdrawPasses) {
            val passOffset = pass * 0.015f

            // 1. Merkezdeki 3B Torus Dugumu
            if (knot != null) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 0f, passOffset, 0f)
                Matrix.rotateM(modelMatrix, 0, elapsedSec * 36f, 0.3f, 1.0f, 0.2f)
                Matrix.rotateM(modelMatrix, 0, elapsedSec * 22f, 1.0f, 0.0f, 0.4f)
                val s = 1.05f + pass * 0.04f
                Matrix.scaleM(modelMatrix, 0, s, s, s)
                GLES20.glUniform1f(uWaveAmp, 0.08f)
                GLES20.glUniform3f(uBaseColor, 0.22f, 0.56f, 0.98f)
                drawMesh(knot)
            }

            // 2. Yorungede donen 3B kureler
            if (orb != null) {
                val count = difficulty.orbCount
                for (i in 0 until count) {
                    val ring = i % 3
                    val radius = 2.6f + ring * 0.95f
                    val speed = (0.75f + ring * 0.28f) * if (ring % 2 == 0) 1f else -1f
                    val theta = (i.toFloat() / count.toFloat()) * (2f * PI.toFloat()) + elapsedSec * speed
                    val ox = cos(theta) * radius
                    val oy = sin(theta * 2f + ring) * (0.9f + ring * 0.35f) + passOffset
                    val oz = sin(theta) * radius

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, ox, oy, oz)
                    Matrix.rotateM(modelMatrix, 0, elapsedSec * 70f + i * 24f, 0.5f, 1f, 0.3f)
                    val orbScale = 0.22f + (ring * 0.05f)
                    Matrix.scaleM(modelMatrix, 0, orbScale, orbScale, orbScale)

                    GLES20.glUniform1f(uWaveAmp, 0.04f)
                    when (ring) {
                        0 -> GLES20.glUniform3f(uBaseColor, 0.08f, 0.78f, 0.56f)
                        1 -> GLES20.glUniform3f(uBaseColor, 0.96f, 0.62f, 0.14f)
                        else -> GLES20.glUniform3f(uBaseColor, 0.48f, 0.42f, 0.98f)
                    }
                    drawMesh(orb)
                }
            }

            // 3. Alt ve ust dalgali 3B zemin aglari
            if (terrain != null) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 0f, -3.1f + passOffset, 0f)
                Matrix.rotateM(modelMatrix, 0, elapsedSec * 6f, 0f, 1f, 0f)
                GLES20.glUniform1f(uWaveAmp, 0.38f)
                GLES20.glUniform3f(uBaseColor, 0.12f, 0.26f, 0.45f)
                drawMesh(terrain)

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 0f, 3.6f - passOffset, 0f)
                Matrix.rotateM(modelMatrix, 0, 180f, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, -elapsedSec * 5f, 0f, 1f, 0f)
                GLES20.glUniform1f(uWaveAmp, 0.30f)
                GLES20.glUniform3f(uBaseColor, 0.16f, 0.18f, 0.36f)
                drawMesh(terrain)
            }
        }

        windowFrames++
        totalFrames++

        val windowNs = nowNs - lastReportNs
        if (windowNs >= 250_000_000L) {
            val instFps = ((windowFrames * 1_000_000_000.0) / windowNs).toInt().coerceIn(1, 240)
            if (totalFrames > 6) {
                fpsSum += instFps
                fpsSamples++
                if (instFps < minFps) minFps = instFps
            }
            val avg = if (fpsSamples > 0) (fpsSum / fpsSamples).toInt() else instFps
            val minOut = if (minFps == Int.MAX_VALUE) instFps else minFps

            onMetrics(
                GpuLiveMetrics(
                    currentFps = instFps,
                    avgFps = avg,
                    minFps = minOut,
                    frameTimeMs = frameDtMs,
                    trianglesPerFrame = trianglesPerFrame,
                    gpuRenderer = gpuRendererName,
                    totalFrames = totalFrames
                )
            )
            windowFrames = 0
            lastReportNs = nowNs
        }
    }

    private fun drawMesh(mesh: MeshBuffers) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrix, 1, false, modelMatrix, 0)

        val stride = 6 * 4
        mesh.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer)

        mesh.vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer)

        mesh.indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)

        GLES20.glDisableVertexAttribArray(aPosition)
        GLES20.glDisableVertexAttribArray(aNormal)
    }

    private fun buildTorusKnotMesh(uSegs: Int, vSegs: Int): MeshBuffers {
        val p = 3f
        val q = 5f
        val majorR = 1.25f
        val tubeR = 0.28f

        val vertCount = (uSegs + 1) * (vSegs + 1)
        val verts = FloatArray(vertCount * 6)
        val indices = ShortArray(uSegs * vSegs * 6)

        fun knotPoint(t: Float): FloatArray {
            val r = majorR + 0.42f * cos(q * t)
            return floatArrayOf(
                r * cos(p * t),
                0.42f * sin(q * t),
                r * sin(p * t)
            )
        }

        var vPos = 0
        for (i in 0..uSegs) {
            val t = (i.toFloat() / uSegs.toFloat()) * (2f * PI.toFloat())
            val c = knotPoint(t)
            val cNext = knotPoint(t + 0.002f)

            var tx = cNext[0] - c[0]
            var ty = cNext[1] - c[1]
            var tz = cNext[2] - c[2]
            val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
            tx /= tLen; ty /= tLen; tz /= tLen

            // Arbitrary up vector to construct Frenet-like frame
            val upX = 0f; val upY = 1f; val upZ = 0f
            var nx = ty * upZ - tz * upY
            var ny = tz * upX - tx * upZ
            var nz = tx * upY - ty * upX
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= nLen; ny /= nLen; nz /= nLen

            val bx = ty * nz - tz * ny
            val by = tz * nx - tx * nz
            val bz = tx * ny - ty * nx

            for (j in 0..vSegs) {
                val phi = (j.toFloat() / vSegs.toFloat()) * (2f * PI.toFloat())
                val cosP = cos(phi)
                val sinP = sin(phi)

                val normX = nx * cosP + bx * sinP
                val normY = ny * cosP + by * sinP
                val normZ = nz * cosP + bz * sinP

                verts[vPos++] = c[0] + tubeR * normX
                verts[vPos++] = c[1] + tubeR * normY
                verts[vPos++] = c[2] + tubeR * normZ
                verts[vPos++] = normX
                verts[vPos++] = normY
                verts[vPos++] = normZ
            }
        }

        var idxPos = 0
        val ringStride = vSegs + 1
        for (i in 0 until uSegs) {
            for (j in 0 until vSegs) {
                val a = (i * ringStride + j).toShort()
                val b = ((i + 1) * ringStride + j).toShort()
                val c = ((i + 1) * ringStride + (j + 1)).toShort()
                val d = (i * ringStride + (j + 1)).toShort()
                indices[idxPos++] = a
                indices[idxPos++] = b
                indices[idxPos++] = c
                indices[idxPos++] = a
                indices[idxPos++] = c
                indices[idxPos++] = d
            }
        }
        return toBuffers(verts, indices)
    }

    private fun buildSphereMesh(stacks: Int, slices: Int): MeshBuffers {
        val verts = FloatArray((stacks + 1) * (slices + 1) * 6)
        val indices = ShortArray(stacks * slices * 6)
        var vPos = 0
        for (i in 0..stacks) {
            val phi = (i.toFloat() / stacks.toFloat()) * PI.toFloat()
            val sinPhi = sin(phi)
            val cosPhi = cos(phi)
            for (j in 0..slices) {
                val theta = (j.toFloat() / slices.toFloat()) * (2f * PI.toFloat())
                val x = sinPhi * cos(theta)
                val y = cosPhi
                val z = sinPhi * sin(theta)
                verts[vPos++] = x
                verts[vPos++] = y
                verts[vPos++] = z
                verts[vPos++] = x
                verts[vPos++] = y
                verts[vPos++] = z
            }
        }
        var idxPos = 0
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                indices[idxPos++] = a
                indices[idxPos++] = b
                indices[idxPos++] = c
                indices[idxPos++] = a
                indices[idxPos++] = c
                indices[idxPos++] = d
            }
        }
        return toBuffers(verts, indices)
    }

    private fun buildTerrainMesh(grid: Int): MeshBuffers {
        val size = 14f
        val verts = FloatArray((grid + 1) * (grid + 1) * 6)
        val indices = ShortArray(grid * grid * 6)
        var vPos = 0
        for (r in 0..grid) {
            val z = ((r.toFloat() / grid.toFloat()) - 0.5f) * size
            for (c in 0..grid) {
                val x = ((c.toFloat() / grid.toFloat()) - 0.5f) * size
                verts[vPos++] = x
                verts[vPos++] = 0f
                verts[vPos++] = z
                verts[vPos++] = 0f
                verts[vPos++] = 1f
                verts[vPos++] = 0f
            }
        }
        var idxPos = 0
        val stride = grid + 1
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val a = (r * stride + c).toShort()
                val b = ((r + 1) * stride + c).toShort()
                val d = (r * stride + c + 1).toShort()
                val e = ((r + 1) * stride + c + 1).toShort()
                indices[idxPos++] = a
                indices[idxPos++] = b
                indices[idxPos++] = e
                indices[idxPos++] = a
                indices[idxPos++] = e
                indices[idxPos++] = d
            }
        }
        return toBuffers(verts, indices)
    }

    private fun toBuffers(verts: FloatArray, indices: ShortArray): MeshBuffers {
        val vb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vb.put(verts).position(0)
        val ib = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        ib.put(indices).position(0)
        return MeshBuffers(vb, ib, indices.size, indices.size / 3)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("Gpu3DStress", "Shader compile error ($type): ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private fun buildProgram(vs: String, fs: String): Int {
        val v = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        if (v == 0 || f == 0) return 0
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, v)
        GLES20.glAttachShader(p, f)
        GLES20.glLinkProgram(p)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("Gpu3DStress", "Program link error: ${GLES20.glGetProgramInfoLog(p)}")
            GLES20.glDeleteShader(v)
            GLES20.glDeleteShader(f)
            GLES20.glDeleteProgram(p)
            return 0
        }
        GLES20.glDeleteShader(v)
        GLES20.glDeleteShader(f)
        return p
    }

    companion object {
        private const val VERTEX_SHADER = """
            precision highp float;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform float uTime;
            uniform float uWaveAmp;
            varying vec3 vWorldPos;
            varying vec3 vNormal;

            void main() {
                float w1 = sin(aPosition.x * 1.4 + uTime * 2.4) * cos(aPosition.z * 1.4 - uTime * 1.9);
                float w2 = sin((aPosition.x + aPosition.z) * 2.2 - uTime * 3.1) * 0.45;
                vec3 displaced = aPosition + aNormal * ((w1 + w2) * uWaveAmp);
                vec4 worldPos = uModelMatrix * vec4(displaced, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                gl_Position = uMvpMatrix * vec4(displaced, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            uniform float uTime;
            uniform vec3 uBaseColor;
            uniform float uShaderIters;
            uniform vec3 uCameraPos;

            void main() {
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);

                float proc = 0.0;
                vec3 p = vWorldPos * 1.65;
                for (int i = 0; i < 8; i++) {
                    float fi = float(i + 1);
                    if (fi <= uShaderIters) {
                        p = vec3(
                            sin(p.y * 1.3 + uTime * 0.7 + fi) + cos(p.z * 1.1),
                            cos(p.z * 1.4 - uTime * 0.6) + sin(p.x * 1.2 + fi),
                            sin(p.x * 1.5 + uTime * 0.5) - cos(p.y * 1.3)
                        );
                        proc += dot(p, N) / (fi * 1.8);
                    }
                }

                vec3 perturbedN = normalize(N + vec3(sin(proc * 3.0), cos(proc * 3.0), sin(proc * 2.0)) * 0.18);

                vec3 light1Pos = vec3(cos(uTime * 1.1) * 6.0, 4.5, sin(uTime * 1.1) * 6.0);
                vec3 light2Pos = vec3(-sin(uTime * 0.8) * 6.0, -2.5, cos(uTime * 0.8) * 6.0);
                vec3 light3Pos = vec3(0.0, 5.5, 0.0);

                vec3 L1 = normalize(light1Pos - vWorldPos);
                vec3 L2 = normalize(light2Pos - vWorldPos);
                vec3 L3 = normalize(light3Pos - vWorldPos);

                float d1 = max(dot(perturbedN, L1), 0.0);
                float d2 = max(dot(perturbedN, L2), 0.0);
                float d3 = max(dot(perturbedN, L3), 0.0);

                vec3 H1 = normalize(L1 + V);
                vec3 H2 = normalize(L2 + V);
                float s1 = pow(max(dot(perturbedN, H1), 0.0), 40.0);
                float s2 = pow(max(dot(perturbedN, H2), 0.0), 28.0);

                float fresnel = pow(1.0 - max(dot(perturbedN, V), 0.0), 2.6);

                vec3 surfaceCol = mix(uBaseColor, vec3(0.14, 0.88, 0.76), clamp(proc * 0.35 + 0.35, 0.0, 1.0));
                vec3 color = surfaceCol * 0.24;
                color += surfaceCol * d1 * vec3(0.95, 0.98, 1.0) * 0.95;
                color += surfaceCol * d2 * vec3(1.0, 0.74, 0.38) * 0.65;
                color += surfaceCol * d3 * vec3(0.38, 0.68, 1.0) * 0.45;
                color += vec3(0.92, 0.96, 1.0) * s1 * 0.95;
                color += vec3(1.0, 0.84, 0.48) * s2 * 0.60;
                color += vec3(0.30, 0.68, 1.0) * fresnel * 0.75;

                float dist = length(uCameraPos - vWorldPos);
                float fog = clamp((dist - 6.0) / 18.0, 0.0, 1.0);
                vec3 bg = vec3(0.035, 0.047, 0.075);
                gl_FragColor = vec4(mix(color, bg, fog), 1.0);
            }
        """
    }
}
