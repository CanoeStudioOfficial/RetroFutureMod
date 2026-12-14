package com.canoestudio.retrofuturegamedrops.icecaves;

import com.canoestudio.retrofuturecore.locate.BiomeLocate;
import com.canoestudio.retrofuturecore.terrain.TerrainHeights;

import net.minecraft.util.math.BlockPos;

final class IceCavesLocate {

    private IceCavesLocate() {
    }

    static void register() {
        BiomeLocate.source(new BiomeLocate.SamplerFactory() {
            @Override
            public BiomeLocate.Sampler forWorld(net.minecraft.world.WorldServer world) {
                return sampler(this, world);
            }
        });
    }

    @javax.annotation.Nullable
    static BiomeLocate.Sampler sampler(BiomeLocate.SamplerFactory self, net.minecraft.world.WorldServer world) {
        {
            if (!IceCaves.generates(world) || IceCaves.terrainHasIceCaves(world)) {
                return null;
            }
            // Everything else is the other sources' (the sulfur caves', Caves & Cliffs'), else 1.12.2's layers.
            BiomeLocate.Sampler layers = BiomeLocate.next(self, world);
            if (IceCaves.Modern.applies(world)) {
                return (x, y, z) -> {
                    boolean[] mask = IceCaves.Modern.mask(world, x, z, y - 32, 64);
                    if (mask != null) {
                        for (boolean in : mask) {
                            if (in) {
                                return IceCaves.BIOME;
                            }
                        }
                    }
                    return layers.biome(x, y, z);
                };
            }
            TerrainHeights terrain = TerrainHeights.forWorld(world);
            long seed = world.getSeed();
            return (x, y, z) -> {
                int[] p = IceCaves.patchAt(seed, x, z);
                if (p != null && IceCaves.cold(world.getBiomeProvider().getBiome(new BlockPos(p[0], 0, p[1]), null))
                        && IceCaves.cold(world.getBiomeProvider().getBiome(new BlockPos(x, 0, z), null))) {
                    int ground = terrain != null ? terrain.height(x, z) : world.getSeaLevel();
                    if (y - 32 <= ground - IceCaves.depthBlocks(world, IceCaves.DEPTH_MIN)
                            && y + 31 >= ground - IceCaves.depthBlocks(world, IceCaves.DEPTH_MAX)) {
                        return IceCaves.BIOME;
                    }
                }
                return layers.biome(x, y, z);
            };
        }
    }
}
