package com.canoestudio.retrofutureupdateaquatic.mobs;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntitySkeletonHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class SkeletonHorses {

    public static final float WATER_SLOW_DOWN = 0.96F;
    public static final float VANILLA_WATER_SLOW_DOWN = 0.8F;

    private static final String DISMOUNT_MCP = "dismountRidingEntity";
    private static final String DISMOUNT_SRG = "func_184210_p";
    private static final String UPDATE_MCP = "onEntityUpdate";
    private static final String UPDATE_SRG = "func_70030_z";
    private static final String LIVING_BASE = "net.minecraft.entity.EntityLivingBase";

    private SkeletonHorses() {
    }

    private static boolean on() {
        return MobsContent.enabled() && ModConfig.mobs.skeletonHorsesUnderwater;
    }

    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (!event.isDismounting() || !(event.getEntityBeingMounted() instanceof EntitySkeletonHorse)
                || event.getWorldObj().isRemote || !on()) {
            return;
        }
        Entity rider = event.getEntityMounting();
        if (rider instanceof EntityLivingBase && rider.isEntityAlive() && event.getEntityBeingMounted().isEntityAlive()
                && rider.isInsideOfMaterial(Material.WATER) && calledFromWaterCheck()) {
            event.setCanceled(true);
        }
    }

    static boolean calledFromWaterCheck() {
        StackTraceElement[] stack = new Throwable().getStackTrace();
        boolean inDismount = false;
        for (StackTraceElement frame : stack) {
            String method = frame.getMethodName();
            if (DISMOUNT_MCP.equals(method) || DISMOUNT_SRG.equals(method)) {
                inDismount = true;
            } else if (inDismount) {
                return LIVING_BASE.equals(frame.getClassName()) && (UPDATE_MCP.equals(method) || UPDATE_SRG.equals(method));
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntitySkeletonHorse) || !on()) {
            return;
        }
        EntitySkeletonHorse horse = (EntitySkeletonHorse) event.getEntityLiving();
        // isInWater is still last tick's here, the value last tick's movement used.
        if (horse.isInWater() && movesHere(horse)) {
            double scale = (double) (WATER_SLOW_DOWN / VANILLA_WATER_SLOW_DOWN);
            horse.motionX *= scale;
            horse.motionZ *= scale;
        }
    }

    static boolean movesHere(EntitySkeletonHorse horse) {
        boolean playerSteers = horse.isHorseSaddled() && horse.getControllingPassenger() instanceof EntityPlayer;
        return horse.world.isRemote ? playerSteers && horse.canPassengerSteer() : !playerSteers && !horse.isAIDisabled();
    }
}
