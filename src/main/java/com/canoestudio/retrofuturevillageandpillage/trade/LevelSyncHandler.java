package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;
import com.canoestudio.retrofuturevillageandpillage.job.Employment;
import com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class LevelSyncHandler {

    private static final double LEVEL_UP_BROADCAST_RANGE = 96.0D;

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof EntityVillager)) {
            return;
        }

        // Sent whether or not badges are shown: the career and the type choose the outfit too.
        if (!(event.getEntityPlayer() instanceof EntityPlayerMP)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getTarget();
        NetworkHandler.sendVillagerLevel((EntityPlayerMP) event.getEntityPlayer(), villager,
                levelOf(villager), careerOf(villager), com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes.indexOf(villager));
    }

    public static void broadcastLevelUp(EntityVillager villager, int level) {
        broadcast(villager, level);
    }

    public static void broadcastJobChange(EntityVillager villager) {
        broadcast(villager, levelOf(villager));
    }

    private static void broadcast(EntityVillager villager, int level) {
        NetworkHandler.sendVillagerLevelNearby(villager, level, careerOf(villager),
                com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes.indexOf(villager), LEVEL_UP_BROADCAST_RANGE);
    }

    private static int careerOf(EntityVillager villager) {
        return Employment.isUnemployed(villager) ? 0 : VillagerAccess.getCareerId(villager);
    }

    private static int levelOf(EntityVillager villager) {
        int applied = VillagerTradeData.getAppliedLevel(villager);
        return applied > 0 ? applied : VillagerLevel.levelFor(VillagerTradeData.getXp(villager));
    }
}
