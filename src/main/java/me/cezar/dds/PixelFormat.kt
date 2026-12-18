package me.cezar.dds

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

class PixelFormat(buf: ByteBuffer) {

    val size: Int = buf.getInt()
    val flags: Int = buf.getInt()
    private val fourCCBytes: ByteArray = ByteArray(4).also { buf.get(it) }
    val fourCC: String = String(fourCCBytes, StandardCharsets.US_ASCII)
    val rgbBitCount: Int = buf.getInt()
    val rBitMask: Int = buf.getInt()
    val gBitMask: Int = buf.getInt()
    val bBitMask: Int = buf.getInt()
    val aBitMask: Int = buf.getInt()

    val isAlphaPixels: Boolean get() = (flags and DDPF_ALPHAPIXELS) != 0
    val isAlpha: Boolean get() = (flags and DDPF_ALPHA) != 0
    val isFourCC: Boolean get() = (flags and DDPF_FOURCC) != 0
    val isRGB: Boolean get() = (flags and DDPF_RGB) != 0
    val isYUV: Boolean get() = (flags and DDPF_YUV) != 0
    val isLuminance: Boolean get() = (flags and DDPF_LUMINANCE) != 0

    companion object {

        const val SIZE = 32

        const val DDPF_ALPHAPIXELS = 0x1
        const val DDPF_ALPHA = 0x2
        const val DDPF_FOURCC = 0x4
        const val DDPF_RGB = 0x40
        const val DDPF_YUV = 0x200
        const val DDPF_LUMINANCE = 0x20000

    }

}