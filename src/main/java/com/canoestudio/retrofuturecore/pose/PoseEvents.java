package com.canoestudio.retrofuturecore.pose;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class PoseEvents {

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Poses.tick(event.player);
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        if (target instanceof EntityPlayer && event.getEntityPlayer() instanceof EntityPlayerMP && Poses.active()) {
            Pose pose = Poses.get((EntityPlayer) target);
            if (pose != Pose.STANDING) {
                PoseNetwork.sendTo((EntityPlayerMP) event.getEntityPlayer(), (EntityPlayer) target, pose);
            }
        }
    }
}
