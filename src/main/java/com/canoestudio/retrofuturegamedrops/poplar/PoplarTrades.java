package com.canoestudio.retrofuturegamedrops.poplar;

import com.canoestudio.retrofuturecore.trade.TradeRegistry;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;

import java.util.Random;

final class PoplarTrades {

    private PoplarTrades() {
    }

    static void init() {
        TradeRegistry.addTraderTrade(TradeRegistry.TraderPool.ORDINARY, sell(PoplarContent.sapling, 1, 5, 8));
        TradeRegistry.addTraderTrade(TradeRegistry.TraderPool.ORDINARY, sell(PoplarContent.shelfMushroom, 3, 1, 12));
        TradeRegistry.addTraderTrade(TradeRegistry.TraderPool.SPECIAL, sell(PoplarContent.set.log, 8, 1, 4));
    }

    private static TradeRegistry.TraderTrade sell(final Block block, final int count, final int emeralds, final int uses) {
        return new TradeRegistry.TraderTrade() {
            @Override
            public boolean available() {
                return block != null;
            }

            @Override
            public MerchantRecipe offer(Random random) {
                return new MerchantRecipe(new ItemStack(Items.EMERALD, emeralds), ItemStack.EMPTY,
                        new ItemStack(block, count), 0, uses);
            }
        };
    }
}
