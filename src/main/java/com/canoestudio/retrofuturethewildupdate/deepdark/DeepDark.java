package com.canoestudio.retrofuturethewildupdate.deepdark;

import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

public final class DeepDark {

    public static final int MIN_Y_119 = -58, MAX_Y_119 = -19;
    public static final int SHIFT = 59;

    public static final String BIOME = "minecraft:deep_dark";

    private static Method biomeId;
    private static boolean looked;

    private DeepDark() {
    }

    private static final String TERRAIN_BEARDIFIER = "com.canoestudio.retrofuturelushcave.terrain.core.Beardifier";
    private static Boolean beardBox;

    public static boolean terrainCarvesCities(World world) {
        if (!modern(world)) {
            return false;
        }
        if (beardBox == null) {
            boolean found;
            try {
                Class.forName(TERRAIN_BEARDIFIER, false, DeepDark.class.getClassLoader()).getField("BEARD_BOX");
                found = true;
            } catch (ReflectiveOperationException | LinkageError e) {
                found = false;
            }
            beardBox = found;
        }
        return beardBox;
    }

    public static int shift(World world) {
        return minY(world) < 0 ? 0 : SHIFT;
    }

    private static final java.util.Map<World, int[]> HEIGHTS = new java.util.WeakHashMap<World, int[]>();

    public static int minY(World world) {
        return heights(world)[0];
    }

    public static int maxYExclusive(World world) {
        return heights(world)[1];
    }

    private static int[] heights(World world) {
        synchronized (HEIGHTS) {
            int[] h = HEIGHTS.get(world);
            if (h != null) {
                return h;
            }
        }
        int[] h;
        try (AutoCloseable full = WorldHeights.enterFullHeight()) {
            h = new int[] {WorldHeights.minY(world), WorldHeights.maxYExclusive(world)};
        } catch (Exception e) {
            h = new int[] {WorldHeights.minY(world), WorldHeights.maxYExclusive(world)};
        }
        synchronized (HEIGHTS) {
            HEIGHTS.put(world, h);
        }
        return h;
    }

    public static boolean modern(World world) {
        return modernBiome(world, BlockPos.ORIGIN) != null;
    }

    @Nullable
    public static String modernBiome(World world, BlockPos pos) {
        Method m = method();
        if (m == null) {
            return null;
        }
        try {
            return (String) m.invoke(null, world, pos);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    @Nullable
    private static synchronized Method method() {
        if (!looked) {
            looked = true;
            try {
                biomeId = Class.forName("com.canoestudio.retrofuturecore.terrain.ModernGeneration")
                        .getMethod("biomeId", World.class, BlockPos.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                biomeId = null;
            }
        }
        return biomeId;
    }

    public static boolean noiseAt(World world, BlockPos pos) {
        String id = noiseBiome(world, pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2);
        return id != null ? BIOME.equals(id) : at(world, pos);
    }

    private static boolean noiseLooked;
    private static java.lang.reflect.Field biomes3d, source;
    private static Method sourceBiome, biomeName;

    @Nullable
    static String noiseBiome(World world, int qx, int qy, int qz) {
        if (!(world instanceof net.minecraft.world.WorldServer)) {
            return null;
        }
        Object generator = ((net.minecraft.world.WorldServer) world).getChunkProvider().chunkGenerator;
        if (generator == null || !generator.getClass().getName().endsWith(".terrain.ModernGenerator")) {
            return null;
        }
        try {
            synchronized (DeepDark.class) {
                if (!noiseLooked) {
                    noiseLooked = true;
                    biomes3d = generator.getClass().getDeclaredField("biomes3d");
                    biomes3d.setAccessible(true);
                    Class<?> chunkBiomes = biomes3d.getType();
                    source = chunkBiomes.getDeclaredField("source");
                    source.setAccessible(true);
                    sourceBiome = source.getType().getMethod("biome", int.class, int.class, int.class);
                    biomeName = Class.forName(source.getType().getPackage().getName() + ".Biomes").getMethod("name", int.class);
                }
            }
            if (sourceBiome == null) {
                return null;
            }
            Object chunks = biomes3d.get(generator);
            synchronized (chunks) {
                Object src = source.get(chunks);
                int id = (Integer) sourceBiome.invoke(src, qx, qy, qz);
                return "minecraft:" + biomeName.invoke(null, id);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            synchronized (DeepDark.class) {
                if (sourceBiome != null) {
                    com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate.LOGGER.warn(
                            "Caves & Cliffs' noise biome is out of reach; ancient cities check its zoomed biome instead.", e);
                }
                sourceBiome = null;
            }
            return null;
        }
    }

    public static boolean at(World world, BlockPos pos) {
        if (world.provider.getDimension() != 0 || !DeepDarkContent.enabled()) {
            return false;
        }
        String modern = modernBiome(world, pos);
        if (modern != null) {
            return BIOME.equals(modern);
        }
        if (FlatWorlds.isFlat(world)) {
            return flat(world.getBiomeProvider().getBiome(pos, null));
        }
        int y119 = pos.getY() - shift(world);
        return y119 >= MIN_Y_119 && y119 <= MAX_Y_119 && column(world, pos.getX(), pos.getZ(), world.getBiomeProvider().getBiome(pos, null));
    }

    static final int CHANCE = 4;
    static final int CELL_BITS = 7;

    public static boolean column(World world, int x, int z, @Nullable Biome biome) {
        return column(world.getSeed(), x, z, biome, RetroFutureWildUpdate.BIOME_WEIGHTS.get("deep_dark"));
    }

    public static boolean column(long seed, int x, int z, @Nullable Biome biome, double weight) {
        boolean high = highGround(biome);
        if (weight == 1.0D) {
            return high;
        }
        if (!(weight > 0.0D) || !land(biome)) {
            return false;
        }
        return BiomeWeights.hit(high, CHANCE, weight, BiomeWeights.unit(cellHash(seed, x >> CELL_BITS, z >> CELL_BITS)));
    }

    static long cellHash(long seed, int cellX, int cellZ) {
        long h = seed ^ 0x6A09E667F3BCC909L;
        h += (long) cellX * 0x9E3779B97F4A7C15L;
        h ^= (long) cellZ * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    static boolean land(@Nullable Biome biome) {
        return biome != null && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER) && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.BEACH);
    }

    static boolean flat(@Nullable Biome biome) {
        return biome != null && biome == DeepDarkContent.biome();
    }

    public static boolean highGround(@Nullable Biome biome) {
        if (!land(biome)) {
            return false;
        }
        return biome.getBaseHeight() >= 0.45F || BiomeDictionary.hasType(biome, BiomeDictionary.Type.HILLS)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.MOUNTAIN);
    }
}
