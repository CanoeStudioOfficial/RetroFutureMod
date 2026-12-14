package com.canoestudio.retrofuturethewildupdate.swamp;

import com.canoestudio.retrofuturethewildupdate.mangrove.BlockPropagule;
import com.canoestudio.retrofuturethewildupdate.mangrove.MangroveContent;
import com.canoestudio.retrofuturethewildupdate.mangrove.WorldGenMangroveTree;
import com.canoestudio.retrofuturethewildupdate.mud.MudContent;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeDecorator;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.feature.WorldGenLiquids;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.TerrainGen;

import java.util.Random;

public class MangroveSwampDecorator extends BiomeDecorator {

    public static final int TREE_COUNT = 25;
    public static final int TREE_MAX_WATER_DEPTH = 5;
    public static final float TALL_CHANCE = 0.85F;
    public static final int GRASS_PATCHES = 5;
    public static final int GRASS_TRIES = 32;
    public static final int DEAD_BUSH_TRIES = 4;
    public static final int LILY_PATCHES = 4;
    public static final int LILY_TRIES = 10;

    @Override
    protected void genDecorations(Biome biome, World world, Random random) {
        ChunkPos chunk = new ChunkPos(this.chunkPos);
        MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Pre(world, random, chunk));
        generateOres(world, random);

