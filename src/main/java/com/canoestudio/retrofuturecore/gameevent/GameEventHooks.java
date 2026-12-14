package com.canoestudio.retrofuturecore.gameevent;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class GameEventHooks {

    private GameEventHooks() {
    }

    public static void landed(Entity entity, boolean onGround, IBlockState state) {
        if (onGround && entity.fallDistance > 0.0F && !(entity instanceof EntityLivingBase) && entity.world != null
                && !entity.world.isRemote && GameEvents.active()) {
            GameEvents.emit(entity.world, GameEvent.HIT_GROUND, new Vec3d(entity.posX, entity.posY, entity.posZ),
                    GameEventContext.of(entity, state));
        }
    }

    public static boolean rainFill(World world, BlockPos pos, IBlockState state, int flags) {
        boolean set = world.setBlockState(pos, state, flags);
        if (set && !world.isRemote && GameEvents.active()) {
            GameEvents.emit(world, GameEvent.BLOCK_CHANGE, pos, GameEventContext.of(state));
        }
        return set;
    }

    public static void blockDestroyed(World world, BlockPos pos) {
        if (world.isRemote || !GameEvents.active()) {
            return;
        }
        IBlockState state = world.getBlockState(pos);
        if (!state.getBlock().isAir(state, world, pos)) {
            GameEvents.emit(world, GameEvent.BLOCK_DESTROY, pos, GameEventContext.of(state));
        }
    }

    public static void stoppedUsing(EntityLivingBase entity) {
        if (!entity.world.isRemote && entity.isHandActive() && GameEvents.active()) {
            GameEvents.emit(entity.world, GameEvent.ITEM_INTERACT_FINISH, new Vec3d(entity.posX, entity.posY, entity.posZ),
                    GameEventContext.of(entity));
        }
    }
}
