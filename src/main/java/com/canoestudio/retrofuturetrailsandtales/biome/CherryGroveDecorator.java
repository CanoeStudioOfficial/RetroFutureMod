package com.canoestudio.retrofuturetrailsandtales.biome;

import com.canoestudio.retrofuturetrailsandtales.cherry.BlockPinkPetals;
import com.canoestudio.retrofuturetrailsandtales.cherry.CherryContent;
import com.canoestudio.retrofuturetrailsandtales.cherry.CherryTree;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockSilverfish;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockMatcher;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeDecorator;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.feature.WorldGenLiquids;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.OreGenEvent;
import net.minecraftforge.event.terraingen.TerrainGen;

import java.util.Random;

public class CherryGroveDecorator extends BiomeDecorator {

    public static final double NOISE_LEVEL = -0.8D;
    public static final int TALL_GRASS_ABOVE = 7;
    public static final int TALL_GRASS_BELOW = 0;
    public static final int TALL_GRASS_RARITY = 32;
    public static final int TALL_GRASS_TRIES = 96;
    public static final int GRASS_ABOVE = 10;
    public static final int GRASS_BELOW = 5;
    public static final int GRASS_TRIES = 32;
    public static final int PATCH_SPREAD = 7;
    public static final int PATCH_Y_SPREAD = 3;
    public static final int PETALS_ABOVE = 10;
    public static final int PETALS_BELOW = 5;
    public static final int PETALS_TRIES = 96;
    public static final int PETALS_SPREAD = 6;
    public static final int PETALS_Y_SPREAD = 2;
    public static final int TREES = 10;
    public static final int TREES_EXTRA = 11;
    public static final int TREES_EXTRA_WEIGHT = 1;
    public static final int TREES_TOTAL_WEIGHT = 10;

    public static final int EMERALD_MIN = 3;
    public static final int EMERALD_EXTRA = 6;
    public static final int SILVERFISH_VEINS = 7;

    private final WorldGenMinable silverfish = new WorldGenMinable(
            Blocks.MONSTER_EGG.getDefaultState().withProperty(BlockSilverfish.VARIANT, BlockSilverfish.EnumType.STONE), 9);

    static java.util.List<BlockPos> treeTries;
    static long[] stats;

    @Override
    protected void genDecorations(Biome biome, World world, Random random) {
        ChunkPos chunk = new ChunkPos(this.chunkPos);
        MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Pre(world, random, chunk));

        // Ores: 1.12.2's ores, then the disks.
        generateOres(world, random);
        disks(world, random, chunk);
        emeralds(world, random, chunk);
        // Underground decoration: infested stone.
        if (TerrainGen.generateOre(world, random, this.silverfish, this.chunkPos, OreGenEvent.GenerateMinable.EventType.SILVERFISH)) {
            for (int i = 0; i < SILVERFISH_VEINS; i++) {
                this.silverfish.generate(world, random, this.chunkPos.add(random.nextInt(16), random.nextInt(64), random.nextInt(16)));
            }
        }
        springs(world, random, chunk);

