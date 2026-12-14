package com.canoestudio.retrofutureupdateaquatic.mobs;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.network.NetworkHandler;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class SquidInk {

    private static final Set<EntitySquid> HURT = Collections.newSetFromMap(new WeakHashMap<EntitySquid, Boolean>());

    private static final float SOUND_VOLUME = 0.4F;

    private static final double PARTICLE_RANGE = 32.0D;

    private SquidInk() {
    }

    private static boolean on() {
        return MobsContent.enabled() && ModConfig.mobs.squidInk;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        Entity entity = event.getEntity();
        if (entity.world.isRemote || !(entity instanceof EntitySquid) || !on()) {
            return;
        }
        EntitySquid squid = (EntitySquid) entity;
        for (EntityAITasks.EntityAITaskEntry entry : squid.tasks.taskEntries) {
            if (entry.action instanceof EntityAISquidFlee) {
                return;
            }
        }
        squid.tasks.addTask(1, new EntityAISquidFlee(squid));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntityLiving() instanceof EntitySquid && !event.getEntityLiving().world.isRemote && on()) {
            HURT.add((EntitySquid) event.getEntityLiving());
        }
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity instanceof EntitySquid) || entity.world.isRemote || HURT.isEmpty() || !HURT.remove(entity)) {
            return;
        }
        if (entity.isEntityAlive() && entity.getRevengeTarget() != null) {
            squirt((EntitySquid) entity);
        }
    }

    public static void squirt(EntitySquid squid) {
        if (!squid.isSilent()) {
            squid.world.playSound(null, squid.posX, squid.posY, squid.posZ, MobsContent.SQUID_SQUIRT,
                    squid.getSoundCategory(), SOUND_VOLUME, pitch(squid));
        }
        NetworkHandler.channel.sendToAllAround(new PacketSquidInk(squid), new NetworkRegistry.TargetPoint(
                squid.dimension, squid.posX, squid.posY, squid.posZ, PARTICLE_RANGE));
    }

    private static float pitch(EntitySquid squid) {
        float spread = (squid.getRNG().nextFloat() - squid.getRNG().nextFloat()) * 0.2F;
        return squid.isChild() ? spread + 1.5F : spread + 1.0F;
    }

    public static boolean pending(EntitySquid squid) {
        return HURT.contains(squid);
    }

    public static boolean flees(EntitySquid squid) {
        for (EntityAITasks.EntityAITaskEntry entry : squid.tasks.taskEntries) {
            if (entry.action instanceof EntityAISquidFlee) {
                return true;
            }
        }
        return false;
    }
}
