package com.canoestudio.retrofuturegamedrops.sulfur;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ItemSulfurSpike extends ItemBlock {

    public ItemSulfurSpike(BlockSulfurSpike block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hitX,
                                float hitY, float hitZ, IBlockState newState) {
        if (!((BlockSulfurSpike) this.block).canSurvive(world, pos, newState)) {
            return false;
        }
        return super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, newState);
    }
}
