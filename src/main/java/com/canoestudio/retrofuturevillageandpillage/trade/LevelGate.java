package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.village.MerchantRecipeList;

public final class LevelGate {

    private static final int CELEBRATION_TICKS = 200;

    private static final int LEVEL_UP_DELAY_TICKS = 40;

    private static final String LEVEL_UP_EARNED = "LevelUpEarned";

    private static final byte LEVEL_UP_PARTICLE_STATUS = 14;

    private LevelGate() {
    }

    public static void apply(EntityVillager villager) {
        // Always cancel vanilla's reset, even with level gating switched off. It is the thing that
        // fires regeneration particles after trades that earned nothing, and its tier unlock would
        // fight the level-up applied below.
        VillagerAccess.cancelPendingReset(villager);

        int applied = VillagerTradeData.getAppliedLevel(villager);

        if (applied < 0) {
            // First sight. Adopt whatever the villager already has rather than levelling it from
            // scratch, so villagers that predate this mod keep the trades they came with.
            VillagerTradeData.setAppliedLevel(villager, adoptedLevel(villager));
            return;
        }

        // Repair a level adopted by an earlier version, which took vanilla's counter at face value
        // and so stranded long-lived villagers above Master. Left alone they are stuck there.
        if (applied > VillagerLevel.MAX_LEVEL) {
            applied = VillagerLevel.MAX_LEVEL;
            VillagerTradeData.setAppliedLevel(villager, applied);
        }

        // 1.14 will not let a level-up land while the screen is open - its reset block is guarded by
        // "not currently trading". Holding off here is what lets the bar fill and stay full until
        // the player closes the screen, with the rank and the new trades arriving together after.
        // 26.3 (trades.tradesUpdateWhileOpen) levels the villager inside the trade instead, screen open or not.
        boolean live = ModConfig.trades.tradesUpdateWhileOpen;
        if (villager.getCustomer() != null && !live) {
            VillagerTradeData.clearLevelUpAt(villager);
            return;
        }

        // Only a level a trade has earned. 1.14 checks for a level-up inside the trade itself, so a
        // villager with experience enough for two levels takes one, and needs another trade before
        // it takes the second; it does not level twice on its own.
        if (!VillagerTradeData.root(villager).getBoolean(LEVEL_UP_EARNED) || !canLevelUp(villager, applied)) {
            VillagerTradeData.root(villager).removeTag(LEVEL_UP_EARNED);
            VillagerTradeData.clearLevelUpAt(villager);
            return;
        }

        // Then wait out vanilla's own countdown before it lands. Both versions set timeUntilReset to
        // 40 and only decrement it once the screen is closed, so a level-up arrives about two
        // seconds after walking away rather than the instant the screen shuts. That pause is what
        // makes the particles read as the villager reacting rather than as part of closing the
        // window, and without it the whole thing happened too fast to notice.
        // 26.3 has no such pause: rewardTradeXp levels the villager in the trade itself.
        if (!live) {
            long now = villager.world.getTotalWorldTime();
            long scheduled = VillagerTradeData.getLevelUpAt(villager);

            if (scheduled < 0) {
                VillagerTradeData.setLevelUpAt(villager, now + LEVEL_UP_DELAY_TICKS);
                return;
            }

            // Guard against a world whose time ran backwards, which would otherwise strand the level-up
            // until the clock caught back up.
            if (now < scheduled && now >= scheduled - LEVEL_UP_DELAY_TICKS) {
                return;
            }
        }

        VillagerTradeData.clearLevelUpAt(villager);
        VillagerTradeData.root(villager).removeTag(LEVEL_UP_EARNED);
        MerchantRecipeList before = VillagerAccess.getBuyingList(villager);
        int had = before == null ? 0 : before.size();
        levelUp(villager, applied + 1);

        // 26.3's updateTrades with a player trading: the new trades priced for them and sent to the open screen.
        if (villager.getCustomer() != null) {
            TradeScreen.refresh(villager, had);
        }
    }

    public static void noteTrade(EntityVillager villager) {
        int applied = VillagerTradeData.getAppliedLevel(villager);

        if (applied >= 0 && canLevelUp(villager, Math.min(applied, VillagerLevel.MAX_LEVEL))
                && !VillagerTradeData.root(villager).getBoolean(LEVEL_UP_EARNED)) {
            VillagerTradeData.root(villager).setBoolean(LEVEL_UP_EARNED, true);

            // The trade that earns the level is the one that pays the player the extra 5.
            TradeExperience.levelUpBonus(villager);
        }
    }

    private static int adoptedLevel(EntityVillager villager) {
        int career = Math.min(VillagerAccess.getCareerLevel(villager), VillagerLevel.MAX_LEVEL);
        int earned = VillagerLevel.levelFor(VillagerTradeData.getXp(villager));

        return Math.max(VillagerLevel.MIN_LEVEL, Math.max(career, earned));
    }

    private static boolean canLevelUp(EntityVillager villager, int applied) {
        return VillagerLevel.canLevelUp(applied)
                && VillagerTradeData.getXp(villager) >= VillagerLevel.xpForNextLevel(applied);
    }

    private static void levelUp(EntityVillager villager, int level) {
        if (ModConfig.pricing.levelGatedTrades) {
            // Counted before the unlock so only what the new tier added gets announced, rather than
            // every book the villager has ever offered.
            MerchantRecipeList before = VillagerAccess.getBuyingList(villager);
            int had = before == null ? 0 : before.size();

            TradeTables.unlockTier(villager, level);
            BookAnnouncer.announce(villager, VillagerAccess.getBuyingList(villager), had);
        }

        VillagerTradeData.setAppliedLevel(villager, level);

        // The regeneration effect is the level-up cue both versions apply directly.
        villager.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, CELEBRATION_TICKS, 0));

        // The green sparkle is a separate signal, sent as an entity status rather than an effect.
        // 1.14 fires it from its own branch of updateAITasks; both versions map status 14 to
        // VILLAGER_HAPPY particles, so one call gets the same burst here. Without it only the
        // regeneration swirls showed, which is a much weaker cue than 1.14's.
        villager.world.setEntityState(villager, LEVEL_UP_PARTICLE_STATUS);

        // Nearby clients need the new rank so the badge changes with the particles rather than the
        // next time someone walks away and back.
        LevelSyncHandler.broadcastLevelUp(villager, level);
    }
}
