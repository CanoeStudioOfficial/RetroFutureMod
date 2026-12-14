package com.canoestudio.retrofutureupdateaquatic.structure;

import com.canoestudio.retrofuturecore.worldgen.StructurePlacements;
import com.canoestudio.retrofuturecore.worldgen.StructurePlacements.BiomePoint;
import com.canoestudio.retrofutureupdateaquatic.compat.RtgCompat;
import com.canoestudio.retrofutureupdateaquatic.common.OceanKind;

import net.minecraft.init.Biomes;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

public final class StructureBiomes {

    private StructureBiomes() {
    }

    public static Biome middle(World world, int chunkX, int chunkZ) {
        if (RtgCompat.handles(world)) {
            // RTG repairs its biome map per chunk to fit its coasts; read the biome the chunk will really have.
            int offset = offset(StructurePlacements.biomePoint());
            Biome biome = RtgCompat.biomeAt(world, (chunkX << 4) + offset, (chunkZ << 4) + offset);
            if (biome != null) {
                return biome;
            }
        }
        return StructurePlacements.biomeAt(world.getBiomeProvider(), chunkX, chunkZ);
    }

    private static int offset(BiomePoint point) {
        switch (point) {
            case BLOCK_9_9:
                return 9;
            case QUART_CENTER:
                return 10;
            default:
                return 8;
        }
    }

    public static OceanKind ocean(World world, int chunkX, int chunkZ) {
        // With the ocean stream's map, a vanilla ocean is a normal-temperature one, as 1.13's MixOceans makes it.
        return OceanKind.of(world, middle(world, chunkX, chunkZ), (chunkX << 4) + 9, (chunkZ << 4) + 9);
    }

    public static boolean isBeach(Biome biome) {
        return biome != null && biome != Biomes.STONE_BEACH && biome != Biomes.MUSHROOM_ISLAND_SHORE
                && BiomeDictionary.hasType(biome, BiomeDictionary.Type.BEACH)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.MUSHROOM);
    }

    public static boolean isBeach(World world, int chunkX, int chunkZ) {
        return isBeach(middle(world, chunkX, chunkZ));
    }

    public static Boolean warmRuin(OceanKind kind) {
        if (!kind.isOcean()) {
            return null;
        }
        return kind.isWarmish();
    }
}
