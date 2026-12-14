package com.canoestudio.retrofuturecore.compat;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class DynamicTrees {

    public static final String MOD_ID = "dynamictrees";

    private static final List<ResourceLocation> BIOME_DATA = new ArrayList<ResourceLocation>();
    private static boolean linked;

    private DynamicTrees() {
    }

    public static boolean loaded() {
        return linked;
    }

    public static void preInit() {
        if (!Loader.isModLoaded(MOD_ID)) {
            return;
        }
        try {
            DynamicTreesLink.init(BIOME_DATA);
            linked = true;
            RetroFutureCore.LOGGER.info("Dynamic Trees is installed: the backports' trees step aside where it grows its own.");
        } catch (LinkageError | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Could not link to Dynamic Trees; static and dynamic trees may both generate.", e);
        }
    }

    public static void biomeData(ResourceLocation json) {
        synchronized (BIOME_DATA) {
            BIOME_DATA.add(json);
        }
    }

    public static boolean replacesTrees(World world, Biome biome) {
        if (!linked || world == null || world.isRemote || biome == null) {
            return false;
        }
        try {
            return DynamicTreesLink.replacesTrees(world, biome);
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
    }

    public static boolean replacesTrees(World world, BlockPos pos) {
        return linked && world != null && !world.isRemote && replacesTrees(world, world.getBiome(pos));
    }

    public static boolean replacesCactus(World world, BlockPos pos) {
        return linked && world != null && replacesCactus(world, world.getBiome(pos));
    }

    public static boolean replacesCactus(World world, Biome biome) {
        if (!replacesTrees(world, biome)) {
            return false;
        }
        try {
            return !DynamicTreesLink.vanillaCactus();
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
    }

    public static boolean grow(World world, BlockPos pos, Random random, String feature) {
        String species = taken(world, pos, feature);
        if (species == null) {
            return false;
        }
        GROWING.set(GROWING.get() + 1);
        try {
            return DynamicTreesLink.grow(world, pos, random, species, radius(feature, random));
        } catch (LinkageError | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Dynamic Trees could not grow {} at {}; the static tree is placed.", species, pos, e);
            return false;
        } finally {
            GROWING.set(GROWING.get() - 1);
        }
    }

    public static boolean has(World world, BlockPos pos, String feature) {
        return taken(world, pos, feature) != null;
    }

    private static String taken(World world, BlockPos pos, String feature) {
        if (!linked || world == null || world.isRemote || pos == null || feature == null) {
            return null;
        }
        String species = species(feature);
        if (species == null) {
            return null;
        }
        // A backport's own tree (an add-on's species, "modid:name") grows wherever Dynamic Trees runs in the dimension:
        // the backport's biome keeps its decoration, and only its trees become dynamic.
        boolean addOn = species.indexOf(':') >= 0;
        try {
            if (addOn ? !DynamicTreesLink.active(world) : !replacesTrees(world, pos)) {
                return null;
            }
            return DynamicTreesLink.has(species) ? species : null;
        } catch (LinkageError | RuntimeException e) {
            return null;
        }
    }

    private static final ThreadLocal<Integer> GROWING = ThreadLocal.withInitial(() -> 0);

    public static boolean growing() {
        return GROWING.get() > 0;
    }

    public static Event.Result decide(boolean cornerReplaced, boolean decoratingReplaced, Event.Result current) {
        if (decoratingReplaced) {
            return Event.Result.DENY;
        }
        return current == Event.Result.DENY && cornerReplaced ? Event.Result.DEFAULT : current;
    }

    public static String species(String feature) {
        String f = feature.toLowerCase(java.util.Locale.ROOT);
        int colon = f.indexOf(':');
        if (colon > 0 && !f.startsWith("minecraft:")) {
            return f;
        }
        if (colon >= 0) {
            f = f.substring(colon + 1);
        }
        f = f.replace("_checked", "").replaceAll("_bees(_\\d+)?$", "").replace("_on_snow", "");
        switch (f) {
            case "oak":
            case "fancy_oak":
            case "normal_tree":
                return "oak";
            case "birch":
                return "birch";
            case "super_birch":
                return "tallbirch";
            case "spruce":
            case "pine":
            case "spruce_tree":
            case "pine_tree":
                return "spruce";
            case "mega_spruce":
            case "mega_pine":
                return "megaspruce";
            case "jungle_tree":
            case "jungle":
                return "jungle";
            case "mega_jungle_tree":
                return "megajungle";
            case "acacia":
            case "savanna_tree":
                return "acacia";
            case "dark_oak":
                return "darkoak";
            default:
                return null;
        }
    }

    private static int radius(String feature, Random random) {
        String f = feature.toLowerCase(java.util.Locale.ROOT);
        if (f.indexOf(':') > 0 && !f.startsWith("minecraft:") && !f.startsWith("dynamictrees:")) {
            return 8; // an add-on's tree: the leaf map's full width, its own shape decides how much it uses
        }
        if (f.contains("fancy") || f.contains("mega") || f.contains("dark_oak")) {
            return 6 + random.nextInt(3);
        }
        return 4 + random.nextInt(3);
    }
}
