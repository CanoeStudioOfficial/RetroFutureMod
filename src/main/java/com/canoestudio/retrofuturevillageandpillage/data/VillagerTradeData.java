package com.canoestudio.retrofuturevillageandpillage.data;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Set;

public final class VillagerTradeData {

    private static final String ROOT = "retrofuturevillageandpillage";

    private static final String LAST_RESTOCK = "LastRestock";
    private static final String RESTOCKS_TODAY = "RestocksToday";
    private static final String LAST_DAY_CHECK = "LastDayCheck";
    private static final String DEMAND_REPAIRED = "DemandRepaired";
    private static final String XP = "Xp";
    private static final String APPLIED_LEVEL = "AppliedLevel";
    private static final String LEVEL_UP_AT = "LevelUpAt";
    private static final String TRADES = "Trades";

    private static final String TRADE_BASE = "Base";
    private static final String TRADE_BASE_SECOND = "BaseSecond";
    private static final String TRADE_DEMAND = "Demand";
    private static final String TRADE_USES = "Uses";

    private static final int TAG_COMPOUND = 10;
    private static final int TAG_ANY_NUMBER = 99;

    private VillagerTradeData() {
    }

    public static NBTTagCompound root(EntityVillager villager) {
        NBTTagCompound forgeData = villager.getEntityData();
        if (!forgeData.hasKey(ROOT, TAG_COMPOUND)) {
            forgeData.setTag(ROOT, new NBTTagCompound());
        }
        return forgeData.getCompoundTag(ROOT);
    }

    private static NBTTagCompound trades(EntityVillager villager) {
        NBTTagCompound root = root(villager);
        if (!root.hasKey(TRADES, TAG_COMPOUND)) {
            root.setTag(TRADES, new NBTTagCompound());
        }
        return root.getCompoundTag(TRADES);
    }

    private static NBTTagCompound trade(EntityVillager villager, String key) {
        NBTTagCompound trades = trades(villager);
        if (!trades.hasKey(key, TAG_COMPOUND)) {
            trades.setTag(key, new NBTTagCompound());
        }
        return trades.getCompoundTag(key);
    }

    // ---------------------------------------------------------------- restock

    public static long getLastRestock(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        return tag.hasKey(LAST_RESTOCK, TAG_ANY_NUMBER) ? tag.getLong(LAST_RESTOCK) : Long.MIN_VALUE;
    }

    public static void setLastRestock(EntityVillager villager, long gameTime) {
        root(villager).setLong(LAST_RESTOCK, gameTime);
    }

    public static int getRestocksToday(EntityVillager villager) {
        return root(villager).getInteger(RESTOCKS_TODAY);
    }

    public static void setRestocksToday(EntityVillager villager, int count) {
        root(villager).setInteger(RESTOCKS_TODAY, count);
    }

    public static long getLastDayCheck(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        return tag.hasKey(LAST_DAY_CHECK, TAG_ANY_NUMBER) ? tag.getLong(LAST_DAY_CHECK) : -1L;
    }

    public static void setLastDayCheck(EntityVillager villager, long worldTime) {
        root(villager).setLong(LAST_DAY_CHECK, worldTime);
    }

    public static boolean isDemandRepaired(EntityVillager villager) {
        return root(villager).getBoolean(DEMAND_REPAIRED);
    }

    public static void setDemandRepaired(EntityVillager villager) {
        root(villager).setBoolean(DEMAND_REPAIRED, true);
    }

    // --------------------------------------------------------------------- xp

    public static int getXp(EntityVillager villager) {
        return root(villager).getInteger(XP);
    }

    public static void setXp(EntityVillager villager, int xp) {
        root(villager).setInteger(XP, Math.max(0, xp));
    }

    public static int getAppliedLevel(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        return tag.hasKey(APPLIED_LEVEL, TAG_ANY_NUMBER) ? tag.getInteger(APPLIED_LEVEL) : -1;
    }

    public static void setAppliedLevel(EntityVillager villager, int tier) {
        root(villager).setInteger(APPLIED_LEVEL, tier);
    }

    public static long getLevelUpAt(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        return tag.hasKey(LEVEL_UP_AT, TAG_ANY_NUMBER) ? tag.getLong(LEVEL_UP_AT) : -1L;
    }

    public static void setLevelUpAt(EntityVillager villager, long gameTime) {
        root(villager).setLong(LEVEL_UP_AT, gameTime);
    }

    public static void clearLevelUpAt(EntityVillager villager) {
        root(villager).removeTag(LEVEL_UP_AT);
    }

    // ------------------------------------------------------------ per-trade

    public static int getBaseCount(EntityVillager villager, String key) {
        NBTTagCompound tag = trade(villager, key);
        return tag.hasKey(TRADE_BASE, TAG_ANY_NUMBER) ? tag.getInteger(TRADE_BASE) : -1;
    }

    public static void setBaseCount(EntityVillager villager, String key, int baseCount) {
        trade(villager, key).setInteger(TRADE_BASE, baseCount);
    }

    public static void clearBaseCount(EntityVillager villager, String key) {
        trade(villager, key).removeTag(TRADE_BASE);
    }

    public static int getSecondBaseCount(EntityVillager villager, String key) {
        NBTTagCompound tag = trade(villager, key);
        return tag.hasKey(TRADE_BASE_SECOND, TAG_ANY_NUMBER) ? tag.getInteger(TRADE_BASE_SECOND) : -1;
    }

    public static void setSecondBaseCount(EntityVillager villager, String key, int baseCount) {
        trade(villager, key).setInteger(TRADE_BASE_SECOND, baseCount);
    }

    public static boolean hasDemand(EntityVillager villager, String key) {
        return trade(villager, key).hasKey(TRADE_DEMAND, TAG_ANY_NUMBER);
    }

    public static int getDemand(EntityVillager villager, String key) {
        return trade(villager, key).getInteger(TRADE_DEMAND);
    }

    public static void setDemand(EntityVillager villager, String key, int demand) {
        trade(villager, key).setInteger(TRADE_DEMAND, demand);
    }

    public static int getLastSeenUses(EntityVillager villager, String key) {
        return trade(villager, key).getInteger(TRADE_USES);
    }

    public static void setLastSeenUses(EntityVillager villager, String key, int uses) {
        trade(villager, key).setInteger(TRADE_USES, uses);
    }

    public static void pruneTrades(EntityVillager villager, Set<String> liveKeys) {
        NBTTagCompound trades = trades(villager);
        for (String key : trades.getKeySet().toArray(new String[0])) {
            if (!liveKeys.contains(key)) {
                trades.removeTag(key);
            }
        }
    }
}
