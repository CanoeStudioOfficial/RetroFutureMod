package com.canoestudio.retrofuturevillageandpillage.restock;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;
import com.canoestudio.retrofuturevillageandpillage.job.Employment;
import com.canoestudio.retrofuturevillageandpillage.job.JobSite;
import com.canoestudio.retrofuturevillageandpillage.job.JobSiteWork;
import com.canoestudio.retrofuturevillageandpillage.trade.Gossip;
import com.canoestudio.retrofuturevillageandpillage.trade.LevelGate;
import com.canoestudio.retrofuturevillageandpillage.trade.TradeKey;
import com.canoestudio.retrofuturevillageandpillage.trade.TradeTables;
import com.canoestudio.retrofuturevillageandpillage.trade.TradeTracker;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Set;

public final class RestockHandler {

    private static final RestockHandler INSTANCE = new RestockHandler();

    private static final int CHECK_INTERVAL_TICKS = 20;

    private static final int TRADING_INTERVAL_TICKS = 2;

    private static final long TICKS_PER_DAY = 24000L;

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntityLiving();

        // Trades only exist server-side; the client gets a snapshot over the wire. Doing this
        // work on the client would desync the two copies of the recipe list.
        if (villager.world.isRemote || !VillagerAccess.isAvailable()) {
            return;
        }

        // Note there is deliberately no "everything is disabled, do nothing" shortcut here. The poll
        // is also what puts demand surcharges back to base prices, so it has to keep running after
        // the features are switched off - otherwise turning pricing off would freeze every trade at
        // whatever it last cost. Once prices are back at base the work is a no-op, and it is
        // throttled to once a second per villager regardless.

        // A villager found standing inside a composter fell in before composters were solid to
        // villagers, and its pathfinding cannot get it back out. Put it on top.
        if ((villager.ticksExisted + villager.getEntityId()) % CHECK_INTERVAL_TICKS == 0) {
            net.minecraft.util.math.BlockPos at = new net.minecraft.util.math.BlockPos(villager);
            if (villager.world.getBlockState(at).getBlock()
                    instanceof com.canoestudio.retrofuturevillageandpillage.block.BlockComposter) {
                villager.setPositionAndUpdate(villager.posX, at.getY() + 1.0D, villager.posZ);
            }
        }

        // Babies have no trades, and vanilla builds their list only once they grow up. They do get
        // a profession though, which they should not have until they are old enough to work.
        if (villager.isChild()) {
            if ((villager.ticksExisted + villager.getEntityId()) % CHECK_INTERVAL_TICKS == 0) {
                Employment.keepChildUnemployed(villager);
            }
            return;
        }

        // Spread the checks across ticks instead of hitting every villager on the same one. The
        // entity id offset means a village full of villagers evaluates a few per tick rather
        // than all at once every twentieth tick.
        //
        // A villager with someone trading is checked far more often. That is where completed trades
        // are noticed and the experience total pushed to the player's screen, and at the normal
        // interval the progress bar would lag up to a second behind the trade that moved it. Only
        // one villager can have a customer at a time, so the extra work is negligible.
        int interval = villager.getCustomer() != null ? TRADING_INTERVAL_TICKS : CHECK_INTERVAL_TICKS;
        if ((villager.ticksExisted + villager.getEntityId()) % interval != 0) {
            return;
        }

        // Here and nowhere else: this event fires before the villager's AI runs, so its goal list is
        // free to change. tick() is also reached from inside a goal - see workNow - and adding or
        // removing a goal from in there breaks the loop that is running it, which crashed the
        // villager's tick the moment one took the farmer's job at a composter.
        com.canoestudio.retrofuturevillageandpillage.job.FarmWork.sync(villager);

