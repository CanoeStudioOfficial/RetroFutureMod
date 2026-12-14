package com.canoestudio.retrofutureupdateaquatic.water;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofutureupdateaquatic.common.fluidlogged.FluidloggedAccess;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidBlock;

public final class ShallowWater {

    public static final double JUMP_DEPTH = 0.4D;
    public static final int JUMP_TICKS = 10;
    public static final double SWIM_UP = 0.03999999910593033D;

    private ShallowWater() {
    }

    public static boolean on() {
        return WaterContent.enabled() && WaterContent.config().shallowJump;
    }

    public static double submergedHeight(Entity entity) {
        AxisAlignedBB box = entity.getEntityBoundingBox().shrink(0.001D);
        World world = entity.world;
        int x0 = MathHelper.floor(box.minX), x1 = MathHelper.ceil(box.maxX);
        int y0 = MathHelper.floor(box.minY), y1 = MathHelper.ceil(box.maxY);
        int z0 = MathHelper.floor(box.minZ), z1 = MathHelper.ceil(box.maxZ);
        double depth = 0.0D;
        BlockPos.PooledMutableBlockPos pos = BlockPos.PooledMutableBlockPos.retain();
        try {
            for (int x = x0; x < x1; x++) {
                for (int y = y0; y < y1; y++) {
                    for (int z = z0; z < z1; z++) {
                        pos.setPos(x, y, z);
                        IBlockState state = water(world, pos);
                        if (state == null) {
                            continue;
                        }
                        double surface = y + surfaceHeight(world, pos, state);
                        if (surface >= box.minY) {
                            depth = Math.max(depth, surface - box.minY);
                        }
                    }
                }
            }
        } finally {
            pos.release();
        }
        return depth;
    }

    @javax.annotation.Nullable
    static IBlockState water(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getMaterial() == Material.WATER) {
            return state;
        }
        if (!Waterlogging.hasWater(world, pos)) {
            return null;
        }
        // Fluidlogged API keeps flowing water too; RetroFutureCore's own waterlogging keeps only sources.
        return Waterlogging.isFluidloggedApi() ? FluidloggedAccess.fluidState(world, pos, state)
                : net.minecraft.init.Blocks.WATER.getDefaultState();
    }

    static double surfaceHeight(World world, BlockPos pos, IBlockState state) {
        if (Waterlogging.hasWater(world, pos.up())) {
            return 1.0D;
        }
        // Vanilla water first: Fluidlogged API makes BlockLiquid an IFluidBlock too, and Forge's filled
        // percentage counts in eighths, where 1.14.4's water height counts in ninths.
        if (state.getBlock() instanceof BlockLiquid && state.getPropertyKeys().contains(BlockLiquid.LEVEL)) {
            int level = state.getValue(BlockLiquid.LEVEL);
            // 1.12.2's level 0 is a source and 1-7 thinner and thinner; 8 and up are falling, as tall as a source.
            return (8 - (level >= 8 ? 0 : level)) / 9.0D;
        }
        if (state.getBlock() instanceof IFluidBlock) {
            return Math.abs(((IFluidBlock) state.getBlock()).getFilledPercentage(world, pos));
        }
        if (state.getPropertyKeys().contains(BlockLiquid.LEVEL)) {
            int level = state.getValue(BlockLiquid.LEVEL);
            return (8 - (level >= 8 ? 0 : level)) / 9.0D;
        }
        return 1.0D;
    }

    public static boolean canJumpNormally(EntityPlayer player) {
        if (!player.onGround || !player.isInWater() || player.isInLava() || player.capabilities.isFlying || player.isRiding()) {
            return false;
        }
        double depth = submergedHeight(player);
        return depth > 0.0D && depth <= JUMP_DEPTH;
    }
}
