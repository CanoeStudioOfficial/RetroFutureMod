package com.canoestudio.retrofuturegamedrops.icecaves;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class IceCavesEvents {

    @SubscribeEvent
    public void livingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (e.world.isRemote || !e.onGround || IceCavesContent.brittleIce == null) {
            return;
        }
        BlockPos on = new BlockPos(MathHelper.floor(e.posX), MathHelper.floor(e.posY - 0.2D), MathHelper.floor(e.posZ));
        IBlockState state = e.world.getBlockState(on);
        if (state.getBlock() == IceCavesContent.brittleIce) {
            IceCavesContent.brittleIce.stepOn(e.world, on, state, e);
        }
    }

    @SubscribeEvent
    public void potentialSpawns(net.minecraftforge.event.world.WorldEvent.PotentialSpawns event) {
        net.minecraft.entity.EnumCreatureType type = event.getType();
        if ((type != net.minecraft.entity.EnumCreatureType.MONSTER && type != net.minecraft.entity.EnumCreatureType.AMBIENT)
                || IceCavesContent.biome == null || !event.getWorld().isBlockLoaded(event.getPos())
                || !IceCaves.at(event.getWorld(), event.getPos())) {
            return;
        }
        event.getList().clear();
        event.getList().addAll(IceCavesContent.biome.getSpawnableList(type));
    }

    @SubscribeEvent
    public void notify(BlockEvent.NeighborNotifyEvent event) {
        if (IceCavesContent.brittleIce == null || event.getWorld().isRemote) {
            return;
        }
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        IBlockState state = event.getState();
        if (isWater(state)) {
            freezeNextToBlueIce(world, pos);
        } else if (isBlueIce(state.getBlock())) {
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                BlockPos n = pos.offset(side);
                if (isWater(world.getBlockState(n))) {
                    freezeNextToBlueIce(world, n);
                }
            }
        }
    }

    public static boolean freezeNextToBlueIce(World world, BlockPos pos) {
        if (!isWater(world.getBlockState(pos))) {
            return false;
        }
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            if (isBlueIce(world.getBlockState(pos.offset(side)).getBlock())) {
                world.setBlockState(pos, IceCavesContent.brittleIce.getDefaultState());
                return true;
            }
        }
        return false;
    }

    static boolean isWater(IBlockState state) {
        return state.getMaterial() == Material.WATER && state.getBlock() instanceof net.minecraft.block.BlockLiquid;
    }

    static boolean isBlueIce(Block block) {
        return block.getRegistryName() != null && "blue_ice".equals(block.getRegistryName().getPath());
    }
}
