package com.canoestudio.retrofuturecore.copper;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public final class Oxidation {

    public static final float TRY_CHANCE = 0.05688889F;

    private static final Map<Block, Block> NEXT = new HashMap<Block, Block>();
    private static final Map<Block, Block> PREVIOUS = new HashMap<Block, Block>();
    private static final Map<Block, Block> WAXED = new HashMap<Block, Block>();
    private static final Map<Block, Block> UNWAXED = new HashMap<Block, Block>();
    private static final Map<Block, Integer> STAGE = new HashMap<Block, Integer>();

    private Oxidation() {
    }

    public static synchronized void chain(Block... stages) {
        for (int i = 0; i < stages.length; i++) {
            STAGE.put(stages[i], i);
            if (i + 1 < stages.length) {
                NEXT.put(stages[i], stages[i + 1]);
                PREVIOUS.put(stages[i + 1], stages[i]);
            }
        }
    }

    public static synchronized void waxed(Block plain, Block waxed) {
        WAXED.put(plain, waxed);
        UNWAXED.put(waxed, plain);
    }

    @Nullable
    public static synchronized Block next(Block b) {
        return NEXT.get(b);
    }

    @Nullable
    public static synchronized Block previous(Block b) {
        return PREVIOUS.get(b);
    }

    @Nullable
    public static synchronized Block waxedOf(Block b) {
        return WAXED.get(b);
    }

    @Nullable
    public static synchronized Block unwaxed(Block b) {
        return UNWAXED.get(b);
    }

    public static synchronized Block first(Block b) {
        Block p;
        while ((p = PREVIOUS.get(b)) != null) {
            b = p;
        }
        return b;
    }

    public static synchronized int stage(Block b) {
        Integer s = STAGE.get(b);
        return s == null ? -1 : s;
    }

    public static synchronized boolean isCopper(Block b) {
        return STAGE.containsKey(b) || UNWAXED.containsKey(b);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static IBlockState copy(IBlockState from, Block to) {
        IBlockState out = to.getDefaultState();
        for (IProperty p : from.getPropertyKeys()) {
            if (out.getPropertyKeys().contains(p)) {
                out = out.withProperty(p, from.getValue(p));
            }
        }
        return out;
    }

    public static void change(World world, BlockPos pos, IBlockState state, Block to) {
        if (state.getBlock() instanceof BlockDoor) {
            boolean lower = state.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.LOWER;
            BlockPos other = lower ? pos.up() : pos.down();
            IBlockState otherState = world.getBlockState(other);
            // The upper half first, so the lower half never sees a mismatched partner and breaks.
            if (otherState.getBlock() == state.getBlock()) {
                world.setBlockState(lower ? other : pos, copy(lower ? otherState : state, to), 2);
                world.setBlockState(lower ? pos : other, copy(lower ? state : otherState, to), 3);
                return;
            }
        }
        world.setBlockState(pos, copy(state, to), 3);
    }

    public static void randomTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (state.getBlock() instanceof BlockDoor && state.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.UPPER) {
            return;
        }
        Block next = next(state.getBlock());
        if (next == null || rand.nextFloat() >= TRY_CHANCE) {
            return;
        }
        if (rand.nextFloat() < ageChance(world, pos, stage(state.getBlock()))) {
            change(world, pos, state, next);
        }
    }

    public static float ageChance(World world, BlockPos pos, int age) {
        int same = 0;
        int older = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            int rx = 4 - Math.abs(dx);
            for (int dy = -rx; dy <= rx; dy++) {
                int rz = rx - Math.abs(dy);
                for (int dz = -rz; dz <= rz; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    p.setPos(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (!world.isBlockLoaded(p)) {
                        continue;
                    }
                    int other = stage(world.getBlockState(p).getBlock());
                    if (other < 0) {
                        continue;
                    }
                    if (other < age) {
                        return 0;
                    }
                    if (other > age) {
                        older++;
                    } else {
                        same++;
                    }
                }
            }
        }
        float f = (older + 1) / (float) (older + same + 1);
        return f * f * (age == 0 ? 0.75F : 1.0F);
    }
}
