package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.compat.ConvertedVillagers;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;

import net.minecraft.entity.Entity;

import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class Zombification {

    private static final String ROOT = "retrofuturevillageandpillage";
    private static final String CARRIED = "CarriedVillager";
    private static final String OFFERS = "Offers";
    private static final String CAREER_ID = "CareerId";
    private static final String CAREER_LEVEL = "CareerLevel";

    private static final int TAG_COMPOUND = 10;

    private static final double HANDOVER_RANGE = 2.0D;

    private static final double SAME_SPOT = 0.1D;

    private static final long HANDOVER_TICKS = 5L;

    private static final List<Snapshot> PENDING = new ArrayList<Snapshot>();

    private static final class Snapshot {

        final int dimension;
        final double x;
        final double y;
        final double z;
        final long at;
        final NBTTagCompound data;

        Snapshot(EntityVillager villager, NBTTagCompound data) {
            this.dimension = villager.world.provider.getDimension();
            this.x = villager.posX;
            this.y = villager.posY;
            this.z = villager.posZ;
            this.at = villager.world.getTotalWorldTime();
            this.data = data;
        }

        double distanceTo(EntityZombieVillager zombie) {
            if (zombie.world.provider.getDimension() != this.dimension) {
                return -1.0D;
            }

            double dx = zombie.posX - this.x;
            double dy = zombie.posY - this.y;
            double dz = zombie.posZ - this.z;
            double distance = dx * dx + dy * dy + dz * dz;

            return distance <= HANDOVER_RANGE * HANDOVER_RANGE ? distance : -1.0D;
        }
    }

    @SubscribeEvent
    public void onVillagerDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityVillager) || event.getEntityLiving().world.isRemote) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntityLiving();
        long now = villager.world.getTotalWorldTime();

        expire(now);
        PENDING.add(new Snapshot(villager, snapshot(villager)));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onZombieJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityZombieVillager)) {
            return;
        }

        EntityZombieVillager zombie = (EntityZombieVillager) event.getEntity();
        if (isCarrying(zombie)) {
            ConvertedVillagers.keepOrdinary(zombie);
            return;
        }

        long now = zombie.world.getTotalWorldTime();

        expire(now);

        Snapshot nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Snapshot snapshot : PENDING) {
            double distance = snapshot.distanceTo(zombie);
            if (distance >= 0.0D && distance < nearestDistance) {
                nearest = snapshot;
                nearestDistance = distance;
            }
        }
        if (nearest == null) {
            return;
        }

        PENDING.remove(nearest);
        zombie.getEntityData().setTag(CARRIED, nearest.data);
        ConvertedVillagers.keepOrdinary(zombie);

        // One a player has traded with stays put until it is cured, as in the game, so a villager
        // zombified on purpose for the cure discount is still there to cure.
        if (nearest.data.getCompoundTag(ROOT).getInteger("Xp") > 0) {
            zombie.enablePersistence();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onVillagerJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();
        EntityZombieVillager zombie = convertingUnder(villager);
        if (zombie == null) {
            return;
        }

        restore(villager, zombie);
        ConvertedVillagers.keepOrdinary(villager);
    }

    public static boolean isCarrying(Entity entity) {
        return entity instanceof EntityZombieVillager && entity.getEntityData().hasKey(CARRIED, TAG_COMPOUND);
    }

    static void restore(EntityVillager villager, EntityZombieVillager zombie) {
        NBTTagCompound carried = zombie.getEntityData().getCompoundTag(CARRIED);
        if (carried.getSize() == 0) {
            return;
        }

        // Career first: the trades belong to it, and vanilla has just rolled a random one.
        VillagerAccess.setCareerId(villager, carried.getInteger(CAREER_ID));
        VillagerAccess.setCareerLevel(villager, carried.getInteger(CAREER_LEVEL));

        if (carried.hasKey(OFFERS, TAG_COMPOUND)) {
            VillagerAccess.setBuyingList(villager,
                    new MerchantRecipeList(carried.getCompoundTag(OFFERS)));
        }

        // Everything this mod tracks, in one piece: level, experience, demand, restock timers and
        // the gossip the villager held about every player it had met.
        if (carried.hasKey(ROOT, TAG_COMPOUND)) {
            villager.getEntityData().setTag(ROOT, carried.getCompoundTag(ROOT).copy());
        }

        zombie.getEntityData().removeTag(CARRIED);
    }

    private static NBTTagCompound snapshot(EntityVillager villager) {
        NBTTagCompound data = new NBTTagCompound();

        data.setInteger(CAREER_ID, VillagerAccess.getCareerId(villager));
        data.setInteger(CAREER_LEVEL, VillagerAccess.getCareerLevel(villager));

        MerchantRecipeList recipes = VillagerAccess.getBuyingList(villager);
        if (recipes != null && !recipes.isEmpty()) {
            data.setTag(OFFERS, recipes.getRecipiesAsTags());
        }

        NBTTagCompound ours = villager.getEntityData().getCompoundTag(ROOT);
        if (ours.getSize() > 0) {
            data.setTag(ROOT, ours.copy());
        }

        return data;
    }

    private static void expire(long now) {
        for (Iterator<Snapshot> it = PENDING.iterator(); it.hasNext(); ) {
            if (now - it.next().at > HANDOVER_TICKS) {
                it.remove();
            }
        }
    }

    @Nullable
    static EntityZombieVillager convertingUnder(EntityVillager villager) {
        AxisAlignedBB box = villager.getEntityBoundingBox().grow(1.0D);

        EntityZombieVillager best = null;
        double bestDistance = Double.MAX_VALUE;

        for (EntityZombieVillager zombie
                : villager.world.getEntitiesWithinAABB(EntityZombieVillager.class, box)) {
            if (!zombie.isConverting()) {
                continue;
            }

            double distance = zombie.getDistanceSq(villager);
            if (!zombie.isDead && distance > SAME_SPOT * SAME_SPOT) {
                continue;
            }

            // The removed zombie wins over a live one on the same spot; otherwise the nearest.
            boolean better = best == null
                    || zombie.isDead && !best.isDead
                    || zombie.isDead == best.isDead && distance < bestDistance;
            if (better) {
                best = zombie;
                bestDistance = distance;
            }
        }

        return best;
    }

}
