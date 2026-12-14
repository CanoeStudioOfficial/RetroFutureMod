package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Method;

public final class MobGriefingExemption {

    private static Method pickUp;
    private static boolean pickUpMissing;

    public static boolean allowsFarming(EntityVillager villager) {
        return ModConfig.jobs.ignoreMobGriefing || ForgeEventFactory.getMobGriefingEvent(villager.world, villager);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!ModConfig.jobs.ignoreMobGriefing || !(event.getEntityLiving() instanceof EntityVillager)) {
            return;
        }
        EntityVillager villager = (EntityVillager) event.getEntityLiving();
        if (villager.world.isRemote || !villager.canPickUpLoot() || villager.isDead
                || ForgeEventFactory.getMobGriefingEvent(villager.world, villager)) {
            // With the gamerule on, 1.12.2 already does this itself.
            return;
        }

        Method method = pickUp();
        if (method == null) {
            return;
        }
        for (EntityItem item : villager.world.getEntitiesWithinAABB(EntityItem.class,
                villager.getEntityBoundingBox().grow(1.0D, 0.0D, 1.0D))) {
            if (!item.isDead && !item.getItem().isEmpty() && !item.cannotPickup()) {
                try {
                    method.invoke(villager, item);
                } catch (Exception e) {
                    RetroFutureVillageAndPillage.LOGGER.warn("Could not let a villager pick up an item.", e);
                    pickUpMissing = true;
                    return;
                }
            }
        }
    }

    private static Method pickUp() {
        if (pickUp == null && !pickUpMissing) {
            try {
                pickUp = ReflectionHelper.findMethod(EntityLiving.class, "updateEquipmentIfNeeded", "func_175445_a",
                        EntityItem.class);
                pickUp.setAccessible(true);
            } catch (Exception e) {
                RetroFutureVillageAndPillage.LOGGER.warn("Villagers cannot pick items up with mobGriefing off: the pickup method "
                        + "was not found.", e);
                pickUpMissing = true;
            }
        }
        return pickUp;
    }
}
