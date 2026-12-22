package com.canoestudio.retrofuturegamedrops.sulfurcaves;

import com.canoestudio.retrofuturecore.terrain.ModernGeneration;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.BiomeDictionary;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Where the sulfur caves are (decision 2). 26.2 adds them to {@code OverworldBiomeBuilder.addUndergroundBiomes} as an
 * underground biome: continentalness from the coast's -0.19 to the inland's 0.55, erosion 0.45 to 1 (levels 5 and 6),
 * weirdness -1.1 to -0.85, depth 0.2 to 0.9. 1.12.2 has no underground biomes, so a block's answer comes from:
 * <ul>
 *   <li><b>1.18 terrain</b> (Caves &amp; Cliffs' {@code cavesandcliffs} worlds): its biome, if it ever knows
 *       {@code minecraft:sulfur_caves}; until then the same climate box over its own climate noise
 *       ({@link ModernClimate}), at its real heights, wherever its own biome there is not lush caves, dripstone caves or
 *       the deep dark.</li>
 *   <li><b>Any other overworld</b>: our own regions ({@link LegacyRegions}), as rare and as large as 26.2's (measured on
 *       its climate noise), under low, dry land (never oceans, rivers, beaches, hills or mountains), at 26.2's depth
 *       below the column's ground: 26 to 115 blocks where the world goes down to y -64, two thirds of that (17 to 77) in
 *       a 0-255 world, the proportional placement. Caves &amp; Cliffs' lush and dripstone regions win where they
 *       meet.</li>
 *   <li><b>Superflat</b>: the preset's one biome everywhere, so only where that biome is the sulfur caves.</li>
 * </ul>
 * A column's answer is a mask over the world's height ({@link #mask}); a block's is that mask at its y.
 */
public final class SulfurCaves {

    public static final String BIOME = "minecraft:sulfur_caves";

    /** 26.2's depth range of underground biomes. */
    static final double DEPTH_MIN = 0.2, DEPTH_MAX = 0.9;

    private static final Map<World, Map<Long, boolean[]>> MASKS = new WeakHashMap<World, Map<Long, boolean[]>>();
    private static final Map<World, int[]> HEIGHTS = new WeakHashMap<World, int[]>();

    private SulfurCaves() {
    }

    public static boolean enabled() {
        return ModConfig.sulfurCaves.enabled;
    }

    /** @return true if this world can have sulfur caves at all: the overworld, with the stream on */
    /** Not in a world data packs make: it lays its own, or has none. */
    public static boolean generates(World world) {
        return enabled() && world.provider.getDimension() == 0 && !world.isRemote
                && !com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds.makes(world);
    }

    /** @return true if this block is in the sulfur caves (server side) */
    public static boolean at(World world, BlockPos pos) {
        if (enabled() && !world.isRemote && com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds.makes(world)) {
            return SulfurCavesContent.biome != null && com.canoestudio.retrofuturecore.worldgen.UndergroundBiomes.biomeAt(world, pos) == SulfurCavesContent.biome;
        }
        if (!generates(world)) {
            return false;
        }
        if (terrainHasSulfurCaves(world)) {
            // One block's 3D biome: a lookup, where the column's mask is a hundred (mob spawning asks this for blocks
            // all over the 15 chunks around every player).
            return BIOME.equals(modernBiome(world, pos));
        }
        boolean[] mask = mask(world, pos.getX(), pos.getZ());
        int i = pos.getY() - minY(world);
        return mask != null && i >= 0 && i < mask.length && mask[i];
    }

    /**
     * @return the column's sulfur cave heights, indexed by y minus the world's bottom, or null where it has none. The
     *     column's chunk must be generated (the legacy depth is measured from its ground).
     */
    @Nullable
    public static boolean[] mask(World world, int x, int z) {
        if (terrainHasSulfurCaves(world)) {
            // The 1.18 terrain's biomes come in 4x4x4 cells: one mask serves the cell's sixteen columns.
            x &= ~3;
            z &= ~3;
        }
        long key = ((long) x << 32 | (z & 0xFFFFFFFFL)) * 0x9E3779B97F4A7C15L;
        Map<Long, boolean[]> cache;
        synchronized (MASKS) {
            cache = MASKS.get(world);
            if (cache == null) {
                cache = new LinkedHashMap<Long, boolean[]>(1024, 0.75F, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<Long, boolean[]> eldest) {
                        return size() > 8192;
                    }
                };
                MASKS.put(world, cache);
            }
            if (cache.containsKey(key)) {
                return cache.get(key);
            }
        }
        boolean[] mask = compute(world, x, z);
        synchronized (MASKS) {
            cache.put(key, mask);
        }
        return mask;
    }

    /** Forgets a world's cached columns (a test that rebuilds terrain). */
    public static void forget(World world) {
        synchronized (MASKS) {
            MASKS.remove(world);
        }
        synchronized (EDITIONS) {
            EDITIONS.remove(world);
        }
        synchronized (COLUMNS) {
            COLUMNS.remove(world);
        }
    }

    @Nullable
    private static boolean[] compute(World world, int x, int z) {
        int min = minY(world), height = maxYExclusive(world) - min;
        if (FlatWorlds.isFlat(world)) {
            if (world.getBiomeProvider().getBiome(new BlockPos(x, 0, z), null) != SulfurCavesContent.biome) {
                return null;
            }
            boolean[] all = new boolean[height];
            java.util.Arrays.fill(all, true);
            return all;
        }
        String id = modernBiomeName(world);
        if (id != null) {
            // The 1.18 terrain names sulfur caves itself: its 3D biome is the answer.
            boolean[] mask = null;
            String[] column = modernColumn(world, x, z, min, height);
            for (int y = min; y < min + height; y += 4) {
                if (BIOME.equals(column[(y - min) >> 2])) {
                    if (mask == null) {
                        mask = new boolean[height];
                    }
                    for (int i = y - min; i < Math.min(height, y - min + 4); i++) {
                        mask[i] = true;
                    }
                }
            }
            return mask;
        }
        if (ModernClimate.applies(world)) {
            return ModernClimate.mask(world, x, z, min, height);
        }
        return LegacyRegions.mask(world, x, z, min, height);
    }

    // ------------------------------------------------------------------------------------------------- heights

    public static int minY(World world) {
        return heights(world)[0];
    }

    public static int maxYExclusive(World world) {
        return heights(world)[1];
    }

    /** @return true where the world goes down to y -64 (Caves &amp; Cliffs' extended height): vanilla's heights */
    public static boolean extended(World world) {
        return minY(world) < 0;
    }

    /**
     * @return a 26.2 height in this world: itself where the world goes down to -64, else mapped proportionally,
     *     {@code (y + 64) * 256 / 384}
     */
    public static int worldY(World world, int y262) {
        if (extended(world)) {
            return y262;
        }
        int min = minY(world), height = maxYExclusive(world) - min;
        return min + Math.floorDiv((y262 + 64) * height, 384);
    }

    /** A column's ground: its highest block that blocks movement and is not a tree, else -1 below the bottom. */
    static int ground(World world, int x, int z) {
        Chunk chunk = world.getChunk(x >> 4, z >> 4);
        int top = Math.min(chunk.getTopFilledSegment() + 15, maxYExclusive(world) - 1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = top; y >= minY(world); y--) {
            IBlockState state = chunk.getBlockState(m.setPos(x, y, z));
            if (state.getMaterial().blocksMovement() && !state.getBlock().isLeaves(state, world, m)
                    && !state.getBlock().isWood(world, m)) {
                return y;
            }
        }
        return minY(world) - 1;
    }

    private static boolean heightsFailed;

    private static int[] heights(World world) {
        synchronized (HEIGHTS) {
            int[] h = HEIGHTS.get(world);
            if (h != null) {
                return h;
            }
        }
        int[] h = null;
        try (AutoCloseable full = WorldHeights.enterFullHeight()) {
            h = new int[] {WorldHeights.minY(world), WorldHeights.maxYExclusive(world)};
        } catch (Exception e) {
            // Only closing the full-height scope can throw, after the heights were read: they stand.
            if (!heightsFailed) {
                heightsFailed = true;
                com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops.LOGGER.warn("Sulfur caves: closing the full-height scope"
                        + " failed while reading the world's heights (logged once).", e);
            }
            if (h == null) {
                h = new int[] {WorldHeights.minY(world), WorldHeights.maxYExclusive(world)};
            }
        }
        synchronized (HEIGHTS) {
            HEIGHTS.put(world, h);
        }
        return h;
    }

    // ------------------------------------------------------------------------------------------------- 1.18 terrain

    private static Method editions;
    private static int gameDropsEdition = -1;

    /** @return non-null when the world's 1.18 terrain has a 3D biome named {@link #BIOME}: then it is the answer */
    @Nullable
    private static String modernBiomeName(World world) {
        return terrainHasSulfurCaves(world) ? BIOME : null;
    }

    /**
     * @return true when the world is Caves &amp; Cliffs' 1.18 terrain made with its Game Drops edition
     *     ({@code Editions.GAME_DROPS}): the terrain places the sulfur caves, lays their bands and names the biome
     *     itself, so our climate box ({@link ModernClimate}) and the bands at population step aside. A 1.18 world made
     *     before that edition (or without Game Drops) keeps them.
     */
    public static boolean terrainHasSulfurCaves(World world) {
        if (!(world instanceof WorldServer)) {
            return false;
        }
        synchronized (EDITIONS) {
            Boolean known = EDITIONS.get(world);
            if (known != null) {
                return known;
            }
        }
        boolean has = askTerrain(world);
        synchronized (EDITIONS) {
            EDITIONS.put(world, has);
        }
        return has;
    }

    /** A world's terrain and its edition never change: asked once per world. */
    private static final Map<World, Boolean> EDITIONS = new WeakHashMap<World, Boolean>();

    private static boolean askTerrain(World world) {
        Object generator = ((WorldServer) world).getChunkProvider().chunkGenerator;
        if (generator == null || !generator.getClass().getName().equals("com.canoestudio.retrofuturelushcave.terrain.ModernGenerator")) {
            return false;
        }
        try {
            synchronized (SulfurCaves.class) {
                if (gameDropsEdition < 0) {
                    gameDropsEdition = Class.forName("com.canoestudio.retrofuturelushcave.terrain.core.Editions", false,
                            generator.getClass().getClassLoader()).getField("GAME_DROPS").getInt(null);
                    editions = generator.getClass().getMethod("editions");
                }
            }
            return (((Integer) editions.invoke(generator)) & gameDropsEdition) != 0;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            // A Caves & Cliffs without the edition.
            gameDropsEdition = 0;
            return false;
        }
    }

    /** @return the 1.18 terrain's biome id at a block, or null in a world without it (Core's {@code ModernGeneration}) */
    @Nullable
    public static String modernBiome(World world, BlockPos pos) {
        // A direct call: this went through reflection, 0.4% of the server thread flying into new chunks (2026-12-01
        // Spark profile). Core 1.6.0, which this needs, always has it.
        try {
            return ModernGeneration.biomeId(world, pos);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Recent 1.18 biome columns per world, by cell: the ice caves' and the sulfur caves' masks read the same ones. */
    private static final Map<World, Map<Long, String[]>> COLUMNS = new WeakHashMap<World, Map<Long, String[]>>();

    /**
     * @return {@link #modernBiome} up a column, one id per 4 blocks from the world's bottom ({@code min}), as both
     *     caves' masks read it. Each cell's column was asked twice per chunk, a hundred lookups each time (2.3% of the
     *     server thread with the ice caves' mask, same profile).
     */
    public static String[] modernColumn(World world, int x, int z, int min, int height) {
        long key = ((long) x << 32 | (z & 0xFFFFFFFFL)) * 0x9E3779B97F4A7C15L;
        Map<Long, String[]> cache;
        synchronized (COLUMNS) {
            cache = COLUMNS.get(world);
            if (cache == null) {
                cache = new LinkedHashMap<Long, String[]>(256, 0.75F, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<Long, String[]> eldest) {
                        return size() > 1024;
                    }
                };
                COLUMNS.put(world, cache);
            }
            String[] known = cache.get(key);
            if (known != null && known.length == (height + 3) >> 2) {
                return known;
            }
        }
        String[] column = new String[(height + 3) >> 2];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = min; y < min + height; y += 4) {
            column[(y - min) >> 2] = modernBiome(world, p.setPos(x, y, z));
        }
        synchronized (COLUMNS) {
            cache.put(key, column);
        }
        return column;
    }

    // ------------------------------------------------------------------------------------------------- biomes

    /** The 1.12 stand-in for 26.2's high erosion and moderate continentalness: low land, not water or high ground. */
    static boolean lowland(@Nullable Biome biome) {
        if (biome == null || BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.BEACH)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.HILLS)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.MOUNTAIN)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.NETHER)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.END)) {
            return false;
        }
        return biome.getBaseHeight() < 0.45F;
    }

    /** @return true for blocks the bands replace: what 26.2's material rules and its stone features would have made */
    static boolean bandReplaceable(IBlockState state) {
        Block b = state.getBlock();
        if (b == Blocks.STONE || b == Blocks.DIRT || b == Blocks.GRAVEL || b instanceof net.minecraft.block.BlockOre
                || b instanceof net.minecraft.block.BlockRedstoneOre) {
            return true;
        }
        String path = b.getRegistryName() == null ? "" : b.getRegistryName().getPath();
        return path.equals("deepslate") || path.equals("tuff") || path.endsWith("_ore") && !path.contains("nether");
    }
}
