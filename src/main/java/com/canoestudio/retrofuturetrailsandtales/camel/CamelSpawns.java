package com.canoestudio.retrofuturetrailsandtales.camel;

import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 1.21.5's (25w07a) natural camel spawns: deserts, weight 1, groups of 1 (26.3's {@code desertSpawns}), on
 * {@code #camels_spawnable_on} ({@code #sand}) in light above 8 ({@link EntityCamel#getCanSpawnHere}). 1.20 has none,
 * so they are added only while 1.21.5 or later is the newest installed version (Tricky Trials Backport).
 *
 * <p>Biomes are matched by registry path in any namespace: 1.12.2's desert, desert hills and desert M, which 1.18
 * merged into desert. Another terrain calls {@link #addSpawns(Biome)}.
 */
public final class CamelSpawns {

    public static final int WEIGHT = 1;
    public static final int MIN = 1;
    public static final int MAX = 1;

    private static final Set<String> PATHS = new HashSet<String>(Arrays.asList("desert", "desert_hills", "mutated_desert"));

    private CamelSpawns() {
    }

    /** @return true when camels spawn naturally at all: 1.21.5 or later installed */
    public static boolean active() {
        return CamelContent.enabled() && Presentation.installedNewest().isAtLeast("1.21.5");
    }

    /** @return true for a biome registry path (1.12.2 or 1.18 name) camels spawn in */
    public static boolean spawnsIn(String path) {
        return PATHS.contains(path);
    }

    /** Init: adds camels to every registered desert. */
    public static void addAll() {
        if (!active()) {
            return;
        }
        for (Biome biome : ForgeRegistries.BIOMES) {
            addSpawns(biome);
        }
    }

    /** Adds camels to this biome's creature list if it is a desert, once. */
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
