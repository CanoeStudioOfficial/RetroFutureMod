package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class PriceEngine {

    private PriceEngine() {
    }

    public static int[] baseList(EntityVillager villager, MerchantRecipeList recipes) {
        if (recipes == null) {
            return new int[0];
        }

        int[] values = new int[recipes.size()];

        for (int i = 0; i < recipes.size(); i++) {
            MerchantRecipe recipe = recipes.get(i);
            int base = storedBase(villager, recipe, TradeKey.of(villager, recipe));

            values[i] = Math.max(0, base);
        }

        return values;
    }

    public static void recordBaseIfAbsent(EntityVillager villager, MerchantRecipe recipe, String key) {
        ItemStack buy = pricedStack(recipe);
        if (buy.isEmpty() || storedBase(villager, recipe, key) >= 0) {
            return;
        }

        // Whatever it costs right now is its base price - including any adjustment another mod made
        // when it built the trade, which we want to preserve rather than normalise away.
        storeBase(villager, recipe, key, buy.getCount());
        startDemand(villager, recipe, key);
    }

    private static void startDemand(EntityVillager villager, MerchantRecipe recipe, String key) {
        if (!VillagerTradeData.hasDemand(villager, key)) {
            VillagerTradeData.setDemand(villager, key, -2 * recipe.getMaxTradeUses());
        }
    }

    public static ItemStack pricedStack(MerchantRecipe recipe) {
        return pricesSecond(recipe) ? recipe.getSecondItemToBuy() : recipe.getItemToBuy();
    }

    public static ItemStack unpricedStack(MerchantRecipe recipe) {
        return pricesSecond(recipe) ? recipe.getItemToBuy() : recipe.getSecondItemToBuy();
    }

    private static boolean pricesSecond(MerchantRecipe recipe) {
        ItemStack second = recipe.getSecondItemToBuy();

        return !second.isEmpty()
                && second.getItem() == Items.EMERALD
                && recipe.getItemToBuy().getItem() != Items.EMERALD;
    }

    private static int storedBase(EntityVillager villager, MerchantRecipe recipe, String key) {
        if (!pricesSecond(recipe)) {
            return VillagerTradeData.getBaseCount(villager, key);
        }

        int stale = VillagerTradeData.getBaseCount(villager, key);
        if (stale >= 0) {
            ItemStack first = recipe.getItemToBuy();
            first.setCount(MathHelper.clamp(stale, 1, first.getMaxStackSize()));
            VillagerTradeData.clearBaseCount(villager, key);
        }

        return VillagerTradeData.getSecondBaseCount(villager, key);
    }

    private static void storeBase(EntityVillager villager, MerchantRecipe recipe, String key, int base) {
        if (pricesSecond(recipe)) {
            VillagerTradeData.setSecondBaseCount(villager, key, base);
        } else {
            VillagerTradeData.setBaseCount(villager, key, base);
        }
    }

    public static void applyPrice(EntityVillager villager, MerchantRecipe recipe, String key) {
        applyPrice(villager, recipe, key, 0);
    }

    public static void applyPrice(EntityVillager villager, MerchantRecipe recipe, String key,
                                  int discount) {
        applyPrice(villager, recipe, key, discount, null);
    }

    public static void applyPrice(EntityVillager villager, MerchantRecipe recipe, String key,
                                  int discount, @javax.annotation.Nullable net.minecraft.entity.player.EntityPlayer customer) {
        ItemStack buy = pricedStack(recipe);
        if (buy.isEmpty()) {
            return;
        }

        int base = storedBase(villager, recipe, key);
        if (base < 0) {
            // Not yet recorded - the villager has never been polled at rest. Treat the current
            // price as the base rather than skipping, so a trade is never left unpriced.
            base = buy.getCount();
            storeBase(villager, recipe, key, base);
            startDemand(villager, recipe, key);
        }

        if (customer != null) {
            discount += com.canoestudio.retrofuturevillageandpillage.raid.Raids.heroDiscount(customer, base);
        }

        int demand = VillagerTradeData.getDemand(villager, key);
        buy.setCount(priceFor(base, demand, discount, buy.getMaxStackSize(), multiplierFor(recipe)));
    }

    public static void restoreBasePrice(EntityVillager villager, MerchantRecipe recipe, String key) {
        ItemStack buy = pricedStack(recipe);
        if (buy.isEmpty()) {
            return;
        }

        int base = storedBase(villager, recipe, key);
        if (base >= 0 && buy.getCount() != base) {
            buy.setCount(base);
        }
    }

    public static int priceFor(int base, int demand, int maxStackSize) {
        return priceFor(base, demand, 0, maxStackSize);
    }

    public static int priceFor(int base, int demand, int discount, int maxStackSize) {
        return priceFor(base, demand, discount, maxStackSize, ModConfig.pricing.priceMultiplier);
    }

    public static int priceFor(int base, int demand, int discount, int maxStackSize, double multiplier) {
        int surcharge = Math.max(0, MathHelper.floor((float) base * demand * multiplier));
        return MathHelper.clamp(base + surcharge + discount, 1, maxStackSize);
    }

    public static double multiplierFor(MerchantRecipe recipe) {
        return isPremium(recipe.getItemToSell())
                ? ModConfig.pricing.premiumPriceMultiplier
                : ModConfig.pricing.priceMultiplier;
    }

    private static boolean isPremium(ItemStack sold) {
        if (sold.isEmpty()) {
            return false;
        }

        Item item = sold.getItem();

        // Any map item: Game Drops Backport turns sold explorer maps into its own map items.
        if (item == Items.ENCHANTED_BOOK || item instanceof net.minecraft.item.ItemMap) {
            return true;
        }

        if (sold.isItemEnchanted()) {
            return item != Items.IRON_SWORD && item != Items.BOW;
        }

        return PREMIUM_PLAIN.contains(item);
    }

    private static final Set<Item> PREMIUM_PLAIN = new HashSet<Item>(Arrays.asList(
            Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS,
            Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS,
            Items.CHAINMAIL_BOOTS, Items.SHIELD, Items.IRON_AXE, Items.STONE_AXE, Items.STONE_SHOVEL,
            Items.STONE_PICKAXE, Items.STONE_HOE, Items.DIAMOND_HOE, Items.SADDLE,
            Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS,
            Items.LEATHER_BOOTS));

    private static final int SAFETY_LIMIT = 1000000;

    public static int updatedDemand(int demand, int uses, int maxUses) {
        int updated = demand + uses - (maxUses - uses);
        int ceiling = ModConfig.pricing.maxDemand > 0 ? ModConfig.pricing.maxDemand : SAFETY_LIMIT;
        return MathHelper.clamp(updated, -ceiling, ceiling);
    }
}
