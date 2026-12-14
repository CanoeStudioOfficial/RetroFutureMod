package com.canoestudio.retrofuturecore.worldgen;

import com.canoestudio.retrofuturecore.structure.Structures;

import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.FlatGeneratorInfo;
import net.minecraft.world.gen.FlatLayerInfo;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

public final class FlatWorlds {

    public static final String DECORATION = "decoration";
    public static final String VILLAGE = "village";
    public static final String STRONGHOLD = "stronghold";
    public static final String MINESHAFT = "mineshaft";
    public static final String TEMPLES = "biome_1";
    public static final String MONUMENT = "oceanmonument";
    public static final String DUNGEON = "dungeon";
    public static final String LAKE = "lake";
    public static final String LAVA_LAKE = "lava_lake";

    private static final Map<World, FlatGeneratorInfo> INFO = new WeakHashMap<World, FlatGeneratorInfo>();

    private FlatWorlds() {
    }

    public static boolean isFlat(@Nullable World world) {
        return world != null && world.provider != null && world.getWorldInfo() != null
                && world.getWorldInfo().getTerrainType() == WorldType.FLAT
                && world.provider.getDimensionType() == DimensionType.OVERWORLD;
    }

    @Nullable
    public static synchronized FlatGeneratorInfo info(@Nullable World world) {
        if (!isFlat(world)) {
            return null;
        }
        FlatGeneratorInfo info = INFO.get(world);
        if (info == null) {
            info = FlatGeneratorInfo.createFlatGeneratorFromString(world.getWorldInfo().getGeneratorOptions());
            INFO.put(world, info);
        }
        return info;
    }

    public static boolean allows(@Nullable World world, String option) {
        FlatGeneratorInfo info = info(world);
        if (info == null) {
            return true;
        }
        if (!info.getWorldFeatures().containsKey(option)) {
            return false;
        }
        return !structureOption(option) || world.getWorldInfo().isMapFeaturesEnabled();
    }

    public static boolean decoration(@Nullable World world) {
        if (!allows(world, DECORATION)) {
            return false;
        }
        FlatGeneratorInfo info = info(world);
        if (info == null) {
            return true;
        }
        for (FlatLayerInfo layer : info.getFlatLayers()) {
            if (layer.getLayerMaterial().getBlock() != Blocks.AIR) {
                return true;
            }
        }
        return info.getBiome() == Biome.getIdForBiome(Biomes.VOID);
    }

    public static boolean structure(@Nullable World world, String kind) {
        if (!isFlat(world)) {
            return true;
        }
        String option = optionFor(kind);
        return option != null && allows(world, option);
    }

    public static boolean structureId(@Nullable World world, String id) {
        if (!isFlat(world)) {
            return true;
        }
        String bare = id.startsWith("#") ? id.substring(1) : id;
        bare = bare.toLowerCase(Locale.ROOT);
        if (bare.startsWith("minecraft:")) {
            bare = bare.substring("minecraft:".length());
        } else if (bare.indexOf(':') >= 0) {
            return false;
        }
        if (bare.equals("village") || bare.startsWith("village_")) {
            return structure(world, Structures.VILLAGE);
        }
        return structure(world, bare);
    }

    @Nullable
    public static String optionFor(String kind) {
        switch (kind.toLowerCase(Locale.ROOT)) {
            case Structures.VILLAGE:
                return VILLAGE;
            case "stronghold":
                return STRONGHOLD;
            case "mineshaft":
            case "mineshaft_mesa":
                return MINESHAFT;
            case "monument":
            case "ocean_monument":
                return MONUMENT;
            case "desert_pyramid":
            case "jungle_pyramid":
            case "jungle_temple":
            case "swamp_hut":
            case "igloo":
                return TEMPLES;
            default:
                return null;
        }
    }

    private static boolean structureOption(String option) {
        return option.equals(VILLAGE) || option.equals(STRONGHOLD) || option.equals(MINESHAFT)
                || option.equals(TEMPLES) || option.equals(MONUMENT);
    }

    public static synchronized void forget(World world) {
        INFO.remove(world);
    }
}
