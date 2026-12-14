package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;

import java.util.HashMap;
import java.util.Map;

public final class TradeStock {

    private static final int ENCHANTED_GEAR = 3;

    private static final Map<Item, Integer> SELLING = new HashMap<Item, Integer>();

    private static final Map<Item, Integer> BUYING = new HashMap<Item, Integer>();

    static {
        // EmeraldForItemsTrade at 16.
        sells(16, Items.WHEAT, Items.POTATO, Items.CARROT, Items.BEETROOT, Items.STRING, Items.COAL,
                Items.STICK, Items.FEATHER, Items.PAPER, Items.ROTTEN_FLESH, Items.CHICKEN,
                Items.PORKCHOP, Items.RABBIT, Items.MUTTON, Items.BEEF, Items.LEATHER, Items.CLAY_BALL);
        sells(16, Blocks.WOOL, Blocks.GLASS_PANE, Blocks.STONE);

        // EmeraldForItemsTrade at 12.
        sells(12, Items.FLINT, Items.BOOK, Items.WRITABLE_BOOK, Items.COMPASS, Items.GOLD_INGOT,
                Items.RABBIT_FOOT, Items.GLASS_BOTTLE, Items.NETHER_WART, Items.IRON_INGOT,
                Items.LAVA_BUCKET, Items.DIAMOND, Items.RABBIT_HIDE, Items.QUARTZ);
        sells(12, Blocks.PUMPKIN, Blocks.MELON_BLOCK, Blocks.TRIPWIRE_HOOK);

        // ItemsForEmeraldsTrade at 16. Everything not listed is 12, the constructor's default.
        buys(16, Items.BREAD, Items.APPLE, Items.COOKED_FISH, Items.COOKED_PORKCHOP,
                Items.COOKED_CHICKEN, Items.BRICK);
        buys(16, Blocks.WOOL, Blocks.CARPET, Blocks.STONEBRICK, Blocks.STONE);

        // The one unenchanted trade 1.14 limits to 3.
        buys(ENCHANTED_GEAR, Items.DIAMOND_HOE);
    }

    private TradeStock() {
    }

    public static void normalise(MerchantRecipe recipe) {
        boolean playerBuying = PriceEngine.pricedStack(recipe).getItem() == Items.EMERALD;
        int fallback = playerBuying ? ModConfig.pricing.buyingTradeStock : ModConfig.pricing.sellingTradeStock;

        // Zero switches stock handling off for that direction entirely, table and all.
        if (fallback <= 0) {
            return;
        }

        int current = recipe.getMaxTradeUses();
        int known = fromTable(recipe, playerBuying);

        if (known > 0) {
            if (current != known) {
                recipe.increaseMaxTradeUses(known - current);
            }
        } else if (current < fallback) {
            recipe.increaseMaxTradeUses(fallback - current);
        }
    }

    private static int fromTable(MerchantRecipe recipe, boolean playerBuying) {
        if (playerBuying) {
            ItemStack sold = recipe.getItemToSell();

            // EnchantedItemForEmeraldsTrade. Enchanted books are their own trade, at 12.
            if (sold.isItemEnchanted() && sold.getItem() != Items.ENCHANTED_BOOK) {
                return ENCHANTED_GEAR;
            }

            Integer stock = BUYING.get(sold.getItem());
            return stock == null ? 0 : stock.intValue();
        }

        ItemStack taken = recipe.getItemToBuy();

        // Two items share an id with metadata telling them apart, and 1.14 stocks them differently.
        if (taken.getItem() == Items.FISH) {
            // Cod and salmon 16; clownfish and pufferfish, 1.14's tropical fish and pufferfish, 12.
            return taken.getMetadata() <= 1 ? 16 : 12;
        }
        if (taken.getItem() == Items.DYE) {
            // Metadata 0 is the ink sac, 12 from a librarian. The other dyes are a shepherd's 16.
            return taken.getMetadata() == 0 ? 12 : 16;
        }

        Integer stock = SELLING.get(taken.getItem());
        return stock == null ? 0 : stock.intValue();
    }

    private static void sells(int stock, Item... items) {
        for (Item item : items) {
            SELLING.put(item, Integer.valueOf(stock));
        }
    }

    private static void sells(int stock, Block... blocks) {
        for (Block block : blocks) {
            SELLING.put(Item.getItemFromBlock(block), Integer.valueOf(stock));
        }
    }

    private static void buys(int stock, Item... items) {
        for (Item item : items) {
            BUYING.put(item, Integer.valueOf(stock));
        }
    }

    private static void buys(int stock, Block... blocks) {
        for (Block block : blocks) {
            BUYING.put(Item.getItemFromBlock(block), Integer.valueOf(stock));
        }
    }
}
