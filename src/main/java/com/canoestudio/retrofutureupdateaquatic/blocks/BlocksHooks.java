package com.canoestudio.retrofutureupdateaquatic.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockNewLog;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockPumpkin;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public final class BlocksHooks {

    private BlocksHooks() {
    }

    public static Block wornPumpkin() {
        BlockCarvedPumpkin carved = BlocksContent.carvedPumpkin();
        return carved != null ? carved : Blocks.PUMPKIN;
    }

    /**
     * {@code BlockPumpkin.trySpawnGolem} returns at its head when this says so (the patch's fallback when another mod
     * rewrote the method): the plain pumpkin builds no golem, as {@link #golemMatch} answers.
     */
    public static boolean noGolem(BlockPumpkin block) {
        return block == Blocks.PUMPKIN && BlocksContent.carvedPumpkin() != null;
    }

    @Nullable
    public static BlockPattern.PatternHelper golemMatch(BlockPattern pattern, World world, BlockPos pos, BlockPumpkin block) {
        if (block == Blocks.PUMPKIN && BlocksContent.carvedPumpkin() != null) {
            return null;
        }
        return pattern.match(world, pos);
    }

    public static ItemStack pickBlock(Block block, IBlockState state, ItemStack vanilla) {
        if ((block != Blocks.LOG && block != Blocks.LOG2) || state.getBlock() != block
                || state.getValue(BlockLog.LOG_AXIS) != BlockLog.EnumAxis.NONE) {
            return vanilla;
        }
        BlockPlanks.EnumType type = block == Blocks.LOG ? state.getValue(BlockOldLog.VARIANT) : state.getValue(BlockNewLog.VARIANT);
        ItemWood wood = BlocksContent.wood(type);
        return wood == null ? vanilla : new ItemStack(wood);
    }
}
