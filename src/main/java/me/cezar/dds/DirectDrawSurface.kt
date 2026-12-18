package me.cezar.dds

import me.cezar.dds.DXGIFormat.*
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.ARBTextureCompressionBPTC.*
import org.lwjgl.opengl.ARBTextureCompressionRGTC.*
import org.lwjgl.opengl.EXTTextureCompressionS3TC.*
import org.lwjgl.opengl.EXTTextureSRGB.*
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min

class DirectDrawSurface(buf: ByteBuffer) {

    val header: SurfaceHeader
    val headerExt: SurfaceHeaderExt?

    val isSupported: Boolean get() = glFormat != -1

    val format: String
    val glFormat: Int
    val blockSize: Int

    val surfaces: Array<ByteBuffer>
    val surfaceWidths: IntArray
    val surfaceHeights: IntArray
    val surfaceSizes: IntArray

    init {
        if (buf.remaining() < 4 + SurfaceHeader.SIZE) throw SurfaceException("Buffer too small for DDS header")

        val magic = buf.getInt()
        if (magic != SurfaceHeader.MAGIC) throw SurfaceException("Invalid DDS magic")

        val h = SurfaceHeader(buf)
        header = h

        headerExt = if (h.pixelFormat.fourCC == "DX10") {
            if (buf.remaining() < SurfaceHeaderExt.SIZE) throw SurfaceException("Buffer too small for DDS Header DX10")
            SurfaceHeaderExt(buf)
        } else {
            null
        }

        val info = resolveFormat(h.pixelFormat, headerExt)
        format = info.format
        glFormat = info.glFormat
        blockSize = info.blockSize

        val maxMips = run {
            var w = h.width
            var hh = h.height
            var count = 1
            while (w > 1 || hh > 1) {
                w = max(1, w shr 1)
                hh = max(1, hh shr 1)
                count++
            }
            count
        }

        val levelCount = when {
            h.mipMapCount > 0 -> min(h.mipMapCount, maxMips)
            h.isMipmapCountValid -> h.mipMapCount.coerceIn(1, maxMips)
            h.isComplex && h.isMipmap -> maxMips
            else -> 1
        }

        val available = buf.remaining()
        val sizes = IntArray(levelCount)
        val widths = IntArray(levelCount)
        val heights = IntArray(levelCount)

        var actual = 0
        var consumed = 0
        for (i in 0 until levelCount) {
            val w = max(1, h.width shr i)
            val hh = max(1, h.height shr i)
            val size = max(1, (w + 3) / 4) * max(1, (hh + 3) / 4) * blockSize
            if (consumed + size > available) break
            sizes[actual] = size
            widths[actual] = w
            heights[actual] = hh
            consumed += size
            actual++
        }

        val finalSizes = sizes.copyOf(actual)
        val finalWidths = widths.copyOf(actual)
        val finalHeights = heights.copyOf(actual)

        surfaceSizes = finalSizes
        surfaceWidths = finalWidths
        surfaceHeights = finalHeights

        surfaces = Array(actual) { i ->
            val size = finalSizes[i]
            val b = BufferUtils.createByteBuffer(size)
            b.put(0, buf, buf.position(), size)
            buf.position(buf.position() + size)
            b
        }
    }

    private data class FormatInfo(val format: String, val glFormat: Int, val blockSize: Int)

    private fun resolveFormat(pf: PixelFormat, dxt10: SurfaceHeaderExt?): FormatInfo {
        return if (pf.fourCC == "DX10") resolveDxgi(dxt10?.dxgiFormat ?: UNKNOWN)
        else resolveFourCC(pf.fourCC)
    }

    private fun resolveFourCC(fourCC: String): FormatInfo = when (fourCC) {
        "DXT1" -> FormatInfo("BC1 | DXT1", GL_COMPRESSED_RGBA_S3TC_DXT1_EXT, 8)
        "DXT3" -> FormatInfo("BC2 | DXT3", GL_COMPRESSED_RGBA_S3TC_DXT3_EXT, 16)
        "DXT5" -> FormatInfo("BC3 | DXT5", GL_COMPRESSED_RGBA_S3TC_DXT5_EXT, 16)
        "ATI1", "BC4U" -> FormatInfo("BC4 | ATI1", GL_COMPRESSED_RED_RGTC1, 8)
        "BC4S" -> FormatInfo("BC4", GL_COMPRESSED_SIGNED_RED_RGTC1, 8)
        "ATI2", "BC5U" -> FormatInfo("BC5 | ATI2", GL_COMPRESSED_RG_RGTC2, 16)
        "BC5S" -> FormatInfo("BC5", GL_COMPRESSED_SIGNED_RG_RGTC2, 16)
        "BC7 " -> FormatInfo("BC7", GL_COMPRESSED_RGBA_BPTC_UNORM_ARB, 16)
        else -> FormatInfo("Unknown", -1, 16)
    }

    private fun resolveDxgi(dxgi: DXGIFormat): FormatInfo = when (dxgi) {
        BC1_TYPELESS, BC1_UNORM -> FormatInfo("BC1 | DXT1", GL_COMPRESSED_RGBA_S3TC_DXT1_EXT, 8)
        BC1_UNORM_SRGB -> FormatInfo("BC1 | DXT1", GL_COMPRESSED_SRGB_ALPHA_S3TC_DXT1_EXT, 8)
        BC2_TYPELESS, BC2_UNORM -> FormatInfo("BC2 | DXT3", GL_COMPRESSED_RGBA_S3TC_DXT3_EXT, 16)
        BC2_UNORM_SRGB -> FormatInfo("BC2 | DXT3", GL_COMPRESSED_SRGB_ALPHA_S3TC_DXT3_EXT, 16)
        BC3_TYPELESS, BC3_UNORM -> FormatInfo("BC3 | DXT5", GL_COMPRESSED_RGBA_S3TC_DXT5_EXT, 16)
        BC3_UNORM_SRGB -> FormatInfo("BC3 | DXT5", GL_COMPRESSED_SRGB_ALPHA_S3TC_DXT5_EXT, 16)
        BC4_TYPELESS, BC4_UNORM -> FormatInfo("BC4 | ATI1", GL_COMPRESSED_RED_RGTC1, 8)
        BC4_SNORM -> FormatInfo("BC4", GL_COMPRESSED_SIGNED_RED_RGTC1, 8)
        BC5_TYPELESS, BC5_UNORM -> FormatInfo("BC5 | ATI2", GL_COMPRESSED_RG_RGTC2, 16)
        BC5_SNORM -> FormatInfo("BC5", GL_COMPRESSED_SIGNED_RG_RGTC2, 16)
        BC6H_TYPELESS, BC6H_UF16 -> FormatInfo("BC6H", GL_COMPRESSED_RGB_BPTC_UNSIGNED_FLOAT_ARB, 16)
        BC6H_SF16 -> FormatInfo("BC6H", GL_COMPRESSED_RGB_BPTC_SIGNED_FLOAT_ARB, 16)
        BC7_TYPELESS, BC7_UNORM -> FormatInfo("BC7", GL_COMPRESSED_RGBA_BPTC_UNORM_ARB, 16)
        BC7_UNORM_SRGB -> FormatInfo("BC7", GL_COMPRESSED_SRGB_ALPHA_BPTC_UNORM_ARB, 16)
        else -> FormatInfo("Unknown", -1, 16)
    }

}