package me.cezar.dds

import java.nio.ByteBuffer

class SurfaceHeaderExt(buf: ByteBuffer) {

    val dxgiFormat: DXGIFormat = DXGIFormat.fromValue(buf.getInt())
    val resourceDimension: ResourceDimension = ResourceDimension.fromValue(buf.getInt())
    val miscFlag: Int = buf.getInt()
    val arraySize: Int = buf.getInt()
    val miscFlags2: Int = buf.getInt()

    val isCubemap: Boolean get() = (miscFlag and DDS_RESOURCE_MISC_TEXTURECUBE) != 0

    val alphaMode: Int get() = miscFlags2 and DDS_ALPHA_MODE_MASK

    val isAlphaModeUnknown: Boolean       get() = alphaMode == DDS_ALPHA_MODE_UNKNOWN
    val isAlphaModeStraight: Boolean      get() = alphaMode == DDS_ALPHA_MODE_STRAIGHT
    val isAlphaModePremultiplied: Boolean get() = alphaMode == DDS_ALPHA_MODE_PREMULTIPLIED
    val isAlphaModeOpaque: Boolean        get() = alphaMode == DDS_ALPHA_MODE_OPAQUE
    val isAlphaModeCustom: Boolean        get() = alphaMode == DDS_ALPHA_MODE_CUSTOM

    companion object {

        const val SIZE = 20
        const val DDS_RESOURCE_MISC_TEXTURECUBE = 0x4

        const val DDS_ALPHA_MODE_MASK = 0x7
        const val DDS_ALPHA_MODE_UNKNOWN = 0x0
        const val DDS_ALPHA_MODE_STRAIGHT = 0x1
        const val DDS_ALPHA_MODE_PREMULTIPLIED = 0x2
        const val DDS_ALPHA_MODE_OPAQUE = 0x3
        const val DDS_ALPHA_MODE_CUSTOM = 0x4

    }

}