package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;
import com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public final class TradeTracker {

    private static final int TRADING_GOSSIP = 4;

    private static final byte HAPPY_PARTICLES = 14;

    private static final Map<EntityVillager, UUID> LAST_CUSTOMER = new WeakHashMap<EntityVillager, UUID>();

    private TradeTracker() {
    }

    public static Set<String> poll(EntityVillager villager, MerchantRecipeList recipes) {
        // Keeps the payment slot loaded while a player is trading - see PacketRefillTrade.topUp.
        if (villager.getCustomer() instanceof EntityPlayerMP) {
            com.canoestudio.retrofuturevillageandpillage.network.PacketRefillTrade.Handler
                    .topUp((EntityPlayerMP) villager.getCustomer());
        }

        Set<String> liveKeys = new HashSet<String>();
        int xpGained = 0;
        int tradesMade = 0;

        // Remembered while the screen is open, because the poll that notices the last trade can
        // land just after the player has closed it - see the TRADING gossip below.
        EntityPlayer customer = villager.getCustomer();
        if (customer != null) {
            LAST_CUSTOMER.put(villager, customer.getUniqueID());
        }

        for (int index = 0; index < recipes.size(); index++) {
            MerchantRecipe recipe = recipes.get(index);
            String key = TradeKey.of(villager, recipe);
            liveKeys.add(key);

            // Before reading uses, so a trade brought up to 1.14's stock is not treated as sold out
            // on the same pass that raised its ceiling.
            TradeStock.normalise(recipe);

            int uses = recipe.getToolUses();
            int lastSeen = VillagerTradeData.getLastSeenUses(villager, key);

            // A negative delta means something reset the count behind our back - most likely
            // vanilla's own restock path, which we deliberately leave running. Re-baseline rather
            // than trying to interpret it.
            int delta = uses - lastSeen;
            if (delta > 0) {
                int counted = countedTrades(recipe, lastSeen, delta);

                tradesMade += counted;
                xpGained += counted * TradeXp.forTrade(recipe, TradeTier.forIndex(villager, index));

                // The game marks a trade selling out with the same green sparkle as a new trade
                // appearing, so a player can see which one just ran dry.
                if (lastSeen < recipe.getMaxTradeUses() && uses >= recipe.getMaxTradeUses()) {
                    villager.world.setEntityState(villager, HAPPY_PARTICLES);
                }
            }

            if (delta != 0) {
                VillagerTradeData.setLastSeenUses(villager, key, uses);
            }

            // Prices are only carried in the recipe while someone is trading - see PricingHandler.
            // With no customer the recipe should be sitting at its base price, so this is both where
            // we learn what that base is and where we put back any surcharge left over from the last
            // trading session. Doing it here rather than on GUI close also covers the cases a close
            // event would miss: a disconnect mid-trade, or a chunk unloading with the screen open.
            if (villager.getCustomer() == null) {
                PriceEngine.recordBaseIfAbsent(villager, recipe, key);
                PriceEngine.restoreBasePrice(villager, recipe, key);
            }
        }

        if (xpGained > 0) {
            VillagerTradeData.setXp(villager, VillagerTradeData.getXp(villager) + xpGained);
            pushToCustomer(villager, recipes);
        }

        if (tradesMade > 0) {
            // 1.14 decides whether a trade has earned a level-up at the moment of the trade, and
            // nowhere else. See LevelGate.noteTrade.
            LevelGate.noteTrade(villager);

            // Each trade raises the TRADING opinion of the player who made it. It caps at 25, so
            // trading your way into a villager's good books is worth about one emerald off and no
            // more - being liked is a courtesy here, not a business model.
            //
            // For any trade, whether or not it paid the villager experience, and for the player who
            // made it even if the screen has closed since: 1.14 holds on to the last customer for
            // exactly this.
            //
            // Per trade, not per batch: a shift-click that buys five times is five trades.
            UUID who = customer != null ? customer.getUniqueID() : LAST_CUSTOMER.get(villager);
            if (who != null) {
                Gossip.add(villager, who, GossipType.TRADING, TRADING_GOSSIP * tradesMade);
            }
        }

        return liveKeys;
    }

    private static int countedTrades(MerchantRecipe recipe, int lastSeen, int delta) {
        int remaining = recipe.getMaxTradeUses() - lastSeen;
        return Math.max(0, Math.min(delta, remaining));
    }

    private static void pushToCustomer(EntityVillager villager, MerchantRecipeList recipes) {
        if (!ModConfig.display.showVillagerLevel) {
            return;
        }

        EntityPlayer customer = villager.getCustomer();
        if (customer instanceof EntityPlayerMP) {
            NetworkHandler.sendVillagerData(
                    (EntityPlayerMP) customer,
                    VillagerTradeData.getXp(villager),
                    Math.max(VillagerLevel.MIN_LEVEL, VillagerTradeData.getAppliedLevel(villager)),
                    TradeXp.forList(villager, recipes),
                    TradeXp.usesList(recipes),
                    PriceEngine.baseList(villager, recipes));
        }
    }

    public static void updateDemandAndReset(EntityVillager villager, MerchantRecipeList recipes) {
        for (MerchantRecipe recipe : recipes) {
            String key = TradeKey.of(villager, recipe);

            if (ModConfig.pricing.demandPricing) {
                int demand = VillagerTradeData.getDemand(villager, key);
                int updated = PriceEngine.updatedDemand(demand, recipe.getToolUses(), recipe.getMaxTradeUses());
                VillagerTradeData.setDemand(villager, key, updated);
            }

            // The caller is about to zero the recipe's uses, so our baseline must go to zero too.
            VillagerTradeData.setLastSeenUses(villager, key, 0);
        }
    }

    public static void resetTracking(EntityVillager villager, MerchantRecipe recipe) {
        VillagerTradeData.setLastSeenUses(villager, TradeKey.of(villager, recipe), recipe.getToolUses());
    }
}
