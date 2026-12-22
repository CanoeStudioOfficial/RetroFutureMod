package com.canoestudio.retrofuturecore.compat;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.ferreusveritas.dynamictrees.ModConfigs;
import com.ferreusveritas.dynamictrees.api.TreeHelper;
import com.ferreusveritas.dynamictrees.api.TreeRegistry;
import com.ferreusveritas.dynamictrees.api.WorldGenRegistry;
import com.ferreusveritas.dynamictrees.blocks.BlockDynamicLeaves;
import com.ferreusveritas.dynamictrees.trees.Species;
import com.ferreusveritas.dynamictrees.util.SafeChunkBounds;
import com.ferreusveritas.dynamictrees.worldgen.BiomeDataBase;
import com.ferreusveritas.dynamictrees.worldgen.BiomeDataBasePopulatorJson;
import com.ferreusveritas.dynamictrees.worldgen.TreeGenerator;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The only class that links against Dynamic Trees (0.9.x for 1.12.2); loaded by {@link DynamicTrees} only when it is
 * installed.
 */
final class DynamicTreesLink {

    private static List<ResourceLocation> biomeData;

    private DynamicTreesLink() {
    }

    static void init(List<ResourceLocation> data) {
        biomeData = data;
        DynamicTreesLink handler = new DynamicTreesLink();
        MinecraftForge.EVENT_BUS.register(handler);
        MinecraftForge.TERRAIN_GEN_BUS.register(handler);
    }

    /** The world's biome database, or null where Dynamic Trees leaves the dimension alone. */
    @Nullable
    private static BiomeDataBase database(World world) {
        if (!ModConfigs.worldGen) {
            return null;
        }
        int dim = world.provider.getDimension();
        BiomeDataBase db = TreeGenerator.getTreeGenerator().getBiomeDataBase(dim);
        if (db == null || db == TreeGenerator.DIMENSIONBLACKLISTED || ModConfigs.dimensionBlacklist.contains(dim)) {
            return null;
        }
        return db;
    }

    /** Whether Dynamic Trees generates trees in this world's dimension at all. */
    static boolean active(World world) {
        return database(world) != null;
    }

    static boolean vanillaCactus() {
        return ModConfigs.vanillaCactusWorldGen;
    }

    static boolean replacesTrees(World world, Biome biome) {
        BiomeDataBase db = database(world);
        return db != null && db.getEntry(biome).shouldCancelVanillaTreeGen();
    }

    /**
     * After Dynamic Trees' own handler: the TREE, BIG_SHROOM and CACTUS decorations follow the biome that decorates
     * the chunk (corner + 16, as {@code ChunkGeneratorOverworld.populate} picks it), not the corner's. A DENY is lifted
     * only where Dynamic Trees' rule for the corner's biome explains it.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void decorate(DecorateBiomeEvent.Decorate event) {
        DecorateBiomeEvent.Decorate.EventType type = event.getType();
        if (type != DecorateBiomeEvent.Decorate.EventType.TREE && type != DecorateBiomeEvent.Decorate.EventType.BIG_SHROOM
                && (type != DecorateBiomeEvent.Decorate.EventType.CACTUS || ModConfigs.vanillaCactusWorldGen)) {
            return;
        }
        World world = event.getWorld();
        if (world == null || world.isRemote) {
            return;
        }
        BiomeDataBase db = database(world);
        if (db == null) {
            return;
        }
        ChunkPos chunk = event.getChunkPos();
        Biome corner = world.getBiome(chunk.getBlock(0, 0, 0));
        Biome decorating = world.getBiome(chunk.getBlock(16, 0, 16));
        if (corner == decorating) {
            return;
        }
        event.setResult(DynamicTrees.decide(db.getEntry(corner).shouldCancelVanillaTreeGen(),
                db.getEntry(decorating).shouldCancelVanillaTreeGen(), event.getResult()));
    }

    /** The backports' worldgen JSONs, before the pack's {@code worldgen.json} (Dynamic Trees registers that last). */
    @SubscribeEvent
    public void populators(WorldGenRegistry.BiomeDataBasePopulatorRegistryEvent event) {
        List<ResourceLocation> data;
        synchronized (biomeData) {
            data = new ArrayList<ResourceLocation>(biomeData);
        }
        for (ResourceLocation json : data) {
            try {
                event.register(new BiomeDataBasePopulatorJson(json));
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.warn("Dynamic Trees could not read {}.", json, e);
            }
        }
    }

    /** Dynamic Trees' species by Core's name: {@code modid:name}, or a bare name of its own; null where it has none. */
    @Nullable
    private static Species find(String name) {
        Species species = TreeRegistry.findSpecies(name.indexOf(':') >= 0 ? new ResourceLocation(name)
                : new ResourceLocation(DynamicTrees.MOD_ID, name));
        return species == null || !species.isValid() ? null : species;
    }

    /** Whether Dynamic Trees has this species, registered and valid. */
    static boolean has(String name) {
        return find(name) != null;
    }

    static boolean grow(World world, BlockPos pos, Random random, String name, int radius) {
        Species species = find(name);
        if (species == null) {
            return false;
        }
        BlockPos root = pos.down();
        IBlockState soil = world.getBlockState(root);
        if (!species.isAcceptableSoilForWorldgen(world, root, soil)) {
            return false;
        }
        return species.generate(world, root, world.getBiome(pos), random, radius, new SafeChunkBounds(world, new ChunkPos(pos)));
    }

