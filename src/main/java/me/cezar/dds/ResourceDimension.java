package me.cezar.dds;

import java.util.HashMap;
import java.util.Map;

public enum ResourceDimension
{

    UNKNOWN( 0),
    BUFFER(1),
    TEXTURE1D(2),
    TEXTURE2D(3),
    TEXTURE3D(4);

    private static final Map<Integer, ResourceDimension> BY_VALUE = new HashMap<>();

    static {
        for (ResourceDimension dimension : values()) {
            BY_VALUE.put(dimension.value, dimension);
        }
    }

    private final int value;

    ResourceDimension(int value) {
        this.value = value;
    }

    public static ResourceDimension fromValue(int value) {
        return BY_VALUE.getOrDefault(value, UNKNOWN);
    }

}
