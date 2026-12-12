package me.cezar;

import me.cezar.dds.DirectDrawSurface;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class Main
{

    static void main(String[] args)
    {
        DirectDrawSurface dds = null;

        try (InputStream stream = Main.class.getResourceAsStream("/t_80_gun_n.dds"))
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

        IO.println("Compression: " + dds.compression);
        IO.println("Dimensions: " + dds.getWidth() + "x" + dds.getHeight());
        IO.println("Size: " + dds.mainSurface.capacity() + "B");

        Viewer viewer = new Viewer(dds);
        viewer.run();
    }

}
