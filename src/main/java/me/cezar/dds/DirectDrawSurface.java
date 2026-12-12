package me.cezar.dds;

import org.lwjgl.BufferUtils;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import static org.lwjgl.opengl.ARBTextureCompressionBPTC.*;
import static org.lwjgl.opengl.ARBTextureCompressionRGTC.*;
import static org.lwjgl.opengl.EXTTextureCompressionS3TC.*;
import static org.lwjgl.opengl.EXTTextureSRGB.*;

public class DirectDrawSurface
{

    public static final int DDSD_CAPS        = 0x1;
    public static final int DDSD_HEIGHT      = 0x2;
    public static final int DDSD_WIDTH       = 0x4;
    public static final int DDSD_PITCH       = 0x8;
    public static final int DDSD_PIXELFORMAT = 0x1000;
    public static final int DDSD_MIPMAPCOUNT = 0x20000;
    public static final int DDSD_LINEARSIZE  = 0x80000;
    public static final int DDSD_DEPTH       = 0x800000;

    public static final int DDPF_ALPHAPIXELS = 0x1;
    public static final int DDPF_ALPHA       = 0x2;
    public static final int DDPF_FOURCC      = 0x4;
    public static final int DDPF_RGB         = 0x40;
    public static final int DDPF_YUV         = 0x200;
    public static final int DDPF_LUMINANCE   = 0x20000;

    public static final int DDSCAPS_COMPLEX  = 0x8;
    public static final int DDSCAPS_MIPMAP   = 0x400000;
    public static final int DDSCAPS_TEXTURE  = 0x1000;

    public static final int DDSCAPS2_CUBEMAP           = 0x200;
    public static final int DDSCAPS2_CUBEMAP_POSITIVEX = 0x400;
    public static final int DDSCAPS2_CUBEMAP_NEGATIVEX = 0x800;
    public static final int DDSCAPS2_CUBEMAP_POSITIVEY = 0x1000;
    public static final int DDSCAPS2_CUBEMAP_NEGATIVEY = 0x2000;
    public static final int DDSCAPS2_CUBEMAP_POSITIVEZ = 0x4000;
    public static final int DDSCAPS2_CUBEMAP_NEGATIVEZ = 0x8000;
    public static final int DDSCAPS2_VOLUME            = 0x200000;

    static final int DDS_RESOURCE_MISC_TEXTURECUBE = 0x4;

    static final int DDS_ALPHA_MODE_UNKNOWN       = 0x0;
    static final int DDS_ALPHA_MODE_STRAIGHT      = 0x1;
    static final int DDS_ALPHA_MODE_PREMULTIPLIED = 0x2;
    static final int DDS_ALPHA_MODE_OPAQUE        = 0x3;
    static final int DDS_ALPHA_MODE_CUSTOM        = 0x4;

    int height;
    int width;
    int depth;
    int mipmapCount;
    String code;

    DXGIFormat dxgiFormat = DXGIFormat.UNKNOWN;
    ResourceDimension resourceDimension = ResourceDimension.UNKNOWN;
    int elementCount;
    int alphaMode;
    boolean isCubemap;

    public String compression;
    public ByteBuffer mainSurface;
    public int glFormat;

