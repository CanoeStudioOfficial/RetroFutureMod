package com.canoestudio.retrofuturecore.pose;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.google.common.collect.MapMaker;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.Map;

public final class SwimMovement implements PlayerMovement {

    public static final float SPRINT_SLOWDOWN = 0.9F;
    public static final double GRAVITY = 0.08D;
    public static final double SLOW_GRAVITY = 0.01D;

    private static final Map<EntityPlayer, Boolean> FALLING = new MapMaker().weakKeys().makeMap();

    private static Field isJumping;

    SwimMovement() {
    }

    @Override
    public void beforeTravel(EntityPlayer player) {
        if (!Swimming.moves(player)) {
            return;
        }
        if (Swimming.isSwimming(player) && !player.isRiding()) {
            double lookY = player.getLookVec().y;
            double k = lookY < -0.2D ? 0.085D : 0.06D;
            if (lookY <= 0.0D || jumping(player) || fluidAt(player, new BlockPos(player.posX, player.posY + 1.0D - 0.1D, player.posZ))) {
                player.motionY += (lookY - player.motionY) * k;
            }
        }
        FALLING.put(player, player.motionY <= 0.0D);
    }

    @Override
    public float waterSlowDown(EntityPlayer player, float slowDown) {
        if (!player.isSprinting() || !Swimming.moves(player) || graceHandled(player)) {
            return slowDown;
        }
        return SPRINT_SLOWDOWN;
    }

    @Override
    public double waterGravity(EntityPlayer player, double gravity) {
        if (!Swimming.moves(player)) {
            return gravity;
        }
        if (player.isSprinting()) {
            return 0.0D;
        }
        boolean falling = Boolean.TRUE.equals(FALLING.get(player));
        double g = falling && slowFalling(player) ? SLOW_GRAVITY : GRAVITY;
        // 1.14.4: a faller drifting at the slow pull's speed settles at -0.003 (only ever with Slow Falling).
        if (falling && Math.abs(player.motionY - 0.005D) >= 0.003D && Math.abs(player.motionY - g / 16.0D) < 0.003D) {
            return player.motionY + 0.003D;
        }
        return g / 16.0D;
    }

    @Override
    public void beforeClientMove(EntityPlayer player) {
        if (Swimming.on()) {
            com.canoestudio.retrofuturecore.pose.client.SwimmingClient.beforeMove(player);
        }
    }

    static boolean graceHandled(EntityLivingBase entity) {
        Potion grace = Swimming.dolphinsGrace();
        return grace != null && entity.isPotionActive(grace);
    }

    static boolean slowFalling(EntityLivingBase entity) {
        Potion potion = Swimming.slowFalling();
        return potion != null && entity.isPotionActive(potion);
    }

    static boolean fluidAt(EntityPlayer player, BlockPos pos) {
        if (player.world.getBlockState(pos).getMaterial().isLiquid()) {
            return true;
        }
        return Waterlogging.isAvailable() && Waterlogging.hasWater(player.world, pos);
    }

    static boolean jumping(EntityLivingBase entity) {
        try {
            if (isJumping == null) {
                isJumping = ObfuscationReflectionHelper.findField(EntityLivingBase.class, "field_70703_bu");
            }
            return isJumping.getBoolean(entity);
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Swimming: cannot read the jump state.", e);
            return false;
        }
    }
}
