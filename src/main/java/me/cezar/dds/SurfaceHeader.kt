package me.cezar.dds

import java.nio.ByteBuffer

class SurfaceHeader(buf: ByteBuffer) {

    val size: Int = buf.getInt()
    val flags: Int = buf.getInt()
    val height: Int = buf.getInt()
    val width: Int = buf.getInt()
    val pitchOrLinearSize: Int = buf.getInt()
    val depth: Int = buf.getInt()
    val mipMapCount: Int = buf.getInt()
    val reserved1: IntArray = IntArray(11) { buf.getInt() }
    val pixelFormat: PixelFormat = PixelFormat(buf)
    val caps: Int = buf.getInt()
    val caps2: Int = buf.getInt()
    val caps3: Int = buf.getInt()
    val caps4: Int = buf.getInt()
    val reserved2: Int = buf.getInt()

    // ----- dwFlags -----
    val isCapsValid: Boolean get() = (flags and DDSD_CAPS) != 0
    val isHeightValid: Boolean get() = (flags and DDSD_HEIGHT) != 0
    val isWidthValid: Boolean get() = (flags and DDSD_WIDTH) != 0
    val isPitchValid: Boolean get() = (flags and DDSD_PITCH) != 0
    val isPixelFormatValid: Boolean get() = (flags and DDSD_PIXELFORMAT) != 0
    val isMipmapCountValid: Boolean get() = (flags and DDSD_MIPMAPCOUNT) != 0
    val isLinearSizeValid: Boolean get() = (flags and DDSD_LINEARSIZE) != 0
    val isDepthValid: Boolean get() = (flags and DDSD_DEPTH) != 0

    // ----- dwCaps -----
    val isComplex: Boolean get() = (caps and DDSCAPS_COMPLEX) != 0
    val isMipmap: Boolean get() = (caps and DDSCAPS_MIPMAP) != 0
    val isTexture: Boolean get() = (caps and DDSCAPS_TEXTURE) != 0

    // ----- dwCaps2: cubemap -----
    val isCubemap: Boolean get() = (caps2 and DDSCAPS2_CUBEMAP) != 0
    val isCubemapPositiveX: Boolean get() = (caps2 and DDSCAPS2_CUBEMAP_POSITIVEX) != 0
    val isCubemapNegativeX: Boolean get() = (caps2 and DDSCAPS2_CUBEMAP_NEGATIVEX) != 0
    val isCubemapPositiveY: Boolean get() = (caps2 and DDSCAPS2_CUBEMAP_POSITIVEY) != 0
    val isCubemapNegativeY: Boolean get() = (caps2 and DDSCAPS2_CUBEMAP_NEGATIVEY) != 0
    val isCubemapPositiveZ: Boolean get() = (caps2 and DDSCAPS2_CUBEMAP_POSITIVEZ) != 0
    val isCubemapNegativeZ: Boolean get() = (caps2 and DDSCAPS2_CUBEMAP_NEGATIVEZ) != 0
    val isCubemapAllFaces: Boolean
        get() = (caps2 and DDSCAPS2_CUBEMAP_ALLFACES) == DDSCAPS2_CUBEMAP_ALLFACES

    val isVolume: Boolean get() = (caps2 and DDSCAPS2_VOLUME) != 0

    companion object {
        const val SIZE = 124
        const val MAGIC = 0x20534444 // "DDS "

        // dwFlags
        const val DDSD_CAPS = 0x1
        const val DDSD_HEIGHT = 0x2
        const val DDSD_WIDTH = 0x4
        const val DDSD_PITCH = 0x8
        const val DDSD_PIXELFORMAT = 0x1000
        const val DDSD_MIPMAPCOUNT = 0x20000
        const val DDSD_LINEARSIZE = 0x80000
        const val DDSD_DEPTH = 0x800000

        // dwCaps
        const val DDSCAPS_COMPLEX = 0x8
        const val DDSCAPS_TEXTURE = 0x1000
        const val DDSCAPS_MIPMAP = 0x400000

        // dwCaps2
        const val DDSCAPS2_CUBEMAP = 0x200
        const val DDSCAPS2_CUBEMAP_POSITIVEX = 0x400
        const val DDSCAPS2_CUBEMAP_NEGATIVEX = 0x800
        const val DDSCAPS2_CUBEMAP_POSITIVEY = 0x1000
        const val DDSCAPS2_CUBEMAP_NEGATIVEY = 0x2000
        const val DDSCAPS2_CUBEMAP_POSITIVEZ = 0x4000
        const val DDSCAPS2_CUBEMAP_NEGATIVEZ = 0x8000
        const val DDSCAPS2_CUBEMAP_ALLFACES = DDSCAPS2_CUBEMAP or
                DDSCAPS2_CUBEMAP_POSITIVEX or DDSCAPS2_CUBEMAP_NEGATIVEX or
                DDSCAPS2_CUBEMAP_POSITIVEY or DDSCAPS2_CUBEMAP_NEGATIVEY or
                DDSCAPS2_CUBEMAP_POSITIVEZ or DDSCAPS2_CUBEMAP_NEGATIVEZ

        const val DDSCAPS2_VOLUME = 0x200000
    }
}