package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import javax.annotation.Nullable;
import java.util.List;

public final class TradeTables {

    private static final String TABLE = "TradeTable";

    private static final String TIER_ENDS = "TierEnds";

    public enum Table {
        MODERN,
        LEGACY
    }

    private TradeTables() {
    }

    @Nullable
    public static String careerKey(EntityVillager villager) {
        VillagerRegistry.VillagerCareer career = careerOf(villager);
        if (career == null) {
            return null;
        }
        VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
        return profession.getRegistryName() + "/" + career.getName();
    }

    @Nullable
    public static Table recorded(EntityVillager villager) {
        NBTTagCompound root = VillagerTradeData.root(villager);
        if (!root.hasKey(TABLE)) {
            return null;
        }
        return "modern".equals(root.getString(TABLE)) ? Table.MODERN : Table.LEGACY;
    }

    private static Table forNewTrades(EntityVillager villager) {
        String key = careerKey(villager);
        if (ModConfig.trades.table == Table.MODERN && key != null && ModernTrades.has(key)) {
            return Table.MODERN;
        }
        return Table.LEGACY;
    }

    private static void record(EntityVillager villager, Table table) {
        VillagerTradeData.root(villager).setString(TABLE, table == Table.MODERN ? "modern" : "legacy");
    }

    public static MerchantRecipeList buildFirstTier(EntityVillager villager) {
        MerchantRecipeList list = new MerchantRecipeList();
        Table table = forNewTrades(villager);

        if (table == Table.MODERN) {
            ModernTrades.addTier(careerKey(villager), 1, villager, list, villager.getRNG());
        } else {
            addLegacyTier(villager, 1, list);
        }
        // Another mod's career may add any number of trades per registered entry, so counting its
        // entries afterwards says nothing reliable about where a level ends. Recording it does.
        VillagerTradeData.root(villager).setIntArray(TIER_ENDS, new int[]{list.size()});

        record(villager, table);
        return list;
    }

    public static void unlockTier(EntityVillager villager, int tier) {
        Table table = recorded(villager);
        String key = careerKey(villager);

        if (table == Table.MODERN && key != null && ModernTrades.has(key)) {
            MerchantRecipeList list = VillagerAccess.getBuyingList(villager);
            if (list == null) {
                return;
            }

            ModernTrades.addTier(key, tier, villager, list, villager.getRNG());

            // Kept in step with vanilla's counter, which other code still reads as a progress hint.
            VillagerAccess.setCareerLevel(villager, tier);
            recordTierEnd(villager, tier, list.size());
            com.canoestudio.retrofuturevillageandpillage.compat.TradeStagesCompat.label(villager);
            return;
        }

        // The career's registered trades for this level, appended as vanilla's populateBuyingList
        // would - but read through JeiTradeLists rather than through vanilla, so they are always
        // 1.12.2's own. A career with nothing registered for the level adds nothing, as vanilla does.
        MerchantRecipeList list = VillagerAccess.getBuyingList(villager);
        if (list == null) {
            VillagerAccess.unlockTier(villager, tier);
            return;
        }
        addLegacyTier(villager, tier, list);
        VillagerAccess.setCareerLevel(villager, tier);
        // Only extends a record this mod started; a list vanilla built has none to extend.
        if (VillagerTradeData.root(villager).hasKey(TIER_ENDS)) {
            recordTierEnd(villager, tier, list.size());
        }
        com.canoestudio.retrofuturevillageandpillage.compat.TradeStagesCompat.label(villager);
    }

    private static void recordTierEnd(EntityVillager villager, int tier, int size) {
        int[] ends = VillagerTradeData.root(villager).getIntArray(TIER_ENDS);
        int[] grown = new int[Math.max(ends.length, tier)];
        System.arraycopy(ends, 0, grown, 0, Math.min(ends.length, grown.length));
        for (int i = ends.length; i < tier - 1; i++) {
            grown[i] = i == 0 ? 0 : grown[i - 1];
        }
        grown[tier - 1] = size;
        VillagerTradeData.root(villager).setIntArray(TIER_ENDS, grown);
    }

    public static int tierOf(EntityVillager villager, int index) {
        int[] ends = VillagerTradeData.root(villager).getIntArray(TIER_ENDS);
        if (ends.length == 0) {
            return 0;
        }
        for (int i = 0; i < ends.length; i++) {
            if (index < ends[i]) {
                return i + 1;
            }
        }
        // Past every level: a trade another mod appended, read as tier one as TradeTier does.
        return 1;
    }

