package me.cezar.dds;

import java.nio.ByteBuffer;

public class HeaderDXT10
{

    public int dxgiFormat;
    public int resourceDimension;
    public int miscFlag;
    public int arraySize;
    public int miscFlags2;

    public HeaderDXT10(ByteBuffer buf)
    {
        dxgiFormat = buf.getInt();
        resourceDimension = buf.getInt();
        miscFlag = buf.getInt();
        arraySize = buf.getInt();
        miscFlags2 = buf.getInt();
    }

}
