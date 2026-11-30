package me.cezar.dds;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class DirectDrawSurface
{

    public Header header;
    public HeaderDXT10 headerDXT10;

    public String compression;
    public byte[] pixels;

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

        header = new Header(buf);

        PixelFormat pf = header.ddspf;
        compression = new String(pf.dwFourCC, StandardCharsets.US_ASCII);

        int blockSize = 16;

        switch (compression)
        {
            case "DXT1":
                blockSize = 8;
                break;
            case "DX10":
            {
                if (buf.remaining() < 20)
                {
                    IO.println("HeaderDXT10 is too small");
                }

                headerDXT10 = new HeaderDXT10(buf);
            }
        }

        int textureSize = Math.max(1, (header.dwWidth + 3) / 4) * Math.max(1, (header.dwHeight + 3) / 4) * blockSize;
        pixels = new byte[textureSize];
        buf.get(pixels, 0, textureSize);
    }

}
