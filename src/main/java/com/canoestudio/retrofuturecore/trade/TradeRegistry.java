package com.canoestudio.retrofuturecore.trade;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class TradeRegistry {

    public interface VillagerTrade {

        default boolean available() {
            return true;
        }

        @Nullable
        MerchantRecipe offer(@Nullable EntityVillager villager, Random random);
    }

    public interface TraderTrade {

        default boolean available() {
            return true;
        }

        @Nullable
        MerchantRecipe offer(Random random);
    }

    public enum TraderPool {
        BUYING,
        SPECIAL,
        ORDINARY
    }

    private static final Map<String, List<List<VillagerTrade>>> VILLAGER = new HashMap<String, List<List<VillagerTrade>>>();
    private static final Map<TraderPool, List<TraderTrade>> TRADER = new EnumMap<TraderPool, List<TraderTrade>>(TraderPool.class);

    private TradeRegistry() {
    }

    public static synchronized void addVillagerTrade(String careerKey, int level, VillagerTrade trade) {
        if (level < 1 || level > 5) {
            throw new IllegalArgumentException("Villager levels are 1 to 5, not " + level);
        }
        List<List<VillagerTrade>> levels = VILLAGER.get(careerKey);
        if (levels == null) {
            levels = new ArrayList<List<VillagerTrade>>();
            for (int i = 0; i < 5; i++) {
                levels.add(new ArrayList<VillagerTrade>());
            }
            VILLAGER.put(careerKey, levels);
        }
        levels.get(level - 1).add(trade);
    }

    public static synchronized List<VillagerTrade> villagerTrades(String careerKey, int level) {
        List<List<VillagerTrade>> levels = VILLAGER.get(careerKey);
        if (levels == null || level < 1 || level > 5) {
            return Collections.emptyList();
        }
        return new ArrayList<VillagerTrade>(levels.get(level - 1));
    }

    public static synchronized void addTraderTrade(TraderPool pool, TraderTrade trade) {
        List<TraderTrade> list = TRADER.get(pool);
        if (list == null) {
            list = new ArrayList<TraderTrade>();
            TRADER.put(pool, list);
        }
        list.add(trade);
    }

    public static synchronized List<TraderTrade> traderTrades(TraderPool pool) {
        List<TraderTrade> list = TRADER.get(pool);
        return list == null ? Collections.<TraderTrade>emptyList() : new ArrayList<TraderTrade>(list);
    }
}
