package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.trade.VillagerLevel;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.HashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class VillagerLevelCache {

    private static final Map<Integer, Integer> LEVELS = new HashMap<Integer, Integer>();

    private static final Map<Integer, Integer> CAREERS = new HashMap<Integer, Integer>();

    private static final Map<Integer, String> TYPES = new HashMap<Integer, String>();

    public static void accept(int entityId, int level, int careerId, int type) {
        LEVELS.put(entityId, level);
        CAREERS.put(entityId, careerId);
        if (type >= 0 && type < com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes.NAMES.length) {
            TYPES.put(entityId, com.canoestudio.retrofuturevillageandpillage.data.VillagerTypes.NAMES[type]);
        }
    }

    @javax.annotation.Nullable
    public static String type(EntityVillager villager) {
        return TYPES.get(villager.getEntityId());
    }

    public static int career(EntityVillager villager) {
        Integer career = CAREERS.get(villager.getEntityId());
        return career == null ? -1 : career;
    }

    public static int get(EntityVillager villager) {
        Integer level = LEVELS.get(villager.getEntityId());
        return level == null ? VillagerLevel.MIN_LEVEL : level;
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            LEVELS.clear();
            CAREERS.clear();
            TYPES.clear();
        }
    }
}
