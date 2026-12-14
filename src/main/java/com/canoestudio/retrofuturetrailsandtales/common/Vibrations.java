package com.canoestudio.retrofuturetrailsandtales.common;

import com.canoestudio.retrofuturecore.gameevent.GameEvent;
import com.canoestudio.retrofuturecore.gameevent.GameEventContext;
import com.canoestudio.retrofuturecore.gameevent.GameEvents;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public final class Vibrations {

    private Vibrations() {
    }

    public static void entity(Entity entity, GameEvent event) {
        entity(entity, event, entity);
    }

    public static void entity(Entity entity, GameEvent event, @Nullable Entity source) {
        if (!entity.world.isRemote) {
            GameEvents.emit(entity.world, event, new Vec3d(entity.posX, entity.posY, entity.posZ), GameEventContext.of(source));
        }
    }

    public static void block(World world, GameEvent event, BlockPos pos, @Nullable Entity source) {
        if (!world.isRemote) {
            GameEvents.emit(world, event, pos, GameEventContext.of(source));
        }
    }

    public static void block(World world, GameEvent event, BlockPos pos, @Nullable Entity source, @Nullable IBlockState state) {
        if (!world.isRemote) {
            GameEvents.emit(world, event, pos, GameEventContext.of(source, state));
        }
    }
}
