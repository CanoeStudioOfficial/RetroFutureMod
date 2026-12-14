package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.MerchantRecipe;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class EnchantedTrades {

    private static final Set<String> UNTRADEABLE = new HashSet<String>(Arrays.asList("soul_speed", "swift_sneak", "wind_burst"));

    private static final int MAX_COST = 64;

    private EnchantedTrades() {
    }

    public static List<Enchantment> tradeable() {
        boolean tag = TradeVersion.current().atLeast(TradeVersion.V1_21);
        List<Enchantment> out = new ArrayList<Enchantment>();
        for (Enchantment e : ForgeRegistries.ENCHANTMENTS.getValuesCollection()) {
            if (e.getRegistryName() != null && e.isAllowedOnBooks() && (!tag || !UNTRADEABLE.contains(e.getRegistryName().getPath()))) {
                out.add(e);
            }
        }
        return out;
    }

    public static int bookCost(Enchantment enchantment, int level, Random random) {
        int cost = 2 + random.nextInt(5 + level * 10) + 3 * level;
        return enchantment.isTreasureEnchantment() ? cost * 2 : cost;
    }

    @Nullable
    public static MerchantRecipe book(int stock, Random random) {
        List<Enchantment> pool = tradeable();
        if (pool.isEmpty()) {
            // 26.1 discards a book that rolled nothing; before it the trade sold a plain book. Neither happens with a
            // registry holding any enchantment.
            return null;
        }
        Enchantment enchantment = pool.get(random.nextInt(pool.size()));
        int level = MathHelper.getInt(random, enchantment.getMinLevel(), enchantment.getMaxLevel());
        ItemStack sold = ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(enchantment, level));
        int cost = MathHelper.clamp(bookCost(enchantment, level, random), 0, MAX_COST);
        if (cost < 1) {
            return null;
        }
        return new MerchantRecipe(new ItemStack(Items.EMERALD, cost), new ItemStack(Items.BOOK), sold, 0, stock);
    }

    @Nullable
    public static MerchantRecipe item(Item item, int basePrice, int stock, Random random) {
        int level = 5 + random.nextInt(15);
        ItemStack result = EnchantmentHelper.addRandomEnchantment(random, new ItemStack(item), level, false);
        if (ModConfig.trades.modernEnchantedTrades && TradeVersion.current().atLeast(TradeVersion.V26) && !result.isItemEnchanted()) {
            return null;
        }
        return new MerchantRecipe(new ItemStack(Items.EMERALD, Math.min(basePrice + level, MAX_COST)), ItemStack.EMPTY,
                result, 0, stock);
    }
}
