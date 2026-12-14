package com.canoestudio.retrofuturetrailsandtales.camel;

import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class CamelSpawns {

    public static final int WEIGHT = 1;
    public static final int MIN = 1;
    public static final int MAX = 1;

    private static final Set<String> PATHS = new HashSet<String>(Arrays.asList("desert", "desert_hills", "mutated_desert"));

    private CamelSpawns() {
    }

    public static boolean active() {
        return CamelContent.enabled() && Presentation.installedNewest().isAtLeast("1.21.5");
    }

    public static boolean spawnsIn(String path) {
        return PATHS.contains(path);
    }

    public static void addAll() {
        if (!active()) {
            return;
        }
        for (Biome biome : ForgeRegistries.BIOMES) {
            addSpawns(biome);
        }
    }

    public static void addSpawns(Biome biome) {
        if (!active() || biome.getRegistryName() == null || !spawnsIn(biome.getRegistryName().getPath())) {
            return;
        }
        for (Biome.SpawnListEntry e : biome.getSpawnableList(EnumCreatureType.CREATURE)) {
            if (e.entityClass == EntityCamel.class) {
                return;
            }
        }
        biome.getSpawnableList(EnumCreatureType.CREATURE).add(new Biome.SpawnListEntry(EntityCamel.class, WEIGHT, MIN, MAX));
    }
}
