package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;

public final class ReputationEvents {

    private static final double WITNESS_RANGE = 16.0D;

    @Nullable
    private static Field conversionStarter;

    private static boolean resolved;

    @SubscribeEvent
    public void onHurt(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityVillager) || event.getEntityLiving().world.isRemote) {
            return;
        }

        EntityPlayer player = playerBehind(event.getSource().getTrueSource());
        if (player != null) {
            Gossip.add((EntityVillager) event.getEntityLiving(), player.getUniqueID(),
                    GossipType.MINOR_NEGATIVE, 25);
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityVillager) || event.getEntityLiving().world.isRemote) {
            return;
        }

        EntityPlayer player = playerBehind(event.getSource().getTrueSource());
        if (player == null) {
            return;
        }

        EntityVillager victim = (EntityVillager) event.getEntityLiving();
        AxisAlignedBB box = victim.getEntityBoundingBox().grow(WITNESS_RANGE);

        // Only the villagers the victim could see. 1.14 tells the villagers in its VISIBLE_MOBS
        // memory - inside the same 16 blocks, and in line of sight - so a killing behind a wall, or
        // on the floor above, goes unwitnessed by the villagers on the other side of it.
        for (EntityVillager witness : victim.world.getEntitiesWithinAABB(EntityVillager.class, box)) {
            if (witness != victim && victim.canEntityBeSeen(witness)) {
                Gossip.add(witness, player.getUniqueID(), GossipType.MAJOR_NEGATIVE, 25);
            }
        }
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinWorldEvent event) {
        if (!ModConfig.pricing.gossipEnabled || event.getWorld().isRemote) {
            return;
        }

        if (!(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();
        EntityZombieVillager zombie = Zombification.convertingUnder(villager);

        if (zombie == null) {
            return;
        }

        // Its trades, level, experience and gossip are already back - Zombification put them back
        // at a higher priority - so the discount applies to the book it was already selling.

        UUID curer = curerOf(zombie);
        if (curer != null) {
            Gossip.add(villager, curer, GossipType.MAJOR_POSITIVE, 20);
            Gossip.add(villager, curer, GossipType.MINOR_POSITIVE, 25);
        }
    }

    @Nullable
    private static UUID curerOf(EntityZombieVillager zombie) {
        Field field = starterField();
        if (field == null) {
            return null;
        }

        try {
            return (UUID) field.get(zombie);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    @Nullable
    private static Field starterField() {
        if (resolved) {
            return conversionStarter;
        }

        resolved = true;

        try {
            conversionStarter = ReflectionHelper.findField(
                    EntityZombieVillager.class, "converstionStarter", "field_191992_by");
            conversionStarter.setAccessible(true);
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.warn(
                    "Could not read who cures a zombie villager; cure discounts are off.", e);
            conversionStarter = null;
        }

        return conversionStarter;
    }

    @Nullable
    private static EntityPlayer playerBehind(@Nullable Entity source) {
        return source instanceof EntityPlayer ? (EntityPlayer) source : null;
    }
}
