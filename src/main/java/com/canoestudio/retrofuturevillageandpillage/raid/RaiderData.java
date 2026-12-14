package com.canoestudio.retrofuturevillageandpillage.raid;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;

public final class RaiderData {

    private static final String RAID = "RaidId";
    private static final String WAVE = "RaidWave";
    private static final String LEADER = "RaidLeader";

    private RaiderData() {
    }

    public static int raidId(EntityLiving entity) {
        return root(entity).getInteger(RAID);
    }

    public static int wave(EntityLiving entity) {
        return root(entity).getInteger(WAVE);
    }

    public static boolean isLeader(EntityLiving entity) {
        return root(entity).getBoolean(LEADER);
    }

    static void join(EntityLiving entity, int raidId, int wave) {
        NBTTagCompound root = root(entity);
        root.setInteger(RAID, raidId);
        root.setInteger(WAVE, wave);
        save(entity, root);
    }

    static void setLeader(EntityLiving entity, boolean leader) {
        NBTTagCompound root = root(entity);
        root.setBoolean(LEADER, leader);
        save(entity, root);
    }

    static void leave(EntityLiving entity) {
        NBTTagCompound root = root(entity);
        root.removeTag(RAID);
        root.removeTag(WAVE);
        save(entity, root);
    }

    private static NBTTagCompound root(EntityLiving entity) {
        return entity.getEntityData().getCompoundTag(RetroFutureVillageAndPillage.MOD_ID);
    }

    private static void save(EntityLiving entity, NBTTagCompound root) {
        entity.getEntityData().setTag(RetroFutureVillageAndPillage.MOD_ID, root);
    }
}
