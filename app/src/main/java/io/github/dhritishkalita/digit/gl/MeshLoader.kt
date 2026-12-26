package io.github.dhritishkalita.digit.gl

import android.content.Context
import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer

class LoadedMesh(
    val vertexCount: Int,
    val indexCount: Int,
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val vao: Int,
    val vbos: IntArray,
    val edgeVao: Int = 0,
    val edgeCount: Int = 0,
    val edgeVbo: Int = 0
) {
    val width: Float get() = (maxX - minX).coerceAtLeast(0.15f)
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f

    fun dispose() {
        if (vao != 0) GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
        if (vbos.isNotEmpty()) GLES30.glDeleteBuffers(vbos.size, vbos, 0)
        if (edgeVao != 0) GLES30.glDeleteVertexArrays(1, intArrayOf(edgeVao), 0)
        if (edgeVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(edgeVbo), 0)
    }
}

/** Loads Digit.'s compact original DGT1 beveled binary glyph meshes & crease edges. */
class MeshLoader(private val context: Context) {

    fun loadGlyph(key: String): LoadedMesh? {
        val raw = try {
            context.assets.open("meshes/$key.mesh").use { it.readBytes() }
        } catch (_: Exception) {
            return null
        }
        if (raw.size < 36) return null
        val buf = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
        val magic = String(byteArrayOf(buf.get(), buf.get(), buf.get(), buf.get()), Charsets.US_ASCII)
        if (magic != "DGT1") return null

        val vc = buf.int
        val ic = buf.int
        val minX = buf.float
        val minY = buf.float
        val minZ = buf.float
        val maxX = buf.float
        val maxY = buf.float
        val maxZ = buf.float

        val posBytes = vc * 3 * 4
        val normBytes = vc * 3 * 4
        val uvBytes = vc * 2 * 4
        val idxBytes = ic * 4
        if (vc <= 0 || ic <= 0 || raw.size < 36 + posBytes + normBytes + uvBytes + idxBytes) return null

        var offset = 36
        fun sliceFloat(len: Int): FloatBuffer {
            val fb = ByteBuffer.allocateDirect(len).order(ByteOrder.nativeOrder())
            fb.put(raw, offset, len).flip()
            offset += len
            return fb.asFloatBuffer()
        }

        val posBuf = sliceFloat(posBytes)
        val normBuf = sliceFloat(normBytes)
        val uvBuf = sliceFloat(uvBytes)

        val idxDirect = ByteBuffer.allocateDirect(idxBytes).order(ByteOrder.nativeOrder())
        idxDirect.put(raw, offset, idxBytes).flip()
        val idxBuf: IntBuffer = idxDirect.asIntBuffer()

        val vaoArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        val vao = vaoArr[0]
        val vbos = IntArray(4)
        GLES30.glGenBuffers(4, vbos, 0)

        GLES30.glBindVertexArray(vao)
        uploadAttr(0, 3, vbos[0], posBuf, posBytes)
        uploadAttr(1, 3, vbos[1], normBuf, normBytes)
        uploadAttr(2, 2, vbos[2], uvBuf, uvBytes)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, vbos[3])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, idxBytes, idxBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindVertexArray(0)

        var edgeVao = 0
        var edgeVbo = 0
        var edgeCount = 0
        val edgeBytes = try {
            context.assets.open("meshes/$key.edges").use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
        if (edgeBytes != null && edgeBytes.size >= 4) {
            val eb = ByteBuffer.wrap(edgeBytes).order(ByteOrder.LITTLE_ENDIAN)
            val count = eb.int
            if (count > 0 && edgeBytes.size >= 4 + count * 4) {
                val direct = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
                direct.put(edgeBytes, 4, count * 4).flip()
                val eVaoArr = IntArray(1); GLES30.glGenVertexArrays(1, eVaoArr, 0); edgeVao = eVaoArr[0]
                val eVboArr = IntArray(1); GLES30.glGenBuffers(1, eVboArr, 0); edgeVbo = eVboArr[0]
                GLES30.glBindVertexArray(edgeVao)
                GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbos[0])
                GLES30.glEnableVertexAttribArray(0)
                GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 0, 0)
                GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, edgeVbo)
                GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, count * 4, direct.asIntBuffer(), GLES30.GL_STATIC_DRAW)
                GLES30.glBindVertexArray(0)
                edgeCount = count
            }
        }

        return LoadedMesh(vc, ic, minX, minY, minZ, maxX, maxY, maxZ, vao, vbos, edgeVao, edgeCount, edgeVbo)
    }

    private fun uploadAttr(index: Int, size: Int, vbo: Int, data: FloatBuffer, bytes: Int) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, bytes, data, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(index)
        GLES30.glVertexAttribPointer(index, size, GLES30.GL_FLOAT, false, 0, 0)
    }
}
