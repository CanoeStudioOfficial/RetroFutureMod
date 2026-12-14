package com.canoestudio.retrofuturecore.compat.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.lang.reflect.Field;
import java.util.Map;

public final class FbpPlaceLight {

    private static Field nodesField;
    private static Field stateField;
    private static boolean failed;

    private FbpPlaceLight() {
    }

    @SuppressWarnings("deprecation")
    public static int lightValue(Block dummy, IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState real = real(dummy, pos);
        if (real != null) {
            try {
                return real.getLightValue(world, pos);
            } catch (RuntimeException e) {
                // A block that reads its tile entity, which the dummy's position does not hold the same way.
                return real.getLightValue();
            }
        }
        return dummy.getLightValue(state);
    }

    @SuppressWarnings("deprecation")
    public static int lightOpacity(Block dummy, IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState real = real(dummy, pos);
        if (real != null) {
            try {
                return real.getLightOpacity(world, pos);
            } catch (RuntimeException e) {
                return real.getLightOpacity();
            }
        }
        return dummy.getLightOpacity(state);
    }

    private static IBlockState real(Block dummy, BlockPos pos) {
        if (failed || pos == null) {
            return null;
        }
        try {
            if (nodesField == null) {
                nodesField = dummy.getClass().getField("blockNodes");
            }
            Object nodes = nodesField.get(dummy);
            if (!(nodes instanceof Map)) {
                return null;
            }
            Object node = ((Map<?, ?>) nodes).get(pos);
            if (node == null) {
                return null;
            }
            if (stateField == null) {
                stateField = node.getClass().getField("state");
            }
            Object state = stateField.get(node);
            if (state instanceof IBlockState && ((IBlockState) state).getBlock() != dummy) {
                return (IBlockState) state;
            }
            return null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            RetroFutureCore.LOGGER.warn("Fancy Block Particles' place animation: could not read the block it stands in for; "
                    + "its light stays FBP's own", e);
            return null;
        }
    }
}
