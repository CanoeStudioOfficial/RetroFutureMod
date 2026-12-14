package com.canoestudio.retrofuturevillageandpillage.home;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Method;

public final class SleepPose {

    private static final float STANDING_WIDTH = 0.6F;
    private static final float STANDING_HEIGHT = 1.95F;

    private static final float SLEEPING_SIZE = 0.2F;

    private static final Method SET_SIZE = ReflectionHelper.findMethod(
            EntityAgeable.class, "setSize", "func_70105_a", float.class, float.class);

    public static void apply(EntityVillager villager, boolean asleep) {
        float width = asleep ? SLEEPING_SIZE : STANDING_WIDTH;
        float height = asleep ? SLEEPING_SIZE : STANDING_HEIGHT;
        float scale = villager.isChild() ? 0.5F : 1.0F;

        if (Math.abs(villager.width - width * scale) < 1.0E-4F
                && Math.abs(villager.height - height * scale) < 1.0E-4F) {
            return;
        }

        try {
            SET_SIZE.invoke(villager, width, height);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not resize a villager", e);
        }

        villager.setScaleForAge(villager.isChild());

        // Entity.setSize keeps the box's corner where it was rather than its centre, so a box that
        // shrinks or grows ends up off to one side of the villager. Setting the position again
        // rebuilds it round the middle.
        villager.setPosition(villager.posX, villager.posY, villager.posZ);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntity() instanceof EntityVillager && !event.getEntity().world.isRemote) {
            EntityVillager villager = (EntityVillager) event.getEntity();
            apply(villager, HomeSite.isSleeping(villager));
        }
    }

    @SubscribeEvent
    public void onAttack(LivingAttackEvent event) {
        if (event.getSource() != DamageSource.IN_WALL || !(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();
        if (!villager.world.isRemote && HomeSite.isSleeping(villager)) {
            event.setCanceled(true);
        }
    }
}
