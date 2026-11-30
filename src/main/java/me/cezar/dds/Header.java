package me.cezar.dds;

import java.nio.ByteBuffer;

public class Header
{

    public int dwSize;
    public int dwFlags;
    public int dwHeight;
    public int dwWidth;
    public int dwPitchOrLinearSize;
    public int dwDepth;
    public int dwMipMapCount;
    public int[] dwReserved1 = new int[11];
    public PixelFormat ddspf;
    public int dwCaps;
    public int dwCaps2;
    public int dwCaps3;
    public int dwCaps4;
    public int dwReserved2;

    public Header(ByteBuffer buf)
    {
        dwSize = buf.getInt();
        dwFlags = buf.getInt();
        dwHeight = buf.getInt();
        dwWidth = buf.getInt();
        dwPitchOrLinearSize = buf.getInt();
        dwDepth = buf.getInt();
        dwMipMapCount = buf.getInt();
        for (int i = 0; i < 11; i++)
        {
            dwReserved1[i] = buf.getInt();
        }
        ddspf = new PixelFormat(buf);
        dwCaps = buf.getInt();
        dwCaps2 = buf.getInt();
        dwCaps3 = buf.getInt();
        dwCaps4 = buf.getInt();
        dwReserved2 = buf.getInt();
    }

}
