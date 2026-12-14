package com.canoestudio.retrofutureupdateaquatic.blocks;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockNewLog;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ItemWood extends Item {

    final BlockPlanks.EnumType type;

    ItemWood(BlockPlanks.EnumType type) {
        this.type = type;
    }

    public IBlockState state() {
        return state(this.type);
    }

    static IBlockState state(BlockPlanks.EnumType type) {
        IBlockState log = type.getMetadata() < 4
                ? Blocks.LOG.getDefaultState().withProperty(BlockOldLog.VARIANT, type)
                : Blocks.LOG2.getDefaultState().withProperty(BlockNewLog.VARIANT, type);
        return log.withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.NONE);
    }

    static ItemStack log(BlockPlanks.EnumType type, int count) {
        return type.getMetadata() < 4 ? new ItemStack(Blocks.LOG, count, type.getMetadata())
                : new ItemStack(Blocks.LOG2, count, type.getMetadata() - 4);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing,
                                      float hitX, float hitY, float hitZ) {
        if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
            pos = pos.offset(facing);
        }
        ItemStack stack = player.getHeldItem(hand);
        IBlockState state = state();
        if (stack.isEmpty() || !player.canPlayerEdit(pos, facing, stack) || !world.mayPlace(state.getBlock(), pos, false, facing, player)) {
            return EnumActionResult.FAIL;
        }
        if (world.setBlockState(pos, state, 11)) {
            IBlockState now = world.getBlockState(pos);
            now.getBlock().onBlockPlacedBy(world, pos, now, player, stack);
            if (player instanceof EntityPlayerMP) {
                CriteriaTriggers.PLACED_BLOCK.trigger((EntityPlayerMP) player, pos, stack);
            }
            SoundType sound = now.getBlock().getSoundType(now, world, pos, player);
            world.playSound(player, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F,
                    sound.getPitch() * 0.8F);
            stack.shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }
}
