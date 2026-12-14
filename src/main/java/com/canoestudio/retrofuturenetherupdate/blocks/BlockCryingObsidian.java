package com.canoestudio.retrofuturenetherupdate.blocks;

import com.canoestudio.retrofuturenetherupdate.common.shape.Shapes;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

public final class BlockCryingObsidian extends Shapes.Plain {

    BlockCryingObsidian() {
        super(Material.ROCK, MapColor.BLACK, 50.0F, 1200.0F, SoundType.STONE);
        setLightLevel(10 / 15.0F);
    }

    @Override
    @SuppressWarnings("deprecation")
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (rand.nextInt(5) != 0) {
            return;
        }
        EnumFacing face = EnumFacing.random(rand);
        if (face == EnumFacing.UP) {
            return;
        }
        BlockPos next = pos.offset(face);
        if (world.getBlockState(next).isSideSolid(world, next, face.getOpposite())) {
            return;
        }
        double dx = face.getXOffset() == 0 ? rand.nextDouble() : 0.5 + face.getXOffset() * 0.6;
        double dy = face.getYOffset() == 0 ? rand.nextDouble() : 0.5 + face.getYOffset() * 0.6;
        double dz = face.getZOffset() == 0 ? rand.nextDouble() : 0.5 + face.getZOffset() * 0.6;
        com.canoestudio.retrofuturenetherupdate.blocks.client.BlocksClient.tear(world, pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
    }
}
