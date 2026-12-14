package com.canoestudio.retrofuturecore.mechanics;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class ContainerVehicleDrops {

    private static final Map<World, Boolean> APPLIED = new WeakHashMap<World, Boolean>();

    private ContainerVehicleDrops() {
    }

    public static boolean drops(World world) {
        return !active() || world.getGameRules().getBoolean("doEntityDrops");
    }

    private static boolean active() {
        return Presentation.installedNewest().isAtLeast("26.4");
    }

    @SubscribeEvent
    public static void join(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityMinecartContainer && active()) {
            ((EntityMinecartContainer) event.getEntity()).setDropItemsWhenDead(drops(event.getWorld()));
        }
    }

    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || !active()) {
            return;
        }
        boolean drops = drops(event.world);
        Boolean applied = APPLIED.put(event.world, drops);
        if (applied == null || applied != drops) {
            for (Entity entity : event.world.loadedEntityList) {
                if (entity instanceof EntityMinecartContainer && !entity.isDead) {
                    ((EntityMinecartContainer) entity).setDropItemsWhenDead(drops);
                }
            }
        }
    }
}
