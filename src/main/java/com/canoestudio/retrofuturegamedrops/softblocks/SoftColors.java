package com.canoestudio.retrofuturegamedrops.softblocks;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.item.EnumDyeColor;

import java.util.Arrays;

public final class SoftColors {

    private SoftColors() {
    }

    public static String modern(EnumDyeColor color) {
        return color == EnumDyeColor.SILVER ? "light_gray" : color.getName();
    }

    static EnumDyeColor[] range(int first, int count) {
        return Arrays.copyOfRange(EnumDyeColor.values(), first, first + count);
    }

    static PropertyEnum<EnumDyeColor> property(EnumDyeColor[] colors) {
        return PropertyEnum.create("color", EnumDyeColor.class, Arrays.asList(colors));
    }

    static int indexOf(EnumDyeColor[] colors, EnumDyeColor color) {
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] == color) {
                return i;
            }
        }
        return -1;
    }
}
