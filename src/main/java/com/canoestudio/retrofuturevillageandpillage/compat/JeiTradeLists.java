package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.trade.ModernTrades;
import com.canoestudio.retrofuturevillageandpillage.trade.TradeTables;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class JeiTradeLists {

    private static final Map<VillagerRegistry.VillagerCareer, List<List<EntityVillager.ITradeList>>> SWAPPED =
            new IdentityHashMap<VillagerRegistry.VillagerCareer, List<List<EntityVillager.ITradeList>>>();

    private static Field trades;

    private JeiTradeLists() {
    }

    @javax.annotation.Nullable
    public static synchronized List<EntityVillager.ITradeList> registeredTrades(VillagerRegistry.VillagerCareer career, int level) {
        List<List<EntityVillager.ITradeList>> original = SWAPPED.get(career);
        if (original == null) {
            return career.getTrades(level);
        }
        return level >= 0 && level < original.size() ? original.get(level) : null;
    }

    public static synchronized void swapIn() {
        if (!SWAPPED.isEmpty() || !Loader.isModLoaded("jeivillagers")
                || ModConfig.trades.table != TradeTables.Table.MODERN) {
            return;
        }
        try {
            Field field = field();
            for (VillagerRegistry.VillagerProfession profession : ForgeRegistries.VILLAGER_PROFESSIONS) {
                for (VillagerRegistry.VillagerCareer career : VillagerAccess.getCareers(profession)) {
                    List<List<EntityVillager.ITradeList>> modern =
                            ModernTrades.asCareerTrades(profession.getRegistryName() + "/" + career.getName());
                    if (modern == null) {
                        continue;
                    }
                    @SuppressWarnings("unchecked")
                    List<List<EntityVillager.ITradeList>> original =
                            (List<List<EntityVillager.ITradeList>>) field.get(career);
                    SWAPPED.put(career, original);
                    field.set(career, modern);
                }
            }
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not show 1.14's trades to JEI Villagers.", e);
            restore();
        }
    }

    public static synchronized void restore() {
        if (SWAPPED.isEmpty()) {
            return;
        }
        try {
            Field field = field();
            for (Map.Entry<VillagerRegistry.VillagerCareer, List<List<EntityVillager.ITradeList>>> entry : SWAPPED.entrySet()) {
                field.set(entry.getKey(), entry.getValue());
            }
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.error("Could not put the registered villager trades back after JEI.", e);
        }
        SWAPPED.clear();
    }

    private static Field field() {
        if (trades == null) {
            trades = ReflectionHelper.findField(VillagerRegistry.VillagerCareer.class, "trades");
            trades.setAccessible(true);
        }
        return trades;
    }
}
