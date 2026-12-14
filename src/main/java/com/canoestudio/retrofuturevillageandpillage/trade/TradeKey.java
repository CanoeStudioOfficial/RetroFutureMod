package com.canoestudio.retrofuturevillageandpillage.trade;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

import java.util.Map;
import java.util.WeakHashMap;

public final class TradeKey {

    private static final Map<MerchantRecipe, String> CACHE = new WeakHashMap<MerchantRecipe, String>();

    private TradeKey() {
    }

    public static String of(EntityVillager villager, MerchantRecipe recipe) {
        String cached = CACHE.get(recipe);
        if (cached != null) {
            return cached;
        }

        String base = compute(recipe);
        String key = base + ordinal(villager, recipe, base);

        CACHE.put(recipe, key);
        return key;
    }

    private static String ordinal(EntityVillager villager, MerchantRecipe recipe, String base) {
        MerchantRecipeList recipes = VillagerAccess.getBuyingList(villager);
        if (recipes == null) {
            return "";
        }

        int seen = 0;
        for (MerchantRecipe other : recipes) {
            if (other == recipe) {
                break;
            }
            if (base.equals(compute(other))) {
                seen++;
            }
        }

        return seen == 0 ? "" : "." + seen;
    }

    private static String compute(MerchantRecipe recipe) {
        StringBuilder sb = new StringBuilder();
        appendStack(sb, recipe.getItemToBuy(), false);
        sb.append('|');
        appendStack(sb, recipe.getSecondItemToBuy(), false);
        sb.append('|');
        appendStack(sb, recipe.getItemToSell(), true);

        // The assembled string can be long - an enchanted book's NBT is not short - and it becomes
        // an NBT key stored once per trade per villager. Hashing keeps the saved data small and
        // bounded. A collision would mean two trades on the same villager sharing a demand value,
        // which is a mispriced trade rather than a crash; at 64 bits across the handful of trades
        // one villager has, it is not a realistic concern.
        return Long.toHexString(hash64(sb.toString()));
    }

    private static void appendStack(StringBuilder sb, ItemStack stack, boolean includeNbt) {
        if (stack.isEmpty()) {
            sb.append("empty");
            return;
        }

        ResourceLocation id = stack.getItem().getRegistryName();
        sb.append(id == null ? "unknown" : id.toString());
        sb.append('#').append(stack.getMetadata());

        if (includeNbt && stack.hasTagCompound()) {
            sb.append('@').append(stack.getTagCompound());
        }
    }

    private static long hash64(String s) {
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < s.length(); i++) {
            hash ^= s.charAt(i);
            hash *= 0x100000001b3L;
        }
        return hash;
    }
}
