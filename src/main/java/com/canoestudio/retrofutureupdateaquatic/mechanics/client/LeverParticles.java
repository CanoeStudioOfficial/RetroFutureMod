package com.canoestudio.retrofutureupdateaquatic.mechanics.client;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;

import net.minecraft.block.BlockLever;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRedstone;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/**
 * P15: a lever that is on gives off a small redstone particle now and then (1.13, 17w48a; 1.14.4's
 * {@code LeverBlock.animateTick}): a quarter of its display ticks, at the tip of the handle, half a redstone
 * torch's size. Called from {@code BlockLever.randomDisplayTick}, which the patch adds; client only.
 */
public final class LeverParticles {

    private LeverParticles() {
    }

    public static void animate(IBlockState state, World world, BlockPos pos, Random rand) {
        if (!ModConfig.mechanics.leverParticles || !state.getPropertyKeys().contains(BlockLever.POWERED)
                || !state.getPropertyKeys().contains(BlockLever.FACING)) {
            return;
        }
        if (state.getValue(BlockLever.POWERED) && rand.nextFloat() < 0.25F) {
            spawn(state, world, pos, 0.5F);
        }
    }

    /** 1.14.4's {@code addParticles}, with 1.12.2's orientation read as 1.13's flattening reads it. */
    static void spawn(IBlockState state, World world, BlockPos pos, float scale) {
        BlockLever.EnumOrientation o = state.getValue(BlockLever.FACING);
        EnumFacing horizontal;
        EnumFacing face;
        switch (o) {
            case DOWN_X: horizontal = EnumFacing.WEST; face = EnumFacing.DOWN; break;
            case DOWN_Z: horizontal = EnumFacing.NORTH; face = EnumFacing.DOWN; break;
            case UP_X: horizontal = EnumFacing.WEST; face = EnumFacing.UP; break;
            case UP_Z: horizontal = EnumFacing.NORTH; face = EnumFacing.UP; break;
            default: horizontal = o.getFacing(); face = o.getFacing(); break;
        }
        EnumFacing a = horizontal.getOpposite();
        EnumFacing b = face.getOpposite();
        double x = pos.getX() + 0.5D + 0.1D * a.getXOffset() + 0.2D * b.getXOffset();
        double y = pos.getY() + 0.5D + 0.1D * a.getYOffset() + 0.2D * b.getYOffset();
        double z = pos.getZ() + 0.5D + 0.1D * a.getZOffset() + 0.2D * b.getZOffset();
        Minecraft.getMinecraft().effectRenderer.addEffect(new Dust(world, x, y, z, scale));
    }

    /** Vanilla's redstone dust particle at a given size (1.12.2's factory always makes it full size). */
    static final class Dust extends ParticleRedstone {
        Dust(World world, double x, double y, double z, float scale) {
            super(world, x, y, z, scale, 1.0F, 0.0F, 0.0F);
        }
    }
}