        if (!SwampContent.generatorPlaces(world, "disk_grass")
                && TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.CUSTOM)) {
            BlockPos floor = oceanFloor(world, inSquare(random)).down();
            Block mud = MudContent.mud();
            if (mud != null && world.getBlockState(floor).getBlock() == mud) {
                diskGrass(world, random, floor);
            }
        }
        if (!SwampContent.generatorPlaces(world, "disk_clay")
                && TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.CLAY)) {
            BlockPos above = oceanFloor(world, inSquare(random));
            if (world.getBlockState(above).getMaterial() == Material.WATER) {
                diskClay(world, random, above);
            }
        }

        springs(world, random, chunk);

        if (!SwampContent.generatorPlaces(world, "trees_mangrove")
                && TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.TREE)) {
            for (int i = 0; i < TREE_COUNT; i++) {
                BlockPos column = inSquare(random);
                BlockPos floor = oceanFloor(world, column);
                if (worldSurface(world, column).getY() - floor.getY() > TREE_MAX_WATER_DEPTH || !propaguleSurvives(world, floor)) {
                    continue;
                }
                // mangrove_vegetation: tall_mangrove_checked at 0.85, else mangrove_checked; each checks the
                // propagule again.
                boolean tall = random.nextFloat() < TALL_CHANCE;
                if (propaguleSurvives(world, floor)) {
                    // With Dynamic Trees - Backport, a dynamic mangrove grows in the static one's place.
                    String species = tall ? "dtbackport:tallmangrove" : "dtbackport:mangrove";
                    if (com.canoestudio.retrofuturecore.compat.DynamicTrees.has(world, floor, species)) {
                        com.canoestudio.retrofuturecore.compat.DynamicTrees.grow(world, floor, random, species);   // a refused spot stays empty
                    } else {
                        new WorldGenMangroveTree(false, tall).generate(world, random, floor);
                    }
                }
            }
        }

        if (TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.GRASS)) {
            IBlockState grass = Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS);
            for (int i = 0; i < GRASS_PATCHES; i++) {
                patch(world, random, worldSurface(world, inSquare(random)), grass, GRASS_TRIES);
            }
        }
        if (TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.DEAD_BUSH)) {
            patch(world, random, worldSurface(world, inSquare(random)), Blocks.DEADBUSH.getDefaultState(), DEAD_BUSH_TRIES);
        }
        if (TerrainGen.decorate(world, random, chunk, DecorateBiomeEvent.Decorate.EventType.LILYPAD)) {
            for (int i = 0; i < LILY_PATCHES; i++) {
                patch(world, random, worldSurface(world, inSquare(random)), Blocks.WATERLILY.getDefaultState(), LILY_TRIES);
            }
        }

        MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Post(world, random, chunk));
    }

    private BlockPos inSquare(Random random) {
        return this.chunkPos.add(random.nextInt(16) + 8, 0, random.nextInt(16) + 8);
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

    // --- heightmaps -----------------------------------------------------------------------------

    public static BlockPos worldSurface(World world, BlockPos column) {
        Chunk chunk = world.getChunk(column);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(column.getX(), chunk.getTopFilledSegment() + 16, column.getZ());
        while (pos.getY() > 0) {
            pos.setY(pos.getY() - 1);
            if (chunk.getBlockState(pos).getMaterial() != Material.AIR) {
                return pos.up();
            }
        }
        return new BlockPos(column.getX(), 0, column.getZ());
    }

    public static BlockPos oceanFloor(World world, BlockPos column) {
        Chunk chunk = world.getChunk(column);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(column.getX(), chunk.getTopFilledSegment() + 16, column.getZ());
        while (pos.getY() > 0) {
            pos.setY(pos.getY() - 1);
            if (chunk.getBlockState(pos).getMaterial().blocksMovement()) {
                return pos.up();
            }
        }
        return new BlockPos(column.getX(), 0, column.getZ());
    }

    static boolean propaguleSurvives(World world, BlockPos pos) {
        BlockPropagule propagule = MangroveContent.propagule();
        return propagule != null && propagule.canBlockStay(world, pos, propagule.getDefaultState());
    }

    // --- features -------------------------------------------------------------------------------

    static int patch(World world, Random random, BlockPos origin, IBlockState state, int tries) {
        Block block = state.getBlock();
        int placed = 0;
        for (int i = 0; i < tries; i++) {
            BlockPos p = origin.add(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4),
                    random.nextInt(8) - random.nextInt(8));
            if (p.getY() <= 0 || p.getY() >= 255 || !world.isAirBlock(p)) {
                continue;
            }
            if (block instanceof net.minecraft.block.BlockBush && !((net.minecraft.block.BlockBush) block).canBlockStay(world, p, state)) {
                continue;
            }
            world.setBlockState(p, state, 2);
            placed++;
        }
        return placed;
    }

    static void diskGrass(World world, Random random, BlockPos center) {
        Block mud = MudContent.mud();
        int radius = 2 + random.nextInt(5);
        disk(world, center, radius, 2, new Disk() {
            @Override
            public boolean target(IBlockState state) {
                return isPlainDirt(state) || state.getBlock() == mud;
            }

            @Override
            public IBlockState place(World world, BlockPos pos) {
                IBlockState above = world.getBlockState(pos.up());
                boolean covered = above.getMaterial().isSolid() || above.getMaterial() == Material.WATER;
                return covered ? Blocks.DIRT.getDefaultState() : Blocks.GRASS.getDefaultState();
            }
        });
    }

    static void diskClay(World world, Random random, BlockPos center) {
        int radius = 2 + random.nextInt(2);
        disk(world, center, radius, 1, new Disk() {
            @Override
            public boolean target(IBlockState state) {
                return isPlainDirt(state) || state.getBlock() == Blocks.CLAY;
            }

            @Override
            public IBlockState place(World world, BlockPos pos) {
                return Blocks.CLAY.getDefaultState();
            }
        });
    }

    private static boolean isPlainDirt(IBlockState state) {
        return state.getBlock() == Blocks.DIRT && state.getValue(BlockDirt.VARIANT) == BlockDirt.DirtType.DIRT;
    }

    private interface Disk {
        boolean target(IBlockState state);

        IBlockState place(World world, BlockPos pos);
    }

    private static void disk(World world, BlockPos center, int radius, int halfHeight, Disk disk) {
        int top = center.getY() + halfHeight;
        int bottom = center.getY() - halfHeight - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                for (int y = top; y > bottom; y--) {
                    pos.setPos(center.getX() + dx, y, center.getZ() + dz);
                    if (disk.target(world.getBlockState(pos))) {
                        world.setBlockState(pos, disk.place(world, pos), 2);
                    }
                }
            }
        }
    }
}
