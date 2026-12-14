package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

public final class VillageDebug {

    private static final double RANGE = 48.0D;

    private static final long REPEAT_TICKS = 600L;

    private static final java.util.Map<String, Long> SAID = new java.util.HashMap<String, Long>();

    private VillageDebug() {
    }

    public static boolean on() {
        return ModConfig.homes.debugMessages;
    }

    public static void repeat(EntityVillager villager, String key, String message) {
        if (!on() || villager.world.isRemote) {
            return;
        }

        String id = villager.getEntityId() + "/" + key;
        long now = villager.world.getTotalWorldTime();
        Long last = SAID.get(id);

        if (last != null && now - last.longValue() < REPEAT_TICKS) {
            return;
        }

        SAID.put(id, Long.valueOf(now));
        say(villager, message);
    }

    public static void say(EntityVillager villager, String message) {
        if (!on() || villager.world.isRemote) {
            return;
        }

        TextComponentString line = new TextComponentString("[village] " + message);
        line.getStyle().setColor(TextFormatting.DARK_AQUA);

        for (EntityPlayer player : villager.world.playerEntities) {
            if (player.getDistanceSq(villager) <= RANGE * RANGE) {
                player.sendMessage(line);
            }
        }
    }
}
