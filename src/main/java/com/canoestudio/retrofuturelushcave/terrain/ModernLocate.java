package com.canoestudio.retrofuturelushcave.terrain;

import com.canoestudio.retrofuturecore.locate.BiomeLocate;
import com.canoestudio.retrofuturelushcave.terrain.core.BiomeSource;
import com.canoestudio.retrofuturelushcave.terrain.core.Biomes;
import com.canoestudio.retrofuturelushcave.terrain.core.ColumnCache;

import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class ModernLocate {

    private ModernLocate() {
    }

    public static void register() {
        for (String id : ids()) {
            BiomeLocate.id(id);
        }
        BiomeLocate.source(new BiomeLocate.SamplerFactory() {
            @Nullable
            @Override
            public BiomeLocate.Sampler forWorld(WorldServer world) {
                return sampler(world);
            }
        });
    }

    public static Set<String> ids() {
        Set<String> out = new HashSet<>();
        for (int b = 0; b < Biomes.COUNT; b++) {
            if (Biomes.overworld(b)) {
                out.add(id(b));
            }
        }
        return out;
    }

    public static String id(int b) {
        return "minecraft:" + Biomes.name(b);
    }

    @Nullable
    public static BiomeLocate.Sampler sampler(WorldServer world) {
        Object generator = world.getChunkProvider().chunkGenerator;
        if (!(generator instanceof ModernGenerator)) {
            return null;
        }
        ModernTerrain terrain = ((ModernGenerator) generator).terrain();
        BiomeSource source = new BiomeSource(terrain.noise, new ColumnCache(terrain.noise), terrain.climate);
        ModdedBiomes modded = terrain.map.modded();
        Set<String> possible = new HashSet<>();
        for (int i = 0; i < terrain.climate.leafCount(); i++) {
            possible.add(id(terrain.climate.leafBiome(i)));
        }
        if (modded != null) {
            for (Biome biome : modded.biomes()) {
                possible.add(BiomeLocate.id(biome));
            }
        }
        final Set<String> possibleIds = Collections.unmodifiableSet(possible);
        return new BiomeLocate.Sampler() {
            @Override
            public String biome(int x, int y, int z) {
                int b = source.biome(x >> 2, y >> 2, z >> 2);
                ModdedBiomes.Entry e = modded == null ? null : modded.at(x, z, b);
                return e != null ? BiomeLocate.id(e.biome) : id(b);
            }

            @Override
            public Set<String> possible() {
                return possibleIds;
            }
        };
    }

    public static boolean cave(int biome) {
        return biome == Biomes.DRIPSTONE_CAVES || biome == Biomes.LUSH_CAVES || biome == Biomes.DEEP_DARK
                || biome == Biomes.SULFUR_CAVES || biome == Biomes.ICE_CAVES;
    }
}
