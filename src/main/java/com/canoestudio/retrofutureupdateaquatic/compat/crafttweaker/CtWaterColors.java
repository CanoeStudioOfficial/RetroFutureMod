package com.canoestudio.retrofutureupdateaquatic.compat.crafttweaker;

import com.canoestudio.retrofutureupdateaquatic.water.WaterColors;

import crafttweaker.CraftTweakerAPI;
import crafttweaker.IAction;
import crafttweaker.annotations.ZenRegister;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/**
 * {@code mods.retrofuture.WaterColors}: a biome's water and underwater fog colors, ahead of the
 * {@code water.colorOverrides} config list and the built-in ones. RetroFutureCore's {@code docs/CRAFTTWEAKER.md}
 * has the guide.
 *
 * <pre>
 * mods.retrofuture.WaterColors.set("biomesoplenty:bayou", 0x4C6559, 0x232317);
 * mods.retrofuture.WaterColors.set("biomesoplenty:*", 0x3F76E4);   // water only, every Biomes O' Plenty biome
 * mods.retrofuture.WaterColors.setFog("minecraft:river", 0x0A0A40);
 * </pre>
 *
 * <p>Only CraftTweaker loads this class: it finds {@code @ZenRegister} classes itself, and nothing else in the mod
 * refers to it. Each change applies as the script runs (colors are looked up by id, so the biome need not exist
 * yet) and shows in {@code crafttweaker.log}. Nothing here is client-only; put the same script on every side.
 */
@ZenRegister
@ZenClass("mods.retrofuture.WaterColors")
public final class CtWaterColors {

    private CtWaterColors() {
    }

    /** Sets a biome's water color, or every biome of a mod's with {@code "modid:*"}. */
    @ZenMethod
    public static void set(String biome, int water) {
        apply(biome, water, -1);
    }

    /** Sets a biome's water and underwater fog colors. */
    @ZenMethod
    public static void set(String biome, int water, int fog) {
        apply(biome, water, fog);
    }

    /** Sets a biome's underwater fog color only. */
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
