package me.cezar.dds;

import java.nio.ByteBuffer;

public class PixelFormat
{

    public int dwSize;
    public int dwFlags;
    public byte[] dwFourCC = new byte[4];
    public int dwRGBBitCount;
    public int dwRBitMask;
    public int dwGBitMask;
    public int dwBBitMask;
    public int dwABitMask;

    public PixelFormat(ByteBuffer buf)
    {
        dwSize = buf.getInt();
        dwFlags = buf.getInt();
        buf.get(dwFourCC, 0, 4);
        dwRGBBitCount = buf.getInt();
        dwRBitMask = buf.getInt();
        dwGBitMask = buf.getInt();
        dwBBitMask = buf.getInt();
        dwABitMask = buf.getInt();
    }

}
