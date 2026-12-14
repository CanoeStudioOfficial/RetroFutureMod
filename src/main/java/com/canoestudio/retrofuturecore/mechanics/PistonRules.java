package com.canoestudio.retrofuturecore.mechanics;

import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFire;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PistonRules {

    private static final Set<Block> MOVABLE = Collections.newSetFromMap(new ConcurrentHashMap<Block, Boolean>());

    private PistonRules() {
    }

    public static void allowTileEntity(Block block) {
        MOVABLE.add(block);
    }

    public static boolean allowsTileEntity(Block block) {
        return MOVABLE.contains(block);
    }

    public static boolean tileEntityStopsPiston(Block block, IBlockState state, boolean hasTileEntity) {
        return hasTileEntity && !MOVABLE.contains(block);
    }

    public static boolean tileEntityStopsPiston(Block block, boolean hasTileEntity) {
        return hasTileEntity && !MOVABLE.contains(block);
    }

    public static void destroyedByPiston(Block block, World world, BlockPos pos, IBlockState state, float chance, int fortune) {
        block.dropBlockAsItemWithChance(world, pos, state, chance, fortune);
        breakEffects(block, world, pos, state);
    }

    public static void destroyedByPiston(Block block, World world, BlockPos pos, IBlockState state, int fortune) {
        block.dropBlockAsItem(world, pos, state, fortune);
        breakEffects(block, world, pos, state);
    }

    private static void breakEffects(Block block, World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            com.canoestudio.retrofuturecore.gameevent.GameEvents.emit(world, com.canoestudio.retrofuturecore.gameevent.GameEvent.BLOCK_DESTROY,
                    pos, com.canoestudio.retrofuturecore.gameevent.GameEventContext.of(state));
        } else if (!(block instanceof BlockFire) && !state.getMaterial().isLiquid() && breakEffectsOn()) {
            // Not for water or lava: 26.x's liquids have no break sound (SoundType.EMPTY) and no break particles,
            // where 1.12.2's would play the default stone sound.
            world.playEvent(2001, pos, Block.getStateId(state));
        }
    }

    public static boolean breakEffectsOn() {
        return Presentation.installedNewest().isAtLeast("1.21.5");
    }
}
