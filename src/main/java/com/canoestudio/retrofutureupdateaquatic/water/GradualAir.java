package com.canoestudio.retrofutureupdateaquatic.water;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class GradualAir {

    public static final int MAX_AIR = 300;
    public static final int REFILL = 4;

    private static final Map<EntityLivingBase, Integer> SERVER = new WeakHashMap<EntityLivingBase, Integer>();
    private static final Map<EntityLivingBase, Integer> CLIENT = new WeakHashMap<EntityLivingBase, Integer>();

    private static Block bubbleColumn;
    private static boolean bubbleColumnLooked;

    private GradualAir() {
    }

    private static boolean on() {
        return WaterContent.enabled() && WaterContent.config().gradualAir;
    }

    private static Map<EntityLivingBase, Integer> map(EntityLivingBase entity) {
        return entity.world.isRemote ? CLIENT : SERVER;
    }

    static boolean exempt(EntityLivingBase entity) {
        if (entity instanceof EntityWaterMob || !entity.isEntityAlive()) {
            return true;
        }
        if (!bubbleColumnLooked) {
            // Registries are complete before any entity ticks.
            bubbleColumn = Owners.ourBlock("bubble_column");
            bubbleColumnLooked = true;
        }
        Block column = bubbleColumn;
        return column != null
                && entity.world.getBlockState(new BlockPos(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ)).getBlock() == column;
    }

    public static int corrected(int before, int after) {
        if (after == MAX_AIR && before < MAX_AIR - REFILL) {
            return before + REFILL;
        }
        return after;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (!on()) {
            return;
        }
        Map<EntityLivingBase, Integer> map = map(player);
        if (event.phase == TickEvent.Phase.START) {
            if (player.getAir() < MAX_AIR) {
                map.put(player, player.getAir());
            } else {
                map.remove(player);
            }
            return;
        }
        Integer before = map.remove(player);
        if (before != null && !exempt(player)) {
            player.setAir(corrected(before, player.getAir()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void livingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity instanceof EntityPlayer || event.isCanceled() || !on()) {
            return;
        }
        Map<EntityLivingBase, Integer> map = map(entity);
        Integer before = map.get(entity);
        int air = entity.getAir();
        if (before != null && !exempt(entity)) {
            air = corrected(before, air);
            entity.setAir(air);
        }
        if (air < MAX_AIR) {
            map.put(entity, air);
        } else {
            map.remove(entity);
        }
    }
}
