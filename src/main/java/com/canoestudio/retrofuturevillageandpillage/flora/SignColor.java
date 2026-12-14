package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import javax.annotation.Nullable;

public final class SignColor {

    private static final String KEY = RetroFutureVillageAndPillage.MOD_ID + ":Color";

    private static final int[] TEXT_COLORS = {
            0xFFFFFF, 0xFF681F, 0xFF00FF, 0x9AC0CD,
            0xFFFF00, 0xBFFF00, 0xFF69B4, 0x808080,
            0xD3D3D3, 0x00FFFF, 0xA020F0, 0x0000FF,
            0x8B4513, 0x00FF00, 0xFF0000, 0x000000,
    };

    private SignColor() {
    }

    public static EnumDyeColor get(TileEntity sign) {
        EnumDyeColor color = parse(sign.getTileData().getString(KEY));
        return color == null ? EnumDyeColor.BLACK : color;
    }

    public static boolean set(TileEntity sign, EnumDyeColor color) {
        if (get(sign) == color) {
            return false;
        }
        NBTTagCompound data = sign.getTileData();
        if (color == EnumDyeColor.BLACK) {
            data.removeTag(KEY);
        } else {
            data.setString(KEY, color == EnumDyeColor.SILVER ? "light_gray" : color.getName());
        }
        return true;
    }

    public static int textColor(TileEntity sign) {
        EnumDyeColor color = get(sign);
        if (color == EnumDyeColor.BLACK) {
            return 0;
        }
        int rgb = TEXT_COLORS[color.getMetadata()];
        int r = (int) ((rgb >> 16 & 255) * 0.4D);
        int g = (int) ((rgb >> 8 & 255) * 0.4D);
        int b = (int) ((rgb & 255) * 0.4D);
        return (r << 16) | (g << 8) | b;
    }

    @Nullable
    private static EnumDyeColor parse(String name) {
        if (name.isEmpty()) {
            return null;
        }
        if ("light_gray".equals(name)) {
            return EnumDyeColor.SILVER;
        }
        for (EnumDyeColor color : EnumDyeColor.values()) {
            if (color.getName().equals(name)) {
                return color;
            }
        }
        return null;
    }
}