    public static void adopt(EntityVillager villager) {
        MerchantRecipeList list = VillagerAccess.getBuyingList(villager);
        if (list == null && villager.getCustomer() == null) {
            buildFirstTrades(villager);
            return;
        }
        if (list == null || list.isEmpty() || villager.getCustomer() != null) {
            return;
        }

        Table recorded = recorded(villager);
        if (recorded == null) {
            // Built before this was tracked, or by vanilla's own spawn path: 1.12.2's career lists.
            recorded = Table.LEGACY;
            record(villager, recorded);
        }

        Table wanted = forNewTrades(villager);
        if (recorded == wanted || !ModConfig.trades.rebuildUntradedVillagers || hasTraded(villager, list)) {
            return;
        }

        // A legacy list holding more than its career's own trades has been added to by something
        // else - another mod teaching it a trade, say. That is the player's doing as surely as a
        // trade is, so it is left exactly as it is.
        if (recorded == Table.LEGACY && list.size() != legacyCount(villager)) {
            return;
        }

        int level = Math.max(1, Math.min(VillagerLevel.MAX_LEVEL, VillagerTradeData.getAppliedLevel(villager)));
        MerchantRecipeList rebuilt = buildFirstTier(villager);
        VillagerAccess.setBuyingList(villager, rebuilt);
        VillagerAccess.setCareerLevel(villager, 1);

        for (int tier = 2; tier <= level; tier++) {
            if (wanted == Table.MODERN) {
                unlockTier(villager, tier);
            } else {
                addLegacyTier(villager, tier, rebuilt);
                VillagerAccess.setCareerLevel(villager, tier);
                recordTierEnd(villager, tier, rebuilt.size());
            }
        }

        RetroFutureVillageAndPillage.LOGGER.debug("Rebuilt an untraded villager's trades from the {} table.", wanted);
    }

    private static void buildFirstTrades(EntityVillager villager) {
        if (villager.isChild() || careerOf(villager) == null
                || com.canoestudio.retrofuturevillageandpillage.job.Employment.isUnemployed(villager)
                || com.canoestudio.retrofuturevillageandpillage.job.Employment.isNitwit(villager)) {
            return;
        }
        MerchantRecipeList list = buildFirstTier(villager);
        if (list.isEmpty()) {
            // Nothing registered for level one: left to vanilla, as before.
            VillagerTradeData.root(villager).removeTag(TIER_ENDS);
            return;
        }
        VillagerAccess.setBuyingList(villager, list);
        VillagerAccess.setCareerLevel(villager, 1);
        if (VillagerTradeData.getAppliedLevel(villager) < 1) {
            VillagerTradeData.setAppliedLevel(villager, 1);
        }
    }

    private static boolean hasTraded(EntityVillager villager, MerchantRecipeList list) {
        if (VillagerTradeData.getXp(villager) > 0) {
            return true;
        }
        for (MerchantRecipe recipe : list) {
            if (recipe.getToolUses() > 0) {
                return true;
            }
        }
        return false;
    }

    private static int legacyCount(EntityVillager villager) {
        VillagerRegistry.VillagerCareer career = careerOf(villager);
        if (career == null) {
            return -1;
        }
        int level = Math.max(1, VillagerTradeData.getAppliedLevel(villager));
        int count = 0;
        for (int tier = 0; tier < level; tier++) {
            List<EntityVillager.ITradeList> trades =
                    com.canoestudio.retrofuturevillageandpillage.compat.JeiTradeLists.registeredTrades(career, tier);
            if (trades == null) {
                break;
            }
            count += trades.size();
        }
        return count;
    }

    private static void addLegacyTier(EntityVillager villager, int tier, MerchantRecipeList list) {
        VillagerRegistry.VillagerCareer career = careerOf(villager);
        if (career == null) {
            return;
        }
        try {
            List<EntityVillager.ITradeList> trades =
                    com.canoestudio.retrofuturevillageandpillage.compat.JeiTradeLists.registeredTrades(career, tier - 1);
            if (trades != null) {
                for (EntityVillager.ITradeList trade : trades) {
                    trade.addMerchantRecipe(villager, list, villager.getRNG());
                }
            }
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not build level {} trades for a villager.", tier, e);
        }
    }

    @Nullable
    private static VillagerRegistry.VillagerCareer careerOf(EntityVillager villager) {
        try {
            VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
            int id = VillagerAccess.getCareerId(villager);
            if (profession == null || id <= 0) {
                return null;
            }
            List<VillagerRegistry.VillagerCareer> careers = VillagerAccess.getCareers(profession);
            return id - 1 < careers.size() ? careers.get(id - 1) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
