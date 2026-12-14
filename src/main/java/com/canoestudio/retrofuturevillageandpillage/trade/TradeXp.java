package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

public final class TradeXp {

    private static final int[] SELLING = {2, 10, 20, 30, 30};

    private static final int[] BUYING = {1, 5, 10, 15, 30};

    private TradeXp() {
    }

    public static int[] forList(EntityVillager villager, MerchantRecipeList recipes) {
        if (recipes == null) {
            return new int[0];
        }

        int[] values = new int[recipes.size()];
        for (int i = 0; i < recipes.size(); i++) {
            values[i] = forTrade(recipes.get(i), TradeTier.forIndex(villager, i));
        }
        return values;
    }

    public static int[] usesList(MerchantRecipeList recipes) {
        if (recipes == null) {
            return new int[0];
        }

        int[] values = new int[recipes.size()];
        for (int i = 0; i < recipes.size(); i++) {
            values[i] = recipes.get(i).getToolUses();
        }
        return values;
    }

    public static int forTrade(MerchantRecipe recipe, int tier) {
        if (!recipe.getRewardsExp()) {
            return 0;
        }

        int index = Math.max(1, Math.min(VillagerLevel.MAX_LEVEL, tier)) - 1;

        // The player paying emeralds means they are buying from the villager. This is the same test
        // vanilla uses in EntityVillager.useRecipe to decide whether the villager gains wealth.
        int[] table = PriceEngine.pricedStack(recipe).getItem() == Items.EMERALD ? BUYING : SELLING;

        int base = table[index];
        return Math.max(0, Math.round((float) base * (float) ModConfig.pricing.xpMultiplier));
    }
}
