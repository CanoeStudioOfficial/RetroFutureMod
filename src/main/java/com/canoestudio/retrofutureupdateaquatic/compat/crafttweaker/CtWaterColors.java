package com.canoestudio.retrofutureupdateaquatic.compat.crafttweaker;

import com.canoestudio.retrofutureupdateaquatic.water.WaterColors;

import crafttweaker.CraftTweakerAPI;
import crafttweaker.IAction;
import crafttweaker.annotations.ZenRegister;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

@ZenRegister
@ZenClass("mods.retrofuture.WaterColors")
public final class CtWaterColors {

    private CtWaterColors() {
    }

    @ZenMethod
    public static void set(String biome, int water) {
        apply(biome, water, -1);
    }

    @ZenMethod
    public static void set(String biome, int water, int fog) {
        apply(biome, water, fog);
    }

    @ZenMethod
    public static void setFog(String biome, int fog) {
        apply(biome, -1, fog);
    }

    private static void apply(final String biome, final int water, final int fog) {
        if (biome == null || water < -1 || water > 0xFFFFFF || fog < -1 || fog > 0xFFFFFF) {
            CraftTweakerAPI.logError("mods.retrofuture.WaterColors: needs a biome id (or modid:*) and colors from 0x000000 to 0xFFFFFF.");
            return;
        }
        CraftTweakerAPI.apply(new IAction() {
            @Override
            public void apply() {
                try {
                    WaterColors.override(biome, water, fog);
                } catch (IllegalArgumentException e) {
                    CraftTweakerAPI.logError("mods.retrofuture.WaterColors: " + e.getMessage());
                }
            }

            @Override
            public String describe() {
                return "mods.retrofuture.WaterColors: " + biome + (water >= 0 ? " water " + hex(water) : "")
                        + (fog >= 0 ? " fog " + hex(fog) : "");
            }
        });
    }

    private static String hex(int color) {
        return String.format("0x%06X", color);
    }
}
