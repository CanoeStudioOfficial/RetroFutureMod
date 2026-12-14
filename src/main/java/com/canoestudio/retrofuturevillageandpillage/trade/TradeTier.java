package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import java.util.List;

public final class TradeTier {

    private static final int MAX_TIERS_SCANNED = 32;

    private TradeTier() {
    }

    public static int forIndex(EntityVillager villager, int recipeIndex) {
        if (recipeIndex < 0) {
            return 1;
        }

        // A villager built from 1.14's table recorded where each level ended, since a level there
        // adds two trades drawn from a pool rather than a fixed list.
        int recorded = TradeTables.tierOf(villager, recipeIndex);
        if (recorded > 0) {
            return recorded;
        }

        VillagerRegistry.VillagerCareer career = careerOf(villager);
        if (career == null) {
            return 1;
        }

        int cumulative = 0;
        for (int tier = 0; tier < MAX_TIERS_SCANNED; tier++) {
            List<EntityVillager.ITradeList> trades =
                    com.canoestudio.retrofuturevillageandpillage.compat.JeiTradeLists.registeredTrades(career, tier);
            if (trades == null) {
                break;
            }

            cumulative += trades.size();
            if (recipeIndex < cumulative) {
                return Math.min(VillagerLevel.MAX_LEVEL, tier + 1);
            }
        }

        // Past everything the career defines. That means a trade another mod appended directly to
        // the list rather than registering through the career system - RLCraft Villager Tomes does
        // exactly this with player-taught enchanted books. Treated as tier one, because guessing
        // low costs a slightly stingy experience reward while guessing high would hand out the
        // maximum for every trade a mod adds.
        return 1;
    }

    private static VillagerRegistry.VillagerCareer careerOf(EntityVillager villager) {
        try {
            VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
            if (profession == null) {
                return null;
            }

            // Career ids are stored one-based, with 0 meaning the villager has not been assigned
            // one yet - which happens before its trade list is first built.
            int id = VillagerAccess.getCareerId(villager);
            if (id <= 0) {
                return null;
            }

            return profession.getCareer(id - 1);
        } catch (RuntimeException e) {
            // getCareer throws on an out-of-range id, which a mod reassigning professions can
            // produce. Falling back to tier one is preferable to interrupting the trade screen.
            return null;
        }
    }
}
