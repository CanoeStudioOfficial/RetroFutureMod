package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturevillageandpillage.trade.VillagerLevel;

import com.canoestudio.retrofuturevillageandpillage.raid.RaidView;

import com.canoestudio.retrofuturevillageandpillage.raid.Raids;

import net.minecraft.entity.Entity;

import com.canoestudio.retrofuturevillageandpillage.crossbow.ItemCrossbow;
import com.canoestudio.retrofuturevillageandpillage.trade.Gossip;
import com.canoestudio.retrofuturevillageandpillage.trade.GossipType;
import com.canoestudio.retrofuturevillageandpillage.trade.TradeTables;
import com.canoestudio.retrofuturevillageandpillage.trader.TraderTrades;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;

import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Village &amp; Pillage's villager systems for other mods: gossip and reputation, the level-gated trade tables, and
 * the wandering trader's trades.
 */
public final class VillageAndPillageApi {

    private VillageAndPillageApi() {
    }

    /** Adds gossip about a player to a villager (the weighted reputation of 1.14). */
    public static void addGossip(EntityVillager villager, UUID player, GossipType type, int amount) {
        Gossip.add(villager, player, type, amount);
    }

    /** @return a player's reputation with a villager, the weighted sum of its gossip */
    public static int reputation(EntityVillager villager, EntityPlayer player) {
        return Gossip.reputation(villager, player);
    }

    /** Forgets a player's negative gossip with a villager; true when something was removed. */
    public static boolean forgive(EntityVillager villager, UUID player) {
        return Gossip.forgive(villager, player);
    }

    /** @return the villager's first-tier trades, built from its career's table */
    public static MerchantRecipeList firstTierTrades(EntityVillager villager) {
        return TradeTables.buildFirstTier(villager);
    }

    /** Unlocks a trade tier of a villager. */
    public static void unlockTradeTier(EntityVillager villager, int tier) {
        TradeTables.unlockTier(villager, tier);
    }

    /** @return the tier a trade of the villager's list belongs to */
    public static int tradeTier(EntityVillager villager, int index) {
        return TradeTables.tierOf(villager, index);
    }

    /** @return a wandering trader's trades */
    public static MerchantRecipeList wanderingTrades(Random random) {
        return TraderTrades.roll(random);
    }

    /** @return example wandering trader trades, for docs and probes */
    public static List<MerchantRecipe> wanderingTradeExamples(Random random) {
        return TraderTrades.examples(random);
    }

    // ------------------------------------------------------------------------------------------
    // CrossbowItem (in CrossbowItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in crossbow, or null while the crossbow stream is off */
    @Nullable
    public static ItemCrossbow crossbow() {
        return CrossbowItem.builtIn();
    }

    /**
     * Registers a crossbow of your own with the built-in crossbow's stats, poses and client model (see
     * {@link CrossbowItem}). Same as {@link CrossbowItem#register}.
     */
    @Nullable
    public static ItemCrossbow registerCrossbow(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return CrossbowItem.register(event, id);
    }

    // ---- Raids and villager levels ----

    public static boolean usingOwnRaids() {
        return Raids.usingOwnRaids();
    }

    public static RaidView raidView() {
        return Raids.view();
    }

    public static boolean usingRaidsBackport() {
        return Raids.usingRaidsBackport();
    }

    public static boolean isRaider(Entity entity) {
        return Raids.isRaider(entity);
    }

    public static double raidFrightRange(Entity entity) {
        return Raids.frightRange(entity);
    }

    public static int heroLevel(EntityPlayer player) {
        return Raids.heroLevel(player);
    }

    public static int heroDiscount(EntityPlayer player, int basePrice) {
        return Raids.heroDiscount(player, basePrice);
    }

    public static int villagerLevelFor(int xp) {
        return VillagerLevel.levelFor(xp);
    }

    public static int villagerXpForLevel(int level) {
        return VillagerLevel.xpForLevel(level);
    }

    public static int villagerXpForNextLevel(int level) {
        return VillagerLevel.xpForNextLevel(level);
    }

    public static boolean villagerCanLevelUp(int level) {
        return VillagerLevel.canLevelUp(level);
    }
}
