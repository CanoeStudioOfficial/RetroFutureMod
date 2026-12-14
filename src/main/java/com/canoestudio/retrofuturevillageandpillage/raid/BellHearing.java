package com.canoestudio.retrofuturevillageandpillage.raid;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Map;
import java.util.WeakHashMap;

public final class BellHearing {

    public static final double REACH = 32.0D;

    public static final long HIDE_TICKS = 300L;

    private static final Map<EntityVillager, Long> HEARD = new WeakHashMap<EntityVillager, Long>();

    private BellHearing() {
    }

    public static void ring(World world, BlockPos pos) {
        if (world.isRemote) {
            return;
        }

        long now = world.getTotalWorldTime();
        double reachSq = REACH * REACH;

        for (EntityVillager villager : world.getEntitiesWithinAABB(EntityVillager.class,
                new AxisAlignedBB(pos).grow(REACH))) {
            if (villager.isEntityAlive() && villager.getDistanceSq(pos) <= reachSq) {
                HEARD.put(villager, now);
            }
        }
    }

    public static boolean heardRecently(EntityVillager villager) {
        Long heard = HEARD.get(villager);
        return heard != null && villager.world.getTotalWorldTime() - heard < HIDE_TICKS;
    }

    public static void forget(EntityVillager villager) {
        HEARD.remove(villager);
    }
}