    // ------------------------------------------------------------------
    // Hydration (1..7) and outer leaves
    //
    // Dynamic Trees 1.12 stores its hydration in a 2 bit property, so the block itself only knows 1..4. The value's
    // meaning, however, is the same as the 1.20 one: leaves close to a branch are well hydrated and the ones on the
    // outside are not. This widens it to the 1.20 scale (1..7) using both signals: the stored level, and the
    // distance to the nearest branch, which is what the 1.20 cell kits describe.
    // ------------------------------------------------------------------

    /** How far the distance search walks before giving up, matching the widest 1.20 smother radius. */
    private static final int MAX_HYDRATION = 7;
    private static final int SEARCH_BUDGET = 512;

    private static final Map<Block, Function<EnumFacing, IBlockState>> OUTER_LEAVES =
            new ConcurrentHashMap<Block, Function<EnumFacing, IBlockState>>();

    static void registerOuterLeaves(Block block, Function<EnumFacing, IBlockState> states) {
        if (block != null && states != null) {
            OUTER_LEAVES.put(block, states);
        }
    }

    static boolean isOuterLeaves(IBlockState state) {
        return state != null && OUTER_LEAVES.containsKey(state.getBlock());
    }

    /**
     * @return the hydration of the leaves at this position on the 1.20 scale (1..7), or 0 when the position does
     * not hold dynamic leaves
     */
    static int hydration(World world, BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDynamicLeaves)) {
            return 0;
        }

        int stored = state.getValue(BlockDynamicLeaves.HYDRO);
        int byCell = clamp((stored - 1) * 2 + 1, 1, MAX_HYDRATION);
        int byDistance = hydrationByDistance(world, pos);
        return byDistance > 0 ? Math.min(byCell, byDistance) : byCell;
    }

    /**
     * Walks the leaves of this tree until it reaches a branch.
     *
     * @return 1..7, 7 being next to the branch, or 0 when no branch was found within the budget
     */
    private static int hydrationByDistance(World world, BlockPos pos) {
        Set<BlockPos> seen = new HashSet<BlockPos>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<BlockPos>();
        ArrayDeque<Integer> depths = new ArrayDeque<Integer>();
        queue.add(pos);
        depths.add(0);
        seen.add(pos);
        int visited = 0;

        while (!queue.isEmpty() && visited < SEARCH_BUDGET) {
            BlockPos at = queue.poll();
            int depth = depths.poll();
            if (depth >= MAX_HYDRATION) {
                continue;
            }
            for (EnumFacing dir : EnumFacing.VALUES) {
                BlockPos next = at.offset(dir);
                if (!world.isBlockLoaded(next) || !seen.add(next)) {
                    continue;
                }
                visited++;
                IBlockState nextState = world.getBlockState(next);
                if (TreeHelper.isBranch(nextState)) {
                    return clamp(MAX_HYDRATION + 1 - (depth + 1), 1, MAX_HYDRATION);
                }
                if (nextState.getBlock() instanceof BlockDynamicLeaves) {
                    queue.add(next);
                    depths.add(depth + 1);
                }
            }
        }
        return 0;
    }

    /**
     * Grows the outer leaves around a leaf according to its hydration, the 1.20 behaviour: only the leaves on the
     * outside of the canopy (further from the branch than the smother radius allows) carry them.
     *
     * @param smotherLeavesMax the leaves' smother value, which is also their canopy radius in the 1.20 model
     * @return 0 when nothing happened, 1 when outer leaves were placed
     */
    static int updateOuterLeaves(World world, BlockPos pos, int smotherLeavesMax) {
        if (world == null || pos == null || world.isRemote || OUTER_LEAVES.isEmpty()) {
            return 0;
        }
        int hydration = hydration(world, pos);
        if (hydration <= 0) {
            return 0;
        }
        // The canopy radius tells where the outside is: leaves deeper than it are the well hydrated core.
        int outer = MAX_HYDRATION + 1 - clamp(smotherLeavesMax, 1, MAX_HYDRATION);
        if (hydration > outer) {
            return 0;
        }
        return growOuterLeaves(world, pos, world.rand) > 0 ? 1 : 0;
    }

    private static int growOuterLeaves(World world, BlockPos pos, Random rand) {
        if (rand.nextFloat() > 0.95f) {
            return 0;
        }
        int placed = 0;
        for (EnumFacing dir : EnumFacing.VALUES) {
            if (dir == EnumFacing.DOWN) {
                continue;
            }
            BlockPos target = pos.offset(dir);
            if (!world.isAirBlock(target) || !world.isBlockLoaded(target)) {
                continue;
            }
            for (Map.Entry<Block, Function<EnumFacing, IBlockState>> entry : OUTER_LEAVES.entrySet()) {
                IBlockState state = entry.getValue().apply(dir);
                if (state != null && state.getBlock() == entry.getKey()) {
                    world.setBlockState(target, state, 3);
                    placed++;
                    break;
                }
            }
        }
        return placed;
    }

    private static int clamp(int value, int min, int max) {
        return value < min ? min : (value > max ? max : value);
    }
}
