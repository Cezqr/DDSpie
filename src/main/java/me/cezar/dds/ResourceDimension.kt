package me.cezar.dds

import java.util.HashMap

enum class ResourceDimension

    (private val value: Int) {
    UNKNOWN(0),
    BUFFER(1),
    TEXTURE1D(2),
    TEXTURE2D(3),
    TEXTURE3D(4);

    companion object {
        private val BY_VALUE: MutableMap<Int?, ResourceDimension?> = HashMap<Int?, ResourceDimension?>()

        init {
            for (dimension in entries) {
                BY_VALUE[dimension.value] = dimension
            }
        }

        fun fromValue(value: Int): ResourceDimension {
            return BY_VALUE.getOrDefault(value, UNKNOWN)!!
        }
    }

}
