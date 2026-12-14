package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class SleepSync {

    private static final double RANGE = 96.0D;

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof EntityVillager)
                || !(event.getEntityPlayer() instanceof EntityPlayerMP)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getTarget();
        BlockPos bed = HomeSite.get(villager);

        // Awake is sent too: the player's client may still think it asleep from before it last lost
        // sight of it, and the wake-up went only to those nearby at the time.
        boolean asleep = bed != null && HomeSite.isSleeping(villager);
        NetworkHandler.sendVillagerSleepTo((EntityPlayerMP) event.getEntityPlayer(),
                villager, asleep, bed != null ? bed : BlockPos.ORIGIN);
    }

    public static void broadcast(EntityVillager villager) {
        BlockPos bed = HomeSite.get(villager);
        if (bed == null) {
            return;
        }

        NetworkHandler.sendVillagerSleep(villager, HomeSite.isSleeping(villager), bed, RANGE);
    }

    public static void broadcastAwake(EntityVillager villager, BlockPos formerBed) {
        NetworkHandler.sendVillagerSleep(villager, false, formerBed, RANGE);
    }
}