        tick(villager);
    }

    public static void workNow(EntityVillager villager) {
        if (!villager.world.isRemote && VillagerAccess.isAvailable() && !villager.isChild()) {
            // 1.14 plays the work sound every time a villager uses its workstation, restock or not.
            // It is the outward sign that a villager is at work, and a restock is simply something
            // that sometimes happens while it is.
            if (ModConfig.restock.playWorkSound && !Employment.isUnemployed(villager)) {
                WorkSounds.playFor(villager);
            }

            // A farmer's use of its composter: bread and compost. See FarmerWork.
            net.minecraft.util.math.BlockPos site = com.canoestudio.retrofuturevillageandpillage.job.JobSite.validated(villager);
            if (site != null && com.canoestudio.retrofuturevillageandpillage.job.JobSite.isAtSite(villager)) {
                com.canoestudio.retrofuturevillageandpillage.job.FarmerWork.atWorkstation(villager, site);
            }

            INSTANCE.tick(villager);
        }
    }

    private void tick(EntityVillager villager) {
        // Employment is checked before trades, because it decides whether there should be any. A
        // villager that just lost its job has its list cleared here and nothing left to poll.
        Employment.initialise(villager);
        checkJobLoss(villager);

        // Opinions wear off and spread whether or not anything is being bought, and whether or not
        // the villager has a trade to its name - a jobless villager hears and repeats news in 1.14
        // like anyone else. See Gossip.
        Gossip.decayIfDue(villager);
        Gossip.meet(villager, villager.getRNG());

        // Before the list is read: an untraded villager may be rebuilt from the other trade table.
        TradeTables.adopt(villager);

        MerchantRecipeList recipes = VillagerAccess.getBuyingList(villager);
        if (recipes == null || recipes.isEmpty()) {
            return;
        }

        repairDemand(villager, recipes);

        Set<String> liveKeys = TradeTracker.poll(villager, recipes);

        // After polling, so a level reached by the trades just counted unlocks its tier immediately
        // rather than a tick later.
        LevelGate.apply(villager);

        if (ModConfig.restock.enabled) {
            tryRestock(villager, recipes, liveKeys);
        }
    }

    private void checkJobLoss(EntityVillager villager) {
        if (JobSite.validated(villager) != null || !Employment.shouldLoseJob(villager)) {
            return;
        }

        Employment.unassign(villager);
    }

    private void tryRestock(EntityVillager villager, MerchantRecipeList recipes, Set<String> liveKeys) {
        // Stay out of the way while vanilla's own 40-tick reset countdown is running, so the two
        // never restock the same villager on the same tick.
        //
        // Note that reset no longer unlocks a tier: LevelGate clears the flag that would have, so
        // tiers follow the experience level instead. What is left of vanilla's reset is the
        // countdown itself and its regeneration effect.
        if (VillagerAccess.isVanillaResetPending(villager)) {
            return;
        }

        // Never while the trade screen is open. 1.14 cannot restock a villager that has a customer,
        // because restocking happens in a work task and a villager being traded with is not running
        // one. Doing it anyway refills the shelves under the player's hands mid-session.
        if (villager.getCustomer() != null) {
            return;
        }

        long gameTime = villager.world.getTotalWorldTime();

        // 1.14 does all of this from inside its work task, which only runs during work hours with
        // the villager standing at its workstation. So both are preconditions, and come first.
        if (!RestockRules.isWorkingHours(villager.world) || !JobSiteWork.canRestock(villager)) {
            return;
        }

        // The day turns over from the same place: a villager's day starts when it first gets to
        // work, not at midnight, and not for a villager with no job to go to.
        rollOverDay(villager, recipes, gameTime);

        if (!RestockRules.hasAllowance(villager, gameTime) || !RestockRules.hasExhaustedTrade(recipes)) {
            return;
        }

        restock(villager, recipes, gameTime);

        // Only prune on a restock. Doing it every poll would fight vanilla's career level-ups,
        // which append a tier of trades between our readings - a key absent from one poll may be
        // back in the next.
        VillagerTradeData.pruneTrades(villager, liveKeys);
    }

    private void rollOverDay(EntityVillager villager, MerchantRecipeList recipes, long gameTime) {
        long lastRestock = VillagerTradeData.getLastRestock(villager);
        long worldTime = villager.world.getWorldTime();
        long lastDayCheck = VillagerTradeData.getLastDayCheck(villager);

        boolean newDay = lastRestock != Long.MIN_VALUE
                && gameTime > lastRestock + ModConfig.restock.dailyResetTicks;

        if (lastDayCheck >= 0) {
            newDay |= (worldTime / TICKS_PER_DAY) > (lastDayCheck / TICKS_PER_DAY);
        }

        VillagerTradeData.setLastDayCheck(villager, worldTime);

        if (!newDay) {
            return;
        }

        VillagerTradeData.setLastRestock(villager, gameTime);

        catchUpDemand(villager, recipes);
        VillagerTradeData.setRestocksToday(villager, 0);
    }

    private void repairDemand(EntityVillager villager, MerchantRecipeList recipes) {
        if (VillagerTradeData.isDemandRepaired(villager)) {
            return;
        }

        VillagerTradeData.setDemandRepaired(villager);

        for (MerchantRecipe recipe : recipes) {
            String key = TradeKey.of(villager, recipe);

            if (VillagerTradeData.getDemand(villager, key) < 0) {
                VillagerTradeData.setDemand(villager, key, 0);
            }
        }
    }

    private void catchUpDemand(EntityVillager villager, MerchantRecipeList recipes) {
        int unspent = ModConfig.restock.maxRestocksPerDay - VillagerTradeData.getRestocksToday(villager);
        if (unspent <= 0 || recipes == null) {
            return;
        }

        for (MerchantRecipe recipe : recipes) {
            VillagerAccess.resetUses(recipe);
        }

        for (int i = 0; i < unspent; i++) {
            TradeTracker.updateDemandAndReset(villager, recipes);
        }
    }

    private void restock(EntityVillager villager, MerchantRecipeList recipes, long gameTime) {
        // Demand is computed from the use counts of the period now ending, so it has to be rolled
        // forward before those counts are cleared. This is the same order 1.14 uses inside
        // restock(): updateDemand() on every offer, then resetUses().
        TradeTracker.updateDemandAndReset(villager, recipes);

        for (MerchantRecipe recipe : recipes) {
            VillagerAccess.resetUses(recipe);
        }

        VillagerTradeData.setLastRestock(villager, gameTime);
        VillagerTradeData.setRestocksToday(villager, VillagerTradeData.getRestocksToday(villager) + 1);
    }
}
