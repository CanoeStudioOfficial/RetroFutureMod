package com.canoestudio.retrofutureupdateaquatic.bubble;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.IntIdentityHashBiMap;
import net.minecraft.world.chunk.BlockStateContainer;
import net.minecraft.world.chunk.BlockStatePaletteHashMap;
import net.minecraft.world.chunk.BlockStatePaletteLinear;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import java.lang.reflect.Field;

final class SectionPalettes {

    private static final Field PALETTE = field(BlockStateContainer.class, "field_186022_c");
    private static final Field LINEAR_STATES = field(BlockStatePaletteLinear.class, "field_186042_a");
    private static final Field LINEAR_SIZE = field(BlockStatePaletteLinear.class, "field_186045_d");
    private static final Field MAP = field(BlockStatePaletteHashMap.class, "field_186046_a");

    private SectionPalettes() {
    }

    private static Field field(Class<?> c, String srg) {
        try {
            return ObfuscationReflectionHelper.findField(c, srg);
        } catch (RuntimeException e) {
            RetroFutureUpdateAquatic.LOGGER.warn("Bubble columns: {}.{} not found; new chunks are read block by block.",
                    c.getSimpleName(), srg);
            return null;
        }
    }

    static boolean mayHoldBase(ExtendedBlockStorage section) {
        if (PALETTE == null) {
            return true;
        }
        try {
            Object palette = PALETTE.get(section.getData());
            if (palette instanceof BlockStatePaletteLinear && palette.getClass() == BlockStatePaletteLinear.class
                    && LINEAR_STATES != null && LINEAR_SIZE != null) {
                IBlockState[] states = (IBlockState[]) LINEAR_STATES.get(palette);
                int size = LINEAR_SIZE.getInt(palette);
                for (int i = 0; i < size && i < states.length; i++) {
                    if (states[i] != null && BubbleColumns.isBase(states[i].getBlock())) {
                        return true;
                    }
                }
                return false;
            }
            if (palette instanceof BlockStatePaletteHashMap && palette.getClass() == BlockStatePaletteHashMap.class && MAP != null) {
                @SuppressWarnings("unchecked")
                IntIdentityHashBiMap<IBlockState> map = (IntIdentityHashBiMap<IBlockState>) MAP.get(palette);
                // The raw loop variable: this toolchain's IntIdentityHashBiMap is not generic over Iterable.
                for (Object entry : (Iterable<?>) map) {
                    IBlockState state = (IBlockState) entry;
                    if (state != null && BubbleColumns.isBase(state.getBlock())) {
                        return true;
                    }
                }
                return false;
            }
        } catch (IllegalAccessException | RuntimeException e) {
            return true;
        }
        return true;
    }
}
