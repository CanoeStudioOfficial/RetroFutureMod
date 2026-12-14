package com.canoestudio.retrofutureupdateaquatic.blocks;

import com.google.common.base.Predicate;

import net.minecraft.block.BlockPumpkin;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockWorldState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockMaterialMatcher;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.block.state.pattern.BlockStateMatcher;
import net.minecraft.block.state.pattern.FactoryBlockPattern;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public final class BlockCarvedPumpkin extends BlockPumpkin {

    private final Predicate<IBlockState> head = new Predicate<IBlockState>() {
        @Override
        public boolean apply(@Nullable IBlockState state) {
            return state != null && (state.getBlock() == BlockCarvedPumpkin.this || state.getBlock() == Blocks.LIT_PUMPKIN);
        }
    };

    private BlockPattern snowman;
    private BlockPattern golem;

    BlockCarvedPumpkin() {
        setHardness(1.0F);
        setSoundType(SoundType.WOOD);
        setTickRandomly(false);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock().isReplaceable(world, pos);
    }

    @Override
    protected BlockPattern getSnowmanPattern() {
        if (this.snowman == null) {
            this.snowman = FactoryBlockPattern.start().aisle("^", "#", "#")
                    .where('^', BlockWorldState.hasState(this.head))
                    .where('#', BlockWorldState.hasState(BlockStateMatcher.forBlock(Blocks.SNOW))).build();
        }
        return this.snowman;
    }

    @Override
    protected BlockPattern getGolemPattern() {
        if (this.golem == null) {
            this.golem = FactoryBlockPattern.start().aisle("~^~", "###", "~#~")
                    .where('^', BlockWorldState.hasState(this.head))
                    .where('#', BlockWorldState.hasState(BlockStateMatcher.forBlock(Blocks.IRON_BLOCK)))
                    .where('~', BlockWorldState.hasState(BlockMaterialMatcher.forMaterial(Material.AIR))).build();
        }
        return this.golem;
    }
}
