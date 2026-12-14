package com.canoestudio.retrofuturethewildupdate.sculk;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = RetroFutureWildUpdate.MOD_ID)
public final class SculkExperience {

    private static final Set<EntityLivingBase> CONSUMED = Collections.newSetFromMap(new WeakHashMap<EntityLivingBase, Boolean>());
    private static Method experiencePoints;
    private static final ResourceLocation TADPOLE = new ResourceLocation(RetroFutureWildUpdate.MOD_ID, "tadpole");

    private SculkExperience() {
    }

    public static boolean consumed(EntityLivingBase entity) {
        return CONSUMED.contains(entity);
    }

    public static void consume(EntityLivingBase entity) {
        CONSUMED.add(entity);
    }

    public static boolean shouldDrop(EntityLivingBase entity) {
        if (entity instanceof IMob) {
            return true;
        }
        if (TADPOLE.equals(EntityList.getKey(entity))) {
            return false;
        }
        return !entity.isChild();
    }

    public static int reward(EntityLivingBase entity) {
        try {
            if (experiencePoints == null) {
                experiencePoints = ObfuscationReflectionHelper.findMethod(EntityLivingBase.class, "func_70693_a", int.class, EntityPlayer.class);
            }
            Object xp = experiencePoints.invoke(entity, (EntityPlayer) null);
            return xp instanceof Integer ? Math.max(0, (Integer) xp) : 0;
        } catch (Exception e) {
            RetroFutureWildUpdate.LOGGER.debug("No experience reward for {}", entity, e);
            return 0;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void drop(LivingExperienceDropEvent event) {
        if (SculkContent.enabled() && consumed(event.getEntityLiving())) {
            event.setCanceled(true);
        }
    }
}
