package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEvoker;
import net.minecraft.entity.monster.EntityIllusionIllager;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.monster.EntityVindicator;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

public final class PanicWatch {

    private static final int ASK_INTERVAL = 100;

    private static final int GOLEM_LOOK_INTERVAL = 200;

    private static final int SENSE_INTERVAL = 20;

    private static final double SENSE_RANGE = 16.0D;

    private static final double ATTACKER_RANGE = 6.0D;

    private static final Map<EntityVillager, EntityLivingBase> SEEN_HOSTILE =
            new WeakHashMap<EntityVillager, EntityLivingBase>();

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();

        if (villager.world.isRemote || !ModConfig.homes.enabled) {
            return;
        }

        int phase = villager.ticksExisted + villager.getEntityId();

        if (phase % SENSE_INTERVAL == 0) {
            EntityLivingBase hostile = nearestHostile(villager);
            if (hostile == null) {
                SEEN_HOSTILE.remove(villager);
            } else {
                SEEN_HOSTILE.put(villager, hostile);
            }
        }

        if (!ModConfig.homes.golemSpawning) {
            return;
        }

        // Looked for before the panic is acted on, as the game's sensors run before its tasks, so a
        // villager standing beside a golem is never counted towards summoning a second.
        if (villager.ticksExisted % GOLEM_LOOK_INTERVAL == 0 && golemNearby(villager)) {
            GolemSpawner.markGolemSeen(villager, villager.world.getTotalWorldTime());
        }

        if (!villager.isChild() && villager.ticksExisted % ASK_INTERVAL == 0 && isPanicking(villager)) {
            GolemSpawner.tryToSpawn(villager, GolemSpawner.PANIC_REQUIREMENT);
        }
    }

    public static boolean isPanicking(EntityVillager villager) {
        if (villager.getLastDamageSource() != null) {
            return true;
        }

        EntityLivingBase attacker = villager.getRevengeTarget();
        if (attacker != null && attacker.isEntityAlive()
                && attacker.getDistanceSq(villager) <= ATTACKER_RANGE * ATTACKER_RANGE) {
            return true;
        }

        EntityLivingBase hostile = SEEN_HOSTILE.get(villager);
        return hostile != null && hostile.isEntityAlive();
    }

    @Nullable
    public static Entity threatOf(EntityVillager villager) {
        EntityLivingBase attacker = villager.getRevengeTarget();
        if (attacker != null && attacker.isEntityAlive()) {
            return attacker;
        }

        EntityLivingBase hostile = SEEN_HOSTILE.get(villager);
        return hostile != null && hostile.isEntityAlive() ? hostile : null;
    }

    private static boolean golemNearby(EntityVillager villager) {
        AxisAlignedBB box = villager.getEntityBoundingBox().grow(SENSE_RANGE);
        return !villager.world.getEntitiesWithinAABB(EntityIronGolem.class, box).isEmpty();
    }

    @Nullable
    private static EntityLivingBase nearestHostile(EntityVillager villager) {
        AxisAlignedBB box = villager.getEntityBoundingBox().grow(SENSE_RANGE);
        EntityLivingBase nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (EntityLivingBase candidate : villager.world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            double range = frightRange(candidate);
            if (range <= 0.0D || candidate.isDead) {
                continue;
            }

            double distance = candidate.getDistanceSq(villager);
            if (distance <= range * range && distance < nearestDistance && villager.canEntityBeSeen(candidate)) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }

        return nearest;
    }

    private static double frightRange(EntityLivingBase mob) {
        // Pillagers and ravagers, whichever mod adds them, at 1.14's distances.
        double raider = com.canoestudio.retrofuturevillageandpillage.raid.Raids.frightRange(mob);
        if (raider > 0.0D) {
            return raider;
        }
        if (mob instanceof EntityPigZombie) {
            return 0.0D;
        }
        if (mob instanceof EntityZombie || mob instanceof EntityVex) {
            return 8.0D;
        }
        if (mob instanceof EntityVindicator) {
            return 10.0D;
        }
        if (mob instanceof EntityEvoker || mob instanceof EntityIllusionIllager) {
            return 12.0D;
        }
        // 1.16's zoglin (1.16-pre5), the Nether Update Backport's, when it is installed.
        Class<? extends Entity> zoglin = zoglin();
        if (zoglin != null && zoglin.isInstance(mob)) {
            return 10.0D;
        }
        return 0.0D;
    }

    public static final ResourceLocation ZOGLIN = new ResourceLocation("retrofuturenetherupdate", "zoglin");

    private static boolean zoglinLooked;
    @Nullable
    private static Class<? extends Entity> zoglinClass;

    @Nullable
    public static Class<? extends Entity> zoglin() {
        if (!zoglinLooked) {
            EntityEntry entry = ForgeRegistries.ENTITIES.getValue(ZOGLIN);
            zoglinClass = entry == null ? null : entry.getEntityClass();
            zoglinLooked = true;
        }
        return zoglinClass;
    }
}