        if (stats != null) {
            stats[0]++;
        }
        // Vegetation, 1.20.6's order.
        boolean above = BiomeCherryGrove.infoNoise(this.chunkPos.getX() / 200.0D, this.chunkPos.getZ() / 200.0D) >= NOISE_LEVEL;
        if (!CherryGroveContent.generatorPlaces(world, "patch_tall_grass_2")
                && TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.GRASS)) {
            int count = above ? TALL_GRASS_ABOVE : TALL_GRASS_BELOW;
            for (int i = 0; i < count; i++) {
                if (random.nextFloat() >= 1.0F / TALL_GRASS_RARITY) {
                    continue;
                }
                BlockPos at = motionBlocking(world, inSquare(random));
                if (inGrove(world, at)) {
                    tallGrassPatch(world, random, at);
                }
            }
        }
        if (!CherryGroveContent.generatorPlaces(world, "patch_grass_plain")
                && TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.GRASS)) {
            IBlockState grass = Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS);
            int count = above ? GRASS_ABOVE : GRASS_BELOW;
            for (int i = 0; i < count; i++) {
                BlockPos at = worldSurfaceWG(world, inSquare(random));
                if (inGrove(world, at)) {
                    int n = patch(world, random, at, GRASS_TRIES, PATCH_SPREAD, PATCH_Y_SPREAD, grass, null);
                    if (stats != null) {
                        stats[1]++;
                        stats[2] += n;
                    }
                }
            }
        }
        BlockPinkPetals petals = CherryContent.petals;
        if (petals != null && !CherryGroveContent.generatorPlaces(world, "flower_cherry")
                && TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.FLOWERS)) {
            int count = above ? PETALS_ABOVE : PETALS_BELOW;
            for (int i = 0; i < count; i++) {
                BlockPos at = motionBlocking(world, inSquare(random));
                if (inGrove(world, at)) {
                    int n = patch(world, random, at, PETALS_TRIES, PETALS_SPREAD, PETALS_Y_SPREAD, null, petals);
                    if (stats != null) {
                        stats[3]++;
                        stats[4] += n;
                        stats[5] += at.getY() > worldSurfaceWG(world, at).getY() ? 1 : 0;
                    }
                }
            }
        }
        if (CherryContent.sapling != null && !CherryGroveContent.generatorPlaces(world, "trees_cherry")
                && TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.TREE)) {
            int count = random.nextInt(TREES_TOTAL_WEIGHT) < TREES_TOTAL_WEIGHT - TREES_EXTRA_WEIGHT ? TREES : TREES_EXTRA;
            for (int i = 0; i < count; i++) {
                BlockPos column = inSquare(random);
                BlockPos floor = oceanFloor(world, column);
                if (worldSurfaceWG(world, column).getY() - oceanFloorWG(world, column).getY() > 0 || !inGrove(world, floor) || !saplingSurvives(world, floor)) {
                    continue;
                }
                // 1.20's TreeFeature checks the trunk's own block too (CherryTree leaves it to the sapling's
                // grower, which has just cleared it): pink petals there, as often as not, stop the tree.
                if (!validTreePos(world, floor)) {
                    continue;
                }
                if (treeTries != null) {
                    treeTries.add(floor);
                }
                // With Dynamic Trees - Backport, a dynamic cherry grows in the static one's place; where Dynamic Trees
                // refuses the spot (its soil, no room), nothing grows, as in its own worldgen.
                if (com.canoestudio.retrofuturecore.compat.DynamicTrees.has(world, floor, "dtbackport:cherry")) {
                    com.canoestudio.retrofuturecore.compat.DynamicTrees.grow(world, floor, random, "dtbackport:cherry");
                } else {
                    new CherryTree(false).generate(world, random, floor);
                }
            }
        }

        MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Post(world, random, chunk));
    }

    private BlockPos inSquare(Random random) {
        return this.chunkPos.add(random.nextInt(16) + 8, 0, random.nextInt(16) + 8);
    }

    static boolean inGrove(World world, BlockPos pos) {
        return world.getBiome(pos) == CherryGroveContent.biome;
    }

    private static final java.util.Set<String> REPLACEABLE_BY_TREES = new java.util.HashSet<String>(java.util.Arrays.asList(
            "glow_lichen", "hanging_roots", "seagrass", "tall_seagrass", "pitcher_plant", "warped_roots", "nether_sprouts",
            "crimson_roots", "short_grass"));

    static boolean validTreePos(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (block.isAir(state, world, pos) || state.getMaterial() == Material.LEAVES || state.getMaterial() == Material.WATER
                || block instanceof net.minecraft.block.BlockTallGrass || block instanceof net.minecraft.block.BlockDeadBush
                || block instanceof net.minecraft.block.BlockVine || block instanceof BlockDoublePlant) {
            return true;
        }
        return block.getRegistryName() != null && REPLACEABLE_BY_TREES.contains(block.getRegistryName().getPath());
    }

    static boolean saplingSurvives(World world, BlockPos pos) {
        return CherryContent.sapling.canBlockStay(world, pos, CherryContent.sapling.getDefaultState());
    }

    // --- 1.12.2's ore-step extras -------------------------------------------------------------------------------

    private void disks(World world, Random random, ChunkPos chunk) {
        if (TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.SAND)) {
            for (int i = 0; i < this.sandPatchesPerChunk; ++i) {
                this.sandGen.generate(world, random, world.getTopSolidOrLiquidBlock(this.chunkPos.add(random.nextInt(16) + 8, 0, random.nextInt(16) + 8)));
            }
        }
        if (TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.CLAY)) {
            for (int i = 0; i < this.clayPerChunk; ++i) {
                this.clayGen.generate(world, random, world.getTopSolidOrLiquidBlock(this.chunkPos.add(random.nextInt(16) + 8, 0, random.nextInt(16) + 8)));
            }
        }
        if (TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.SAND_PASS2)) {
            for (int i = 0; i < this.gravelPatchesPerChunk; ++i) {
                this.gravelGen.generate(world, random, world.getTopSolidOrLiquidBlock(this.chunkPos.add(random.nextInt(16) + 8, 0, random.nextInt(16) + 8)));
            }
        }
    }

    private void emeralds(World world, Random random, ChunkPos chunk) {
        net.minecraft.world.gen.feature.WorldGenerator none = new net.minecraft.world.gen.feature.WorldGenerator() {
            @Override
            public boolean generate(World w, Random r, BlockPos p) {
                return false;
            }
        };
        if (!TerrainGen.generateOre(world, random, none, this.chunkPos, OreGenEvent.GenerateMinable.EventType.EMERALD)) {
            return;
        }
        int n = EMERALD_MIN + random.nextInt(EMERALD_EXTRA);
        for (int i = 0; i < n; ++i) {
            BlockPos at = this.chunkPos.add(random.nextInt(16), random.nextInt(28) + 4, random.nextInt(16));
            IBlockState state = world.getBlockState(at);
            if (state.getBlock().isReplaceableOreGen(state, world, at, BlockMatcher.forBlock(Blocks.STONE))) {
                // Flag 16: no observer updates, which would reach the chunk to the north or west (1.12.2's own emeralds do).
                world.setBlockState(at, Blocks.EMERALD_ORE.getDefaultState(), 2 | 16);
            }
        }
    }

    private void springs(World world, Random random, ChunkPos chunk) {
        if (!this.generateFalls) {
            return;
        }
        if (TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.LAKE_WATER)) {
            for (int i = 0; i < 50; ++i) {
                int x = random.nextInt(16) + 8;
                int z = random.nextInt(16) + 8;
                int y = random.nextInt(248) + 8;
                if (y > 0) {
                    new WorldGenLiquids(Blocks.FLOWING_WATER).generate(world, random, this.chunkPos.add(x, random.nextInt(y), z));
                }
            }
        }
        if (TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.LAKE_LAVA)) {
            for (int i = 0; i < 20; ++i) {
                int x = random.nextInt(16) + 8;
                int z = random.nextInt(16) + 8;
                int y = random.nextInt(random.nextInt(random.nextInt(240) + 8) + 8);
                new WorldGenLiquids(Blocks.FLOWING_LAVA).generate(world, random, this.chunkPos.add(x, y, z));
            }
        }
    }

    // --- 1.20's random patch ------------------------------------------------------------------------------------

    static int patch(World world, Random random, BlockPos origin, int tries, int spread, int ySpread,
                     IBlockState state, BlockPinkPetals petals) {
        return patch(world, random, origin, tries, spread, ySpread, state, petals, 2 | 16);
    }

    public static int bonemealPetals(World world, Random random, BlockPos origin) {
        BlockPinkPetals petals = CherryContent.petals;
        if (petals == null) {
            return 0;
        }
        // 1.20's features set blocks with flag 2 (to clients, no neighbor updates), at worldgen and from bone meal alike.
        return patch(world, random, origin, PETALS_TRIES, PETALS_SPREAD, PETALS_Y_SPREAD, null, petals, 2);
    }

    static int patch(World world, Random random, BlockPos origin, int tries, int spread, int ySpread,
                     IBlockState state, BlockPinkPetals petals, int flags) {
        int placed = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            at.setPos(origin.getX() + random.nextInt(spread + 1) - random.nextInt(spread + 1),
                    origin.getY() + random.nextInt(ySpread + 1) - random.nextInt(ySpread + 1),
                    origin.getZ() + random.nextInt(spread + 1) - random.nextInt(spread + 1));
            // The air filter comes first; the state is drawn only for a try that passes it.
            if (!world.isAirBlock(at)) {
                continue;
            }
            IBlockState place = state;
            if (petals != null) {
                // weighted_state_provider: 16 entries of weight 1, in the data file's order (amount, then facing).
                int pick = random.nextInt(16);
                place = petals.getDefaultState().withProperty(BlockPinkPetals.FACING, FACINGS[pick & 3])
                        .withProperty(BlockPinkPetals.AMOUNT, 1 + (pick >> 2));
            }
            if (canStand(world, at, place)) {
                world.setBlockState(at.toImmutable(), place, flags);
                placed++;
            }
        }
        return placed;
    }

    private static final EnumFacing[] FACINGS = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};

    static int tallGrassPatch(World world, Random random, BlockPos origin) {
        int placed = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < TALL_GRASS_TRIES; i++) {
            at.setPos(origin.getX() + random.nextInt(PATCH_SPREAD + 1) - random.nextInt(PATCH_SPREAD + 1),
                    origin.getY() + random.nextInt(PATCH_Y_SPREAD + 1) - random.nextInt(PATCH_Y_SPREAD + 1),
                    origin.getZ() + random.nextInt(PATCH_SPREAD + 1) - random.nextInt(PATCH_SPREAD + 1));
            BlockPos pos = at.toImmutable();
            // 1.20: the lower half's soil, then air above it for the upper half.
            if (world.isAirBlock(pos) && Blocks.DOUBLE_PLANT.canPlaceBlockAt(world, pos)) {
                Blocks.DOUBLE_PLANT.placeAt(world, pos, BlockDoublePlant.EnumPlantType.GRASS, 2 | 16);
                placed++;
            }
        }
        return placed;
    }

    private static boolean canStand(World world, BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof BlockBush) {
            return ((BlockBush) block).canBlockStay(world, pos, state);
        }
        return block.canPlaceBlockAt(world, pos);
    }

    // --- 1.20's heightmaps --------------------------------------------------------------------------------------

    public static BlockPos worldSurface(World world, BlockPos column) {
        return scan(world, column, 0);
    }

    public static BlockPos motionBlocking(World world, BlockPos column) {
        return scan(world, column, 1);
    }

    public static BlockPos oceanFloor(World world, BlockPos column) {
        return scan(world, column, 2);
    }

    public static BlockPos worldSurfaceWG(World world, BlockPos column) {
        return scan(world, column, 3);
    }

    public static BlockPos oceanFloorWG(World world, BlockPos column) {
        return scan(world, column, 4);
    }

    static boolean feature(IBlockState state, Material m) {
        return m == Material.PLANTS || m == Material.VINE || m == Material.LEAVES || m == Material.WEB
                || state.getBlock() instanceof BlockBush || state.getBlock() instanceof net.minecraft.block.BlockLog;
    }

    private static BlockPos scan(World world, BlockPos column, int kind) {
        Chunk chunk = world.getChunk(column);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(column.getX(), chunk.getTopFilledSegment() + 16, column.getZ());
        while (pos.getY() > 0) {
            pos.setY(pos.getY() - 1);
            IBlockState state = chunk.getBlockState(pos);
            Material m = state.getMaterial();
            boolean hit;
            if (kind == 0) {
                hit = m != Material.AIR;
            } else if (kind == 1) {
                hit = m.blocksMovement() || m.isLiquid();
            } else if (kind == 2) {
                hit = m.blocksMovement();
            } else if (kind == 3) {
                hit = m != Material.AIR && !feature(state, m);
            } else {
                hit = m.blocksMovement() && !feature(state, m);
            }
            if (hit) {
                return pos.up().toImmutable();
            }
        }
        return new BlockPos(column.getX(), 0, column.getZ());
    }
}