    public DirectDrawSurface(ByteBuffer buf)
    {
        if (buf.remaining() < 128)
        {
            IO.println("Header is too small");
            return;
        }

        int magic = buf.getInt();
        if (magic != 0x20534444)
        {
            IO.println("Magic number mismatch");
            return;
        }

        if (buf.getInt() != 124)
        {
            IO.println("Header dwSize is not 124");
            return;
        }

        int flags = buf.getInt();
        boolean isCapsValid = (flags & DDSD_CAPS) == DDSD_CAPS;
        boolean isHeightValid = (flags & DDSD_HEIGHT) == DDSD_HEIGHT;
        boolean isWidthValid = (flags & DDSD_WIDTH) == DDSD_WIDTH;
        boolean isPitchValid = (flags & DDSD_PITCH) == DDSD_PITCH;
        boolean isPixelFormatValid = (flags & DDSD_PIXELFORMAT) == DDSD_PIXELFORMAT;
        boolean isMipmapCountValid = (flags & DDSD_MIPMAPCOUNT) == DDSD_MIPMAPCOUNT;
        boolean isLinearSizeValid = (flags & DDSD_LINEARSIZE) == DDSD_LINEARSIZE;
        boolean isDepthValid = (flags & DDSD_DEPTH) == DDSD_DEPTH;

        height = buf.getInt();
        width = buf.getInt();

        int pitchOrLinearSize = buf.getInt();

        depth = buf.getInt();
        mipmapCount = buf.getInt();

        int[] reserved = new int[11];
        for (int i = 0; i < 11; i++)
        {
            reserved[i] = buf.getInt();
        }

        if (buf.getInt() != 32)
        {
            IO.println("PixelFormat dwSize is not 32");
            return;
        }

        int pixelFormatFlags = buf.getInt();
        boolean isAlphaValid = (pixelFormatFlags & DDPF_ALPHAPIXELS) == DDPF_ALPHAPIXELS;
        boolean isUncompressedAlphaValid = (pixelFormatFlags & DDPF_ALPHA) == DDPF_ALPHA;
        boolean isFourCCValid = (pixelFormatFlags & DDPF_FOURCC) == DDPF_FOURCC;
        boolean isUncompressedRGBValid = (pixelFormatFlags & DDPF_RGB) == DDPF_RGB;
        boolean isUncompressedYUVValid = (pixelFormatFlags & DDPF_YUV) == DDPF_YUV;
        boolean isUncompressedLuminanceValid = (pixelFormatFlags & DDPF_LUMINANCE) == DDPF_LUMINANCE;

        byte[] fourCC = new byte[4];
        buf.get(fourCC, 0, 4);
        code = new String(fourCC, StandardCharsets.US_ASCII);

        int pixelFormatRGBBitCount = buf.getInt();
        int pixelFormatRedBitMask = buf.getInt();
        int pixelFormatGreenBitMask = buf.getInt();
        int pixelFormatBlueBitMask = buf.getInt();
        int pixelFormatAlphaBitMask = buf.getInt();

        int caps = buf.getInt();
        boolean isComplexValid = (caps & DDSCAPS_COMPLEX) == DDSCAPS_COMPLEX;
        boolean isMipmapValid = (caps & DDSCAPS_MIPMAP) == DDSCAPS_MIPMAP;
        boolean isTextureValid = (caps & DDSCAPS_TEXTURE) == DDSCAPS_TEXTURE;

        int caps2 = buf.getInt();
        boolean isCubemapValid = (caps2 & DDSCAPS2_CUBEMAP) == DDSCAPS2_CUBEMAP;
        boolean isCubemapPositiveXValid = (caps2 & DDSCAPS2_CUBEMAP_POSITIVEX) == DDSCAPS2_CUBEMAP_POSITIVEX;
        boolean isCubemapNegativeXValid = (caps2 & DDSCAPS2_CUBEMAP_NEGATIVEX) == DDSCAPS2_CUBEMAP_NEGATIVEX;
        boolean isCubemapPositiveYValid = (caps2 & DDSCAPS2_CUBEMAP_POSITIVEY) == DDSCAPS2_CUBEMAP_POSITIVEY;
        boolean isCubemapNegativeYValid = (caps2 & DDSCAPS2_CUBEMAP_NEGATIVEY) == DDSCAPS2_CUBEMAP_NEGATIVEY;
        boolean isCubemapPositiveZValid = (caps2 & DDSCAPS2_CUBEMAP_POSITIVEZ) == DDSCAPS2_CUBEMAP_POSITIVEZ;
        boolean isCubemapNegativeZValid = (caps2 & DDSCAPS2_CUBEMAP_NEGATIVEZ) == DDSCAPS2_CUBEMAP_NEGATIVEZ;
        boolean isVolumeValid = (caps2 & DDSCAPS2_VOLUME) == DDSCAPS2_VOLUME;

        int caps3 = buf.getInt();
        int caps4 = buf.getInt();
        int reserved1 = buf.getInt();

        if (code.equals("DX10"))
        {
            if (buf.remaining() < 20)
            {
                IO.println("HeaderDXT10 is too small");
                return;
            }

            dxgiFormat = DXGIFormat.fromValue(buf.getInt());
            resourceDimension = ResourceDimension.fromValue(buf.getInt());

            int miscFlag = buf.getInt();
            isCubemap = (miscFlag & DDS_RESOURCE_MISC_TEXTURECUBE) == DDS_RESOURCE_MISC_TEXTURECUBE;

            elementCount = buf.getInt();

            int miscFlags2 = buf.getInt() & 0x7;
            alphaMode = switch (miscFlags2)
            {
                case DDS_ALPHA_MODE_UNKNOWN -> DDS_ALPHA_MODE_UNKNOWN;
                case DDS_ALPHA_MODE_STRAIGHT -> DDS_ALPHA_MODE_STRAIGHT;
                case DDS_ALPHA_MODE_PREMULTIPLIED -> DDS_ALPHA_MODE_PREMULTIPLIED;
                case DDS_ALPHA_MODE_OPAQUE -> DDS_ALPHA_MODE_OPAQUE;
                case DDS_ALPHA_MODE_CUSTOM -> DDS_ALPHA_MODE_CUSTOM;
                default -> -1;
            };
        }

        compression = "Unknown";
        IO.println("Code: \"" + code + "\"");
        int blockSize = 16;

        switch (code)
        {
            case "DXT1":
                glFormat = GL_COMPRESSED_RGBA_S3TC_DXT1_EXT;
                compression = "BC1 (DXT1)";
                blockSize = 8;
                break;
            case "DXT3":
                glFormat = GL_COMPRESSED_RGBA_S3TC_DXT3_EXT;
                compression = "BC2 (DXT3)";
                break;
            case "DXT5":
                glFormat = GL_COMPRESSED_RGBA_S3TC_DXT5_EXT;
                compression = "BC3 (DXT5)";
                break;
            case "ATI1":
            case "BC4U":
                glFormat = GL_COMPRESSED_RED_RGTC1;
                compression = "BC4";
                blockSize = 8;
                break;
            case "BC4S":
                glFormat = GL_COMPRESSED_SIGNED_RED_RGTC1;
                compression = "BC4";
                blockSize = 8;
                break;
            case "ATI2":
            case "BC5U":
                glFormat = GL_COMPRESSED_RG_RGTC2;
                compression = "BC5";
                break;
            case "BC5S":
                glFormat = GL_COMPRESSED_SIGNED_RG_RGTC2;
                compression = "BC5";
                break;
            case "BC7 ":
            {
                glFormat = GL_COMPRESSED_RGBA_BPTC_UNORM_ARB;
                compression = "BC7";
                break;
            }
            case "DX10":
            {
                IO.println("DXGIFormat: " + dxgiFormat);

                switch (dxgiFormat)
                {
                    case BC1_TYPELESS:
                    case BC1_UNORM:
                        glFormat = GL_COMPRESSED_RGBA_S3TC_DXT1_EXT;
                        compression = "BC1 (DXT1)";
                        blockSize = 8;
                        break;
                    case BC1_UNORM_SRGB:
                        glFormat = GL_COMPRESSED_SRGB_ALPHA_S3TC_DXT1_EXT;
                        compression = "BC1 (DXT1)";
                        blockSize = 8;
                        break;
                    case BC2_TYPELESS:
                    case BC2_UNORM:
                        glFormat = GL_COMPRESSED_RGBA_S3TC_DXT3_EXT;
                        compression = "BC2 (DXT3)";
                        break;
                    case BC2_UNORM_SRGB:
                        glFormat = GL_COMPRESSED_SRGB_ALPHA_S3TC_DXT3_EXT;
                        compression = "BC2 (DXT3)";
                        break;
                    case BC3_TYPELESS:
                    case BC3_UNORM:
                        glFormat = GL_COMPRESSED_RGBA_S3TC_DXT5_EXT;
                        compression = "BC3 (DXT5)";
                        break;
                    case BC3_UNORM_SRGB:
                        glFormat = GL_COMPRESSED_SRGB_ALPHA_S3TC_DXT5_EXT;
                        compression = "BC3 (DXT5)";
                        break;
                    case BC4_TYPELESS:
                    case BC4_UNORM:
                        glFormat = GL_COMPRESSED_RED_RGTC1;
                        compression = "BC4";
                        blockSize = 8;
                        break;
                    case BC4_SNORM:
                        glFormat = GL_COMPRESSED_SIGNED_RED_RGTC1;
                        compression = "BC4";
                        blockSize = 8;
                        break;
                    case BC5_TYPELESS:
                    case BC5_UNORM:
                        glFormat = GL_COMPRESSED_RG_RGTC2;
                        compression = "BC5";
                        break;
                    case BC5_SNORM:
                        glFormat = GL_COMPRESSED_SIGNED_RG_RGTC2;
                        compression = "BC5";
                        break;
                    case BC6H_TYPELESS:
                    case BC6H_UF16:
                        glFormat = GL_COMPRESSED_RGB_BPTC_UNSIGNED_FLOAT_ARB;
                        compression = "BC6H";
                        break;
                    case BC6H_SF16:
                        glFormat = GL_COMPRESSED_RGB_BPTC_SIGNED_FLOAT_ARB;
                        compression = "BC6H";
                        break;
                    case BC7_TYPELESS:
                    case BC7_UNORM:
                        glFormat = GL_COMPRESSED_RGBA_BPTC_UNORM_ARB;
                        compression = "BC7";
                        break;
                    case BC7_UNORM_SRGB:
                        glFormat = GL_COMPRESSED_SRGB_ALPHA_BPTC_UNORM_ARB;
                        compression = "BC7";
                        break;
                    default:
                        IO.println("Unsupported DXGI format: " + dxgiFormat);
                        return;
                }

                break;
            }
        }

        int textureSize = Math.max(1, (width + 3) / 4) * Math.max(1, (height + 3) / 4) * blockSize;
        mainSurface = BufferUtils.createByteBuffer(textureSize).put(0, buf, buf.position(), textureSize);
    }

    public int getHeight()
    {
        return this.height;
    }

    public int getWidth()
    {
        return this.width;
    }

}
