package com.canoestudio.retrofuturethewildupdate.deepdark;

import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturethewildupdate.common.Owners;
import com.canoestudio.retrofuturethewildupdate.sculk.BlockSculkVein;
import com.canoestudio.retrofuturethewildupdate.sculk.SculkContent;
import com.canoestudio.retrofuturethewildupdate.sculk.gen.SculkPatch;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStone;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class DeepDarkFeatures implements IWorldGenerator {

    static final int SEARCH_RANGE = 20;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        try {
            features(chunkX, chunkZ, world);
        } catch (RuntimeException e) {
            com.canoestudio.retrofuturethewildupdate.common.Guard.caught("deep dark features", e);
        }
    }

    private static void features(int chunkX, int chunkZ, World world) {
        // A superflat world without decoration gets no features (1.12's flat generator decorates only with it).
        if (world.provider.getDimension() != 0 || !DeepDarkContent.enabled() || !SculkContent.enabled() || SculkContent.veinBlock() == null
                || !FlatWorlds.decoration(world)) {
            return;
        }
        DeepDarkPending pending = DeepDarkPending.of(world);
        int x0 = (chunkX << 4) + 8;
        int z0 = (chunkZ << 4) + 8;
        if (FlatWorlds.isFlat(world)) {
            // Superflat: one biome, the preset's; only a deep dark preset has the deep dark's features.
            if (DeepDark.flat(world.getBiomeProvider().getBiome(new BlockPos(x0 + 8, 0, z0 + 8), null))) {
                pending.features(chunkX, chunkZ);
            }
        } else if (DeepDark.modern(world) || column(world, x0 + 8, z0 + 8) || column(world, x0, z0) || column(world, x0 + 15, z0 + 15)) {
            pending.features(chunkX, chunkZ);
        }
        pending.runReady(world, chunkX, chunkZ, DeepDarkFeatures::decorate);
    }

    private static boolean column(World world, int x, int z) {
        return DeepDark.column(world, x, z, world.getBiomeProvider().getBiome(new BlockPos(x, 0, z), null));
    }

    static void decorate(World world, int chunkX, int chunkZ, DeepDarkPending.Entry entry) {
        Random random = chunkRandom(world.getSeed(), chunkX, chunkZ);
        int x0 = (chunkX << 4) + 8;
        int z0 = (chunkZ << 4) + 8;
        int shift = DeepDark.shift(world);
        int bottom = DeepDark.minY(world) < 0 ? DeepDark.minY(world) : -64;
        try (AutoCloseable full = WorldHeights.enterFullHeight()) {
            QuietGen.run(world, () -> {
                for (BlockPos p : entry.patches) {
                    SculkPatch.ANCIENT_CITY.place(world, random, p);
                }
                if (entry.features) {
                    place(world, random, x0, z0, shift, bottom);
                }
            });
        } catch (Exception e) {
            throw e instanceof RuntimeException ? (RuntimeException) e : new IllegalStateException(e);
        }
    }

    static Random chunkRandom(long worldSeed, int chunkX, int chunkZ) {
        Random r = new Random(worldSeed);
        long a = (r.nextLong() >> 2) + 1L;
        long b = (r.nextLong() >> 2) + 1L;
        return new Random((a * chunkX + b * chunkZ) ^ worldSeed ^ 0x5C01CDA4L);
    }

    private static void place(World world, Random random, int x0, int z0, int shift, int bottom) {
        int veins = 204 + random.nextInt(250 - 204 + 1);
        for (int i = 0; i < veins; i++) {
            BlockPos p = new BlockPos(x0 + random.nextInt(16), bottom + random.nextInt(256 - bottom + 1) + shift, z0 + random.nextInt(16));
            if (inWorld(world, p) && DeepDark.at(world, p)) {
                placeVein(world, p, random);
            }
        }
        for (int i = 0; i < 256; i++) {
            BlockPos p = new BlockPos(x0 + random.nextInt(16), bottom + random.nextInt(256 - bottom + 1) + shift, z0 + random.nextInt(16));
            if (!inWorld(world, p)) {
                continue;
            }
            if (DeepDark.at(world, p)) {
                SculkPatch.DEEP_DARK.place(world, random, p);
            }
        }
    }

    private static boolean inWorld(World world, BlockPos p) {
        return p.getY() > DeepDark.minY(world) && p.getY() < DeepDark.maxYExclusive(world);
    }

    // ---- MultifaceGrowthFeature

    static void placeVein(World world, BlockPos origin, Random random) {
        if (!airOrWater(world.getBlockState(origin))) {
            return;
        }
        List<EnumFacing> dirs = shuffled(EnumFacing.VALUES, random, null);
        if (grow(world, origin, random, dirs)) {
            return;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (EnumFacing dir : dirs) {
            p.setPos(origin);
            List<EnumFacing> others = shuffled(EnumFacing.VALUES, random, dir.getOpposite());
            for (int i = 0; i < SEARCH_RANGE; i++) {
                p.move(dir);
                IBlockState state = world.getBlockState(p);
                if (!airOrWater(state) && !BlockSculkVein.isVein(state)) {
                    break;
                }
                if (grow(world, p.toImmutable(), random, others)) {
                    return;
                }
            }
        }
    }

    private static boolean grow(World world, BlockPos pos, Random random, List<EnumFacing> dirs) {
        for (EnumFacing dir : dirs) {
            BlockPos support = pos.offset(dir);
            if (!canBePlacedOn(world.getBlockState(support))) {
                continue;
            }
            // MultifaceBlock.getStateForPlacement: the face must be free and its support sturdy.
            int mask = BlockSculkVein.isVein(world.getBlockState(pos)) ? BlockSculkVein.faces(world, pos) : 0;
            if (BlockSculkVein.has(mask, dir) || !BlockSculkVein.canAttachTo(world, dir, support)) {
                return false;
            }
            BlockSculkVein.set(world, pos, mask | BlockSculkVein.bit(dir), 2);
            // chance_of_spreading 1.0: random.nextFloat() < 1 always holds, but is still drawn.
            random.nextFloat();
            SculkContent.veinBlock().spreader().spreadFromFaceTowardRandomDirection(world, pos, dir, random);
            return true;
        }
        return false;
    }

    private static boolean airOrWater(IBlockState state) {
        return state.getMaterial() == Material.AIR || state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER;
    }

    static boolean canBePlacedOn(IBlockState state) {
        Block b = state.getBlock();
        if (b == Blocks.STONE) {
            BlockStone.EnumType t = state.getValue(BlockStone.VARIANT);
            return t == BlockStone.EnumType.STONE || t == BlockStone.EnumType.ANDESITE || t == BlockStone.EnumType.DIORITE
                    || t == BlockStone.EnumType.GRANITE;
        }
        for (String name : new String[] {"deepslate", "tuff", "calcite", "dripstone_block"}) {
            if (b != Blocks.AIR && b == Owners.block(Owners.CAVES_AND_CLIFFS, name)) {
                return true;
            }
        }
        return false;
    }

    static List<EnumFacing> shuffled(EnumFacing[] values, Random random, EnumFacing except) {
        List<EnumFacing> out = new ArrayList<EnumFacing>(Arrays.asList(values));
        if (except != null) {
            out.remove(except);
        }
        Collections.shuffle(out, random);
        return out;
    }

    public static final class Waiting {
        @SubscribeEvent
        public void worldTick(net.minecraftforge.fml.common.gameevent.TickEvent.WorldTickEvent event) {
            World world = event.world;
            if (event.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END || world.isRemote
                    || world.provider.getDimension() != 0 || !DeepDarkContent.enabled()) {
                return;
            }
            DeepDarkPending.of(world).tick(world, DeepDarkFeatures::decorate);
        }
    }

    public static final class Spawns {
        @SubscribeEvent
        public void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
            if (event.isSpawner() || event.getWorld().isRemote) {
                return;
            }
            World world = event.getWorld();
            // Caves & Cliffs' 1.18 terrain spawns from our biome there, whose lists are empty.
            if (DeepDark.modern(world)) {
                return;
            }
            if (DeepDark.at(world, new BlockPos(event.getX(), event.getY(), event.getZ()))) {
                event.setResult(Event.Result.DENY);
            }
        }
    }
}
