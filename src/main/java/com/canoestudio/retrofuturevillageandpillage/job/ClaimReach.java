package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;

public final class ClaimReach {

    private static final long GIVE_UP_AFTER = 1200L;

    private static final int TAG_ANY_NUMBER = 99;

    public enum Claim {
        JOB("JobCantReachSince"),
        HOME("HomeCantReachSince");

        private final String key;

        Claim(String key) {
            this.key = key;
        }
    }

    private ClaimReach() {
    }

    public static void walked(EntityVillager villager, Claim claim, boolean pathFound) {
        if (pathFound) {
            reached(villager, claim);
        } else {
            failed(villager, claim);
        }
    }

    public static void failed(EntityVillager villager, Claim claim) {
        NBTTagCompound tag = VillagerTradeData.root(villager);
        if (!tag.hasKey(claim.key, TAG_ANY_NUMBER)) {
            tag.setLong(claim.key, villager.world.getTotalWorldTime());
        }
    }

    public static void reached(EntityVillager villager, Claim claim) {
        VillagerTradeData.root(villager).removeTag(claim.key);
    }

    public static boolean givenUp(EntityVillager villager, Claim claim) {
        NBTTagCompound tag = VillagerTradeData.root(villager);
        if (!tag.hasKey(claim.key, TAG_ANY_NUMBER)) {
            return false;
        }

        long since = tag.getLong(claim.key);
        long now = villager.world.getTotalWorldTime();

        // A world whose time was set back would otherwise hold the claim until the clock caught up.
        if (now < since) {
            tag.setLong(claim.key, now);
            return false;
        }

        return now - since > GIVE_UP_AFTER;
    }
}
