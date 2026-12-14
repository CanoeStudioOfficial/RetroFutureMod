package com.canoestudio.retrofuturetrickytrials.decor;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.BannerPattern;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import javax.annotation.Nullable;

final class Patterns {

    private Patterns() {
    }

    @Nullable
    static BannerPattern add(String constant, String file, String hash) {
        for (BannerPattern pattern : BannerPattern.values()) {
            if (constant.equals(pattern.name()) || file.equals(fileName(pattern))) {
                return pattern;
            }
        }
        try {
            return EnumHelper.addEnum(BannerPattern.class, constant, new Class<?>[] {String.class, String.class}, file, hash);
        } catch (RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.error("Could not add the {} banner pattern; it will be missing.", file, e);
            return null;
        }
    }

    static String fileName(BannerPattern pattern) {
        return ObfuscationReflectionHelper.getPrivateValue(BannerPattern.class, pattern, "field_191014_N");
    }

    static void setGridItem(BannerPattern pattern, ItemStack item) {
        ObfuscationReflectionHelper.setPrivateValue(BannerPattern.class, pattern, item, "field_191017_Q");
    }
}
