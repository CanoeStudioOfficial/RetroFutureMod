package com.canoestudio.retrofuturetrailsandtales.sculk;

import com.canoestudio.retrofuturecore.gameevent.GameEvent;
import com.canoestudio.retrofuturecore.gameevent.GameEventContext;
import com.canoestudio.retrofuturecore.gameevent.GameEventTags;
import com.canoestudio.retrofuturecore.gameevent.GameEvents;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public final class Resonance {

    static final float[] PITCH = new float[16];

    static {
        int[] notes = {0, 0, 2, 4, 6, 7, 9, 10, 12, 14, 15, 18, 19, 21, 22, 24};
        for (int i = 0; i < 16; i++) {
            // NoteBlock.getPitchFromNote
            PITCH[i] = (float) Math.pow(2.0D, (notes[i] - 12) / 12.0D);
        }
    }

    private Resonance() {
    }

    static void resonate(@Nullable Entity source, World world, BlockPos pos, int frequency) {
        for (EnumFacing dir : EnumFacing.values()) {
            BlockPos at = pos.offset(dir);
            IBlockState state = world.getBlockState(at);
            if (GameEventTags.resonates(state)) {
                GameEvents.emit(world, GameEvent.resonance(frequency), at, GameEventContext.of(source, state));
                world.playSound(null, at, SensorContent.RESONATE, SoundCategory.BLOCKS, 1.0F, PITCH[frequency]);
            }
        }
    }
}
