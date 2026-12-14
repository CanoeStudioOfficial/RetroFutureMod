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

    static final class Dust extends ParticleRedstone {
        Dust(World world, double x, double y, double z, float scale) {
            super(world, x, y, z, scale, 1.0F, 0.0F, 0.0F);
        }
    }
}
