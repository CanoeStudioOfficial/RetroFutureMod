package com.canoestudio.retrofuturenetherupdate.biome;

import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

public final class NetherBiomes {

    public enum Kind {
        NETHER_WASTES("nether_wastes", 8, 0x330808, null, 0.0F),
        SOUL_SAND_VALLEY("soul_sand_valley", 170, 0x1B4745, Particle.ASH, 0.00625F),
        CRIMSON_FOREST("crimson_forest", 171, 0x330303, Particle.CRIMSON_SPORE, 0.025F),
        WARPED_FOREST("warped_forest", 172, 0x1A051A, Particle.WARPED_SPORE, 0.01428F),
        BASALT_DELTAS("basalt_deltas", 173, 0x685F70, Particle.WHITE_ASH, 0.118093334F);

        public final String id;
        public final int vanillaId;
        public final int fogColor;
        @Nullable
        public final Particle particle;
        public final float particleChance;

        Kind(String id, int vanillaId, int fogColor, @Nullable Particle particle, float particleChance) {
            this.id = id;
            this.vanillaId = vanillaId;
            this.fogColor = fogColor;
            this.particle = particle;
            this.particleChance = particleChance;
        }

        @Nullable
        public static Kind byId(String id) {
            for (Kind k : values()) {
                if (k.id.equals(id)) {
                    return k;
                }
            }
            return null;
        }
    }

    public enum Particle {
        ASH, WHITE_ASH, CRIMSON_SPORE, WARPED_SPORE
    }

    private static final Map<Kind, Biome> BIOMES = new EnumMap<Kind, Biome>(Kind.class);

    private NetherBiomes() {
    }

    static void put(Kind kind, Biome biome) {
        BIOMES.put(kind, biome);
    }

    @Nullable
    public static Biome biome(Kind kind) {
        return kind == Kind.NETHER_WASTES ? Biomes.HELL : BIOMES.get(kind);
    }

    static Biome biomeOrHell(Kind kind) {
        Biome b = biome(kind);
        return b == null ? Biomes.HELL : b;
    }

    @Nullable
    public static Kind of(@Nullable Biome biome) {
        if (biome == null) {
            return null;
        }
        if (biome == Biomes.HELL) {
            return Kind.NETHER_WASTES;
        }
        if (biome instanceof NetherBiome) {
            return ((NetherBiome) biome).kind;
        }
        return null;
    }

    @Nullable
    public static Kind at(World world, BlockPos pos) {
        return of(world.getBiome(pos));
    }

    public static boolean active(World world) {
        return world.getBiomeProvider() instanceof NetherBiomeSource;
    }

    public static boolean decorates(World world) {
        return active(world) || NetherApiCompat.hosts(world);
    }
}
