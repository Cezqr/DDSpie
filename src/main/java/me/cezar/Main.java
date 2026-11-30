package me.cezar;

import me.cezar.dds.DirectDrawSurface;
import me.cezar.dds.Header;

import javax.swing.*;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class Main
{

    static void main()
    {
        DirectDrawSurface dds = null;

        try (InputStream stream = Main.class.getResourceAsStream("/rafale_c_f3_n.dds"))
        {
            if (stream == null) return;
            byte[] rawBuf = stream.readAllBytes();
            ByteBuffer buf = ByteBuffer.wrap(rawBuf);
            buf.order(ByteOrder.LITTLE_ENDIAN);

            dds = new DirectDrawSurface(buf);
        }
        catch (Exception e) {
            e.printStackTrace();
        }

        if (dds == null) return;

        Header h = dds.header;

        IO.println("Compression code: " + dds.compression);
        IO.println("Dimensions: " + h.dwWidth + " x " + h.dwHeight);
        IO.println("Surface size: " + ((int)(dds.pixels.length / 1e4)) / 100f + "MB");
    }

}
