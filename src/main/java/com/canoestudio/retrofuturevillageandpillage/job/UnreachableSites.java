package com.canoestudio.retrofuturevillageandpillage.job;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

final class UnreachableSites {

    private static final long FORGET_AFTER = 1200L;

    private static final Map<UUID, Map<BlockPos, Long>> FAILED = new HashMap<UUID, Map<BlockPos, Long>>();

    private UnreachableSites() {
    }

    static boolean recentlyFailed(EntityVillager villager, BlockPos pos, long now) {
        Map<BlockPos, Long> mine = FAILED.get(villager.getUniqueID());
        if (mine == null) {
            return false;
        }

        Long when = mine.get(pos);
        return when != null && now - when < FORGET_AFTER;
    }

    static void forget(BlockPos pos) {
        for (Map<BlockPos, Long> mine : FAILED.values()) {
            mine.remove(pos);
        }
    }

    static void remember(EntityVillager villager, BlockPos pos, long now) {
        Map<BlockPos, Long> mine = FAILED.get(villager.getUniqueID());

        if (mine == null) {
            mine = new HashMap<BlockPos, Long>();
            FAILED.put(villager.getUniqueID(), mine);
        }

        mine.put(pos, now);
        prune(now);
    }

    private static void prune(long now) {
        Iterator<Map.Entry<UUID, Map<BlockPos, Long>>> villagers = FAILED.entrySet().iterator();

        while (villagers.hasNext()) {
            Map<BlockPos, Long> mine = villagers.next().getValue();
            Iterator<Map.Entry<BlockPos, Long>> sites = mine.entrySet().iterator();

            while (sites.hasNext()) {
                if (now - sites.next().getValue() >= FORGET_AFTER) {
                    sites.remove();
                }
            }

            if (mine.isEmpty()) {
                villagers.remove();
            }
        }
    }
}
