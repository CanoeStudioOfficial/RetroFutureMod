package com.canoestudio.retrofuturetrailsandtales.armadillo;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

public final class ArmadilloSpawns {

    public static final int[] SAVANNA = {10, 2, 3};
    public static final int[] BADLANDS = {6, 1, 2};

    private static final Map<String, int[]> BY_PATH = new HashMap<String, int[]>();

    static {
        for (String path : new String[] {"savanna", "savanna_rock", "mutated_savanna", "mutated_savanna_rock",
                "savanna_plateau", "windswept_savanna"}) {
            BY_PATH.put(path, SAVANNA);
        }
        for (String path : new String[] {"mesa", "mesa_rock", "mesa_clear_rock", "mutated_mesa", "mutated_mesa_rock",
                "mutated_mesa_clear_rock", "badlands", "wooded_badlands", "eroded_badlands"}) {
            BY_PATH.put(path, BADLANDS);
        }
    }

    private ArmadilloSpawns() {
    }

    @Nullable
    public static int[] forBiomePath(String path) {
        return BY_PATH.get(path);
    }

    public static void addAll() {
        for (Biome biome : ForgeRegistries.BIOMES) {
            addSpawns(biome);
        }
    }

    public static void addSpawns(Biome biome) {
        if (!ArmadilloContent.enabled() || biome.getRegistryName() == null) {
            return;
        }
        int[] spawn = forBiomePath(biome.getRegistryName().getPath());
        if (spawn == null) {
            return;
        }
        for (Biome.SpawnListEntry e : biome.getSpawnableList(EnumCreatureType.CREATURE)) {
            if (e.entityClass == EntityArmadillo.class) {
                return;
            }
        }
        biome.getSpawnableList(EnumCreatureType.CREATURE).add(new Biome.SpawnListEntry(EntityArmadillo.class, spawn[0], spawn[1], spawn[2]));
    }
}
