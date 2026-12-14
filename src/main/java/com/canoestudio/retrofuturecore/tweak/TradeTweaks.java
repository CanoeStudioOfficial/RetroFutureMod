package com.canoestudio.retrofuturecore.tweak;

import com.canoestudio.retrofuturecore.trade.TradeRegistry;
import com.canoestudio.retrofuturecore.trade.TradeRegistry.TraderPool;
import com.canoestudio.retrofuturecore.trade.TradeRegistry.TraderTrade;
import com.canoestudio.retrofuturecore.trade.TradeRegistry.VillagerTrade;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

public final class TradeTweaks {

    private enum Kind { ADD, REMOVE, REMOVE_ALL }

    private static final class Op {
        final Kind kind;
        @Nullable
        final String scope;
        final int level;
        @Nullable
        final Object trade;
        @Nullable
        final Predicate<MerchantRecipe> filter;

        Op(Kind kind, @Nullable String scope, int level, @Nullable Object trade, @Nullable Predicate<MerchantRecipe> filter) {
            this.kind = kind;
            this.scope = scope;
            this.level = level;
            this.trade = trade;
            this.filter = filter;
        }

        boolean covers(String scope, int level) {
            return (this.scope == null || this.scope.equals(scope)) && (this.level == 0 || this.level == level);
        }
    }

    private static final List<Op> VILLAGER = new ArrayList<Op>();
    private static final List<Op> TRADER = new ArrayList<Op>();

    private TradeTweaks() {
    }

    // ---------------------------------------------------------------------------------------------
    // Villagers
    // ---------------------------------------------------------------------------------------------

    public static synchronized void addVillagerTrade(String careerKey, int level, VillagerTrade trade) {
        VILLAGER.add(new Op(Kind.ADD, careerKey, level, trade, null));
    }

    public static synchronized void removeVillagerTrades(@Nullable String careerKey, int level, Predicate<MerchantRecipe> filter) {
        VILLAGER.add(new Op(Kind.REMOVE, careerKey, level, null, filter));
    }

    public static synchronized void removeAllVillagerTrades(@Nullable String careerKey, int level) {
        VILLAGER.add(new Op(Kind.REMOVE_ALL, careerKey, level, null, null));
    }

    public static synchronized boolean changesVillagers() {
        return !VILLAGER.isEmpty();
    }

    public static synchronized List<VillagerTrade> villagerPool(String careerKey, int level, List<VillagerTrade> own) {
        if (VILLAGER.isEmpty()) {
            return own;
        }
        List<VillagerTrade> out = new ArrayList<VillagerTrade>();
        List<Predicate<MerchantRecipe>> filters = filters(VILLAGER, -1, careerKey, level);
        if (filters != null) {
            for (VillagerTrade trade : own) {
                out.add(filtered(trade, filters));
            }
        }
        for (int i = 0; i < VILLAGER.size(); i++) {
            Op op = VILLAGER.get(i);
            if (op.kind == Kind.ADD && op.covers(careerKey, level)) {
                List<Predicate<MerchantRecipe>> later = filters(VILLAGER, i, careerKey, level);
                if (later != null) {
                    out.add(filtered((VillagerTrade) op.trade, later));
                }
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------
    // Wandering trader
    // ---------------------------------------------------------------------------------------------

    public static synchronized void addTraderTrade(TraderPool pool, TraderTrade trade) {
        TRADER.add(new Op(Kind.ADD, pool.name(), 0, trade, null));
    }

    public static synchronized void removeTraderTrades(@Nullable TraderPool pool, Predicate<MerchantRecipe> filter) {
        TRADER.add(new Op(Kind.REMOVE, pool == null ? null : pool.name(), 0, null, filter));
    }

    public static synchronized void removeAllTraderTrades(@Nullable TraderPool pool) {
        TRADER.add(new Op(Kind.REMOVE_ALL, pool == null ? null : pool.name(), 0, null, null));
    }

    public static synchronized List<TraderTrade> traderPool(TraderPool pool, List<TraderTrade> own) {
        if (TRADER.isEmpty()) {
            return own;
        }
        List<TraderTrade> out = new ArrayList<TraderTrade>();
        List<Predicate<MerchantRecipe>> filters = filters(TRADER, -1, pool.name(), 0);
        if (filters != null) {
            for (TraderTrade trade : own) {
                out.add(filtered(trade, filters));
            }
        }
        for (int i = 0; i < TRADER.size(); i++) {
            Op op = TRADER.get(i);
            if (op.kind == Kind.ADD && op.covers(pool.name(), 0)) {
                List<Predicate<MerchantRecipe>> later = filters(TRADER, i, pool.name(), 0);
                if (later != null) {
                    out.add(filtered((TraderTrade) op.trade, later));
                }
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------

    @Nullable
    private static List<Predicate<MerchantRecipe>> filters(List<Op> ops, int after, String scope, int level) {
        List<Predicate<MerchantRecipe>> out = new ArrayList<Predicate<MerchantRecipe>>();
        for (int i = after + 1; i < ops.size(); i++) {
            Op op = ops.get(i);
            if (op.kind == Kind.ADD || !op.covers(scope, level)) {
                continue;
            }
            if (op.kind == Kind.REMOVE_ALL) {
                return null;
            }
            out.add(op.filter);
        }
        return out;
    }

    private static boolean refused(@Nullable MerchantRecipe recipe, List<Predicate<MerchantRecipe>> filters) {
        if (recipe == null) {
            return false;
        }
        for (Predicate<MerchantRecipe> filter : filters) {
            if (filter.test(recipe)) {
                return true;
            }
        }
        return false;
    }

    private static VillagerTrade filtered(final VillagerTrade trade, final List<Predicate<MerchantRecipe>> filters) {
        if (filters.isEmpty()) {
            return trade;
        }
        return new VillagerTrade() {
            @Override
            public boolean available() {
                return trade.available();
            }

            @Nullable
            @Override
            public MerchantRecipe offer(@Nullable EntityVillager villager, Random random) {
                MerchantRecipe recipe = trade.offer(villager, random);
                return refused(recipe, filters) ? null : recipe;
            }
        };
    }

    private static TraderTrade filtered(final TraderTrade trade, final List<Predicate<MerchantRecipe>> filters) {
        if (filters.isEmpty()) {
            return trade;
        }
        return new TraderTrade() {
            @Override
            public boolean available() {
                return trade.available();
            }

            @Nullable
            @Override
            public MerchantRecipe offer(Random random) {
                MerchantRecipe recipe = trade.offer(random);
                return refused(recipe, filters) ? null : recipe;
            }
        };
    }
}
