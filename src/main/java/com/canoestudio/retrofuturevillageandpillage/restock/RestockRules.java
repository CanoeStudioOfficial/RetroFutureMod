package com.canoestudio.retrofuturevillageandpillage.restock;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;

public final class RestockRules {

    private static final long TICKS_PER_DAY = 24000L;

    private RestockRules() {
    }

    public static boolean isWorkingHours(World world) {
        if (!ModConfig.restock.workHoursOnly) {
            return true;
        }

        long timeOfDay = world.getWorldTime() % TICKS_PER_DAY;
        int start = ModConfig.restock.workStartTime;
        int end = ModConfig.restock.workEndTime;

        if (start <= end) {
            return timeOfDay >= start && timeOfDay < end;
        }

        // A window configured to run through midnight.
        return timeOfDay >= start || timeOfDay < end;
    }

    public static boolean hasAllowance(EntityVillager villager, long gameTime) {
        int spent = VillagerTradeData.getRestocksToday(villager);

        if (spent >= ModConfig.restock.maxRestocksPerDay) {
            return false;
        }

        if (spent == 0) {
            return true;
        }

        long lastRestock = VillagerTradeData.getLastRestock(villager);

        // Never restocked - always eligible. See the sentinel note on getLastRestock.
        if (lastRestock == Long.MIN_VALUE) {
            return true;
        }

        // Guard against a world whose time ran backwards (a /time set, or a restored backup).
        // Without this the villager would be locked out until game time caught back up.
        if (gameTime < lastRestock) {
            return true;
        }

        return gameTime > lastRestock + ModConfig.restock.cooldownTicks;
    }

    public static boolean hasExhaustedTrade(MerchantRecipeList recipes) {
        if (recipes == null) {
            return false;
        }

        for (MerchantRecipe recipe : recipes) {
            if (recipe.isRecipeDisabled()) {
                return true;
            }
        }

        return false;
    }
}
