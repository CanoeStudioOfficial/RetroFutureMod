package com.canoestudio.retrofuturethewildupdate.frog;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class FrogSpawns {

    public static final int WEIGHT = 10;
    public static final int MIN_GROUP = 2;
    public static final int MAX_GROUP = 5;

    private static final Set<String> COLD = new HashSet<String>(Arrays.asList(
            // 1.19
            "snowy_plains", "ice_spikes", "frozen_peaks", "jagged_peaks", "snowy_slopes", "frozen_ocean",
            "deep_frozen_ocean", "grove", "deep_dark", "frozen_river", "snowy_taiga", "snowy_beach",
            "the_end", "small_end_islands", "end_midlands", "end_highlands", "end_barrens",
            // 1.12.2
            "ice_flats", "mutated_ice_flats", "ice_mountains", "cold_beach", "taiga_cold", "taiga_cold_hills",
            "mutated_taiga_cold", "sky", "sky_island_low", "sky_island_medium", "sky_island_high", "sky_island_barren"));

    private static final Set<String> WARM = new HashSet<String>(Arrays.asList(
            // 1.19
            "desert", "warm_ocean", "jungle", "sparse_jungle", "bamboo_jungle", "savanna", "savanna_plateau",
            "windswept_savanna", "nether_wastes", "soul_sand_valley", "crimson_forest", "warped_forest",
            "basalt_deltas", "badlands", "eroded_badlands", "wooded_badlands", "mangrove_swamp",
            // 1.12.2
            "desert_hills", "mutated_desert", "jungle_hills", "jungle_edge", "mutated_jungle", "mutated_jungle_edge",
            "savanna_rock", "mutated_savanna", "mutated_savanna_rock", "hell", "mesa", "mesa_rock", "mesa_clear_rock",
            "mutated_mesa", "mutated_mesa_rock", "mutated_mesa_clear_rock"));

    private static final Set<String> SPAWN_BIOMES = new HashSet<String>(Arrays.asList(
            "swamp", "swampland", "mutated_swampland", "mangrove_swamp"));

    private static final List<Biome> ADDED = new ArrayList<Biome>();

    private FrogSpawns() {
    }

    public static FrogVariant variantFor(Biome biome) {
        String path = biome.getRegistryName() == null ? "" : biome.getRegistryName().getPath();
        if (COLD.contains(path)) {
            return FrogVariant.COLD;
        }
        if (WARM.contains(path)) {
            return FrogVariant.WARM;
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.END)) {
            return FrogVariant.COLD;
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.HOT) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.NETHER)) {
            return FrogVariant.WARM;
        }
        return FrogVariant.TEMPERATE;
    }

    public static boolean spawnsIn(Biome biome) {
        return biome.getRegistryName() != null && SPAWN_BIOMES.contains(biome.getRegistryName().getPath());
    }

    public static void addSpawns(Biome biome) {
        if (!FrogContent.enabled() || ADDED.contains(biome)) {
            return;
        }
        ADDED.add(biome);
        biome.getSpawnableList(EnumCreatureType.CREATURE).add(new Biome.SpawnListEntry(EntityFrog.class, WEIGHT, MIN_GROUP, MAX_GROUP));
    }

    static void addAll() {
        for (Biome biome : ForgeRegistries.BIOMES) {
            if (spawnsIn(biome)) {
                addSpawns(biome);
                RetroFutureWildUpdate.LOGGER.debug("Frogs spawn in {}", biome.getRegistryName());
            }
        }
    }

    public static List<Biome> spawnBiomes() {
        return Collections.unmodifiableList(ADDED);
    }

    public static boolean spawnableOn(Block block) {
        return block == Blocks.GRASS || block == Owners.ourBlock("mud") || block == Owners.ourBlock("mangrove_roots")
                || block == Owners.ourBlock("muddy_mangrove_roots");
    }

    public static boolean canSpawnAt(World world, BlockPos pos) {
        return spawnableOn(world.getBlockState(pos.down()).getBlock()) && world.getLight(pos) > 8;
    }
}
