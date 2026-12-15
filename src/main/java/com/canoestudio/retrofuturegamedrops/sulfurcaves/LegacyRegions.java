package com.canoestudio.retrofuturegamedrops.sulfurcaves;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.canoestudio.retrofuturegamedrops.icecaves.CellHash;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

final class LegacyRegions {

    static final int CELL = 512;
    static final int CHANCE = 4;
    static final int MIN_RADIUS = 20, RADIUS_SPREAD = 50;

    private LegacyRegions() {
    }

    @Nullable
    static int[] patch(long seed, int cellX, int cellZ) {
        return patch(seed, cellX, cellZ, RetroFutureGameDrops.BIOME_WEIGHTS.get("sulfur_caves"));
    }

    @Nullable
    static int[] patch(long seed, int cellX, int cellZ, double weight) {
        long h = mix(seed ^ 0x5EB1F0C4A3E5L, cellX, cellZ);
        boolean rolled = CellHash.remainderUnsigned(h, CHANCE) == 0;
        if (weight == 1.0D ? !rolled : !BiomeWeights.hit(rolled, CHANCE, weight,
                BiomeWeights.unit(mix(h, 29, 31)))) {
            return null;
        }
        long h2 = mix(h, 7, 13);
        int x = cellX * CELL + (int) CellHash.remainderUnsigned(h2, CELL);
        int z = cellZ * CELL + (int) CellHash.remainderUnsigned(h2 >>> 20, CELL);
        int r = MIN_RADIUS + (int) CellHash.remainderUnsigned(h2 >>> 40, RADIUS_SPREAD);
        return new int[] {x, z, r};
    }

    static boolean inPatch(long seed, int x, int z) {
        return patchAt(seed, x, z) != null;
    }

    @Nullable
    static int[] patchAt(long seed, int x, int z) {
        return patchAt(seed, x, z, RetroFutureGameDrops.BIOME_WEIGHTS.get("sulfur_caves"));
    }

    @Nullable
    static int[] patchAt(long seed, int x, int z, double weight) {
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int[] p = patch(seed, cx + dx, cz + dz, weight);
                if (p == null) {
                    continue;
                }
                double ddx = x - p[0], ddz = z - p[1];
                double d = Math.sqrt(ddx * ddx + ddz * ddz) / p[2];
                if (d < 1.0 + (Noise.value2(seed ^ 0x51F0L, x / 24.0, z / 24.0) - 0.5) * 0.66) {
                    return p;
                }
            }
        }
        return null;
    }

    @Nullable
    static int[] nearest(long seed, int x, int z, int cells) {
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        int[] best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -cells; dx <= cells; dx++) {
            for (int dz = -cells; dz <= cells; dz++) {
                int[] p = patch(seed, cx + dx, cz + dz);
                if (p != null) {
                    double d = (double) (p[0] - x) * (p[0] - x) + (double) (p[1] - z) * (p[1] - z);
                    if (d < bestD) {
                        bestD = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    @Nullable
    static boolean[] mask(World world, int x, int z, int min, int height) {
        long seed = world.getSeed();
        int[] p = patchAt(seed, x, z);
        if (p == null) {
            return null;
        }
        if (!SulfurCaves.lowland(world.getBiomeProvider().getBiome(new BlockPos(p[0], 0, p[1]), null))
                || !SulfurCaves.lowland(world.getBiomeProvider().getBiome(new BlockPos(x, 0, z), null))) {
            return null;
        }
        int ground = SulfurCaves.ground(world, x, z);
        // 26.2's depth is about (ground - y) / 128; a 0-255 world keeps two thirds of each depth.
        double scale = SulfurCaves.extended(world) ? 128.0 : 128.0 * 256.0 / 384.0;
        int top = ground - (int) Math.ceil(SulfurCaves.DEPTH_MIN * scale);
        int bottom = ground - (int) Math.floor(SulfurCaves.DEPTH_MAX * scale);
        boolean[] mask = null;
        for (int y = Math.max(bottom, min + 1); y <= top && y < min + height; y++) {
            if (ccRegion(world, x, y, z)) {
                continue;
            }
            if (mask == null) {
                mask = new boolean[height];
            }
            mask[y - min] = true;
        }
        return mask;
    }

    static void locator() {
        com.canoestudio.retrofuturecore.locate.BiomeLocate.source(new com.canoestudio.retrofuturecore.locate.BiomeLocate.SamplerFactory() {
            @Nullable
            @Override
            public com.canoestudio.retrofuturecore.locate.BiomeLocate.Sampler forWorld(net.minecraft.world.WorldServer world) {
                return sampler(this, world);
            }
        });
    }

    @Nullable
    static com.canoestudio.retrofuturecore.locate.BiomeLocate.Sampler sampler(com.canoestudio.retrofuturecore.locate.BiomeLocate.SamplerFactory self,
            net.minecraft.world.WorldServer world) {
        {
            if (!SulfurCaves.generates(world) || ModernClimate.onModernTerrain(world)) {
                return null;
            }
            com.canoestudio.retrofuturecore.locate.BiomeLocate.Sampler layers = com.canoestudio.retrofuturecore.locate.BiomeLocate.next(self, world);
            com.canoestudio.retrofuturecore.terrain.TerrainHeights terrain = com.canoestudio.retrofuturecore.terrain.TerrainHeights.forWorld(world);
            long seed = world.getSeed();
            double scale = SulfurCaves.extended(world) ? 128.0 : 128.0 * 256.0 / 384.0;
            return (x, y, z) -> {
                int[] p = patchAt(seed, x, z);
                if (p != null && SulfurCaves.lowland(world.getBiomeProvider().getBiome(new BlockPos(p[0], 0, p[1]), null))
                        && SulfurCaves.lowland(world.getBiomeProvider().getBiome(new BlockPos(x, 0, z), null))) {
                    int ground = terrain != null ? terrain.height(x, z) : world.getSeaLevel();
                    // The search steps 64 blocks up and down (26.x's), so each height it asks stands for the 64 blocks
                    // around it; in a 0-255 world it asks 64, 128 and 192 only, all above the band.
                    if (y - 32 <= ground - (int) Math.ceil(SulfurCaves.DEPTH_MIN * scale)
                            && y + 31 >= ground - (int) Math.floor(SulfurCaves.DEPTH_MAX * scale)) {
                        return "minecraft:sulfur_caves";
                    }
                }
                return layers.biome(x, y, z);
            };
        }
    }

    private static Method lush, dripstone;
    private static boolean looked;

    private static boolean ccRegion(World world, int x, int y, int z) {
        synchronized (LegacyRegions.class) {
            if (!looked) {
                looked = true;
                try {
                    Class<?> c = Class.forName("com.canoestudio.retrofuturelushcave.common.CaveRegions", false,
                            LegacyRegions.class.getClassLoader());
                    lush = c.getMethod("lush", World.class, int.class, int.class, int.class);
                    dripstone = c.getMethod("dripstone", World.class, int.class, int.class, int.class);
                } catch (ReflectiveOperationException | LinkageError e) {
                    lush = null;
                    dripstone = null;
                }
            }
        }
        if (lush == null) {
            return false;
        }
        try {
            return (Boolean) lush.invoke(null, world, x, y, z) || (Boolean) dripstone.invoke(null, world, x, y, z);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    static long mix(long seed, int a, int b) {
        long h = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }
}
