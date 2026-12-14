package com.canoestudio.retrofutureupdateaquatic.water;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class FloatingItems {

    static final double ITEM_GRAVITY = 0.03999999910593033D, ORB_GRAVITY = 0.029999999329447746D;
    static final double LIFT = (double) 5.0E-4F, LIFT_LIMIT = (double) 0.06F, DRAG = (double) 0.99F;

    private FloatingItems() {
    }

    public static boolean on() {
        return WaterContent.enabled() && WaterContent.config().floatingItems;
    }

    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.world.isRemote && on()) {
            applyAll(event.world);
        }
    }

    public static void applyAll(World world) {
        List<Entity> entities = world.loadedEntityList;
        for (int i = 0, n = entities.size(); i < n; i++) {
            Entity e = entities.get(i);
            if (e instanceof EntityItem || e instanceof EntityXPOrb) {
                apply(e);
            }
        }
    }

    public static boolean apply(Entity e) {
        // An item keeps its in-water flag up to date after it moves, which makes a cheap first test; an orb
        // never sets the flag in 1.12.2, so it is asked about its eyes straight away.
        if (e.isDead || (e instanceof EntityItem && !e.isInWater()) || !e.isInsideOfMaterial(Material.WATER)) {
            return false;
        }
        boolean gravity = !e.hasNoGravity();
        if (e instanceof EntityItem) {
            e.motionY += (e.motionY < LIFT_LIMIT ? LIFT : 0.0D) + (gravity ? ITEM_GRAVITY : 0.0D);
        } else if (e instanceof EntityXPOrb) {
            e.motionY = Math.min(e.motionY + LIFT, LIFT_LIMIT) + (gravity ? ORB_GRAVITY : 0.0D);
        } else {
            return false;
        }
        e.motionX *= DRAG;
        e.motionZ *= DRAG;
        return true;
    }
}
