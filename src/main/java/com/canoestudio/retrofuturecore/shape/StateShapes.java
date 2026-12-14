package com.canoestudio.retrofuturecore.shape;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

public final class StateShapes {

    private final Map<IBlockState, Shape> shapes;
    private final Function<IBlockState, Shape> compute;

    private StateShapes(Map<IBlockState, Shape> shapes, Function<IBlockState, Shape> compute) {
        this.shapes = shapes;
        this.compute = compute;
    }

    public static StateShapes of(Block block, Function<IBlockState, Shape> compute) {
        Map<IBlockState, Shape> map = new IdentityHashMap<IBlockState, Shape>();
        for (IBlockState state : block.getBlockState().getValidStates()) {
            Shape s = compute.apply(state);
            map.put(state, s == null ? Shapes.empty() : s);
        }
        return new StateShapes(map, compute);
    }

    public Shape get(IBlockState state) {
        Shape s = this.shapes.get(state);
        if (s != null) {
            return s;
        }
        if (state instanceof IExtendedBlockState) {
            s = this.shapes.get(((IExtendedBlockState) state).getClean());
            if (s != null) {
                return s;
            }
        }
        s = this.compute.apply(state);
        return s == null ? Shapes.empty() : s;
    }

    public int size() {
        return this.shapes.size();
    }
}
