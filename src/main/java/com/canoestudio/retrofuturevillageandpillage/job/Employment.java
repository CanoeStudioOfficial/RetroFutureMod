package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import javax.annotation.Nullable;
import java.util.List;

public final class Employment {

    private static final String ROOT = "retrofuturevillageandpillage";
    private static final String SEEN = "EmploymentChecked";

    private static final String REAL_NITWIT = "Nitwit";

    private static final int TAG_COMPOUND = 10;

    private static final ResourceLocation NITWIT = new ResourceLocation("minecraft:nitwit");

    private Employment() {
    }

    private static NBTTagCompound root(EntityVillager villager) {
        return VillagerTradeData.root(villager);
    }

    public static boolean isUnemployed(EntityVillager villager) {
        if (isNitwit(villager)) {
            return false;
        }

        return VillagerAccess.getCareerId(villager) <= 0 || hasNitwitProfession(villager);
    }

    public static boolean isNitwit(EntityVillager villager) {
        return root(villager).getBoolean(REAL_NITWIT);
    }

    private static boolean hasNitwitProfession(EntityVillager villager) {
        VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
        return profession != null && NITWIT.equals(profession.getRegistryName());
    }

    public static void initialise(EntityVillager villager) {
        if (!ModConfig.jobs.professionsFromWorkstations) {
            return;
        }

        NBTTagCompound tag = root(villager);
        if (tag.getBoolean(SEEN)) {
            return;
        }
        tag.setBoolean(SEEN, true);

        // A grown villager that arrived as a nitwit stays one. Villages are built with a few nitwits
        // among the unemployed, and 1.12.2's village generation rolls nitwit as one of its
        // professions, so keeping the roll is where a village's nitwits come from - and from curing
        // a zombie villager that was one.
        //
        // Never for a child: babies are always born unemployed, and 1.12.2 rolls its newborns a
        // random profession that has to be undone, not honoured. Nor for a villager a player made
        // from an egg or a bare /summon, which is always unemployed - see SpawnSource.
        if (!villager.isChild() && hasNitwitProfession(villager) && !SpawnSource.isPlayerMade(villager)) {
            becomeNitwit(villager);
            return;
        }

        // Anything already earned means this villager predates the mod and keeps what it has.
        if (VillagerTradeData.getXp(villager) > 0 || VillagerAccess.getBuyingList(villager) != null) {
            return;
        }

        if (!canRegainJob(villager)) {
            return;
        }

        unassign(villager);
    }

    private static boolean canRegainJob(EntityVillager villager) {
        return JobSiteRegistry.hasSite(villager);
    }

    public static boolean assign(EntityVillager villager, String career) {
        return assign(villager, career, true);
    }

    public static boolean assign(EntityVillager villager, String career, boolean announce) {
        VillagerRegistry.VillagerProfession profession = professionFor(career);
        if (profession == null) {
            return false;
        }

        int careerId = careerIdFor(profession, career);
        if (careerId < 0) {
            return false;
        }

        villager.setProfession(profession);

        // Career ids are stored one-based, with zero meaning none.
        VillagerAccess.setCareerId(villager, careerId + 1);

        // Level one, not zero, and the first tier of trades is built here rather than left to
        // vanilla. This is not tidiness - it is the only way to keep the career that was just
        // assigned. populateBuyingList only advances an existing career:
        //
        //   if (careerId != 0 && careerLevel != 0) { ++careerLevel; }
        //   else { careerId = getRandomCareer(rand) + 1; careerLevel = 1; }
        //
        // Reaching it with a career level of zero takes the second branch, which throws away the
        // career and rolls a new one from the same profession. A villager sent to a cauldron came
        // back a butcher about half the time, because butcher and leatherworker share a profession.
        // There is no value of careerLevel that both survives that test and produces tier one, so
        // tier one is built directly and vanilla is only ever asked for tier two onward.
        VillagerAccess.setCareerLevel(villager, 1);
        buildFirstTier(villager, announce);
        VillagerTradeData.setAppliedLevel(villager, 1);

        com.canoestudio.retrofuturevillageandpillage.trade.LevelSyncHandler.broadcastJobChange(villager);

        RetroFutureVillageAndPillage.LOGGER.debug("Villager took the '{}' job.", career);
        return true;
    }

    private static void buildFirstTier(EntityVillager villager, boolean announce) {
        // From whichever table new trades come from - see TradeTables.
        MerchantRecipeList list = com.canoestudio.retrofuturevillageandpillage.trade.TradeTables.buildFirstTier(villager);

        VillagerAccess.setBuyingList(villager, list);

        // The moment a reroll produces its answer: a fresh set of trades, rolled just now.
        if (announce) {
            com.canoestudio.retrofuturevillageandpillage.trade.BookAnnouncer.announce(villager, list, 0);
        }
    }

    private static void becomeNitwit(EntityVillager villager) {
        root(villager).setBoolean(REAL_NITWIT, true);

        if (VillagerAccess.getCareerId(villager) <= 0) {
            VillagerAccess.setCareerId(villager, 1);
        }
        VillagerAccess.setCareerLevel(villager, 1);
        VillagerTradeData.setAppliedLevel(villager, 1);

        com.canoestudio.retrofuturevillageandpillage.trade.LevelSyncHandler.broadcastJobChange(villager);
    }

    public static void keepChildUnemployed(EntityVillager villager) {
        if (!ModConfig.jobs.professionsFromWorkstations) {
            return;
        }

        root(villager).setBoolean(SEEN, true);

        if (isNitwit(villager)) {
            return;
        }

        if (isUnemployed(villager) && VillagerAccess.getCareerId(villager) <= 0) {
            return;
        }

        unassign(villager);
    }

    public static void unassign(EntityVillager villager) {
        VillagerRegistry.VillagerProfession nitwit = ForgeRegistries.VILLAGER_PROFESSIONS.getValue(NITWIT);
        if (nitwit == null) {
            return;
        }

        villager.setProfession(nitwit);
        root(villager).removeTag(REAL_NITWIT);
        VillagerAccess.setCareerId(villager, 0);
        VillagerAccess.setCareerLevel(villager, 0);
        VillagerAccess.clearBuyingList(villager);
        VillagerTradeData.setAppliedLevel(villager, 1);

        com.canoestudio.retrofuturevillageandpillage.trade.LevelSyncHandler.broadcastJobChange(villager);
    }

    public static boolean shouldLoseJob(EntityVillager villager) {
        // A nitwit has no job to lose.
        if (!ModConfig.jobs.professionsFromWorkstations || isUnemployed(villager) || isNitwit(villager)) {
            return false;
        }

        if (VillagerTradeData.getXp(villager) > 0) {
            return false;
        }

        // Gave up an old save's shared workstation; keeps the job until it claims another.
        if (JobSite.keepsJobFromSharedSite(villager)) {
            return false;
        }

        // Another mod's career, which no workstation could give back; see canRegainJob.
        if (!canRegainJob(villager)) {
            return false;
        }

        return VillagerTradeData.getAppliedLevel(villager) <= 1;
    }

    @Nullable
    private static VillagerRegistry.VillagerProfession professionFor(String career) {
        for (VillagerRegistry.VillagerProfession profession : ForgeRegistries.VILLAGER_PROFESSIONS) {
            if (careerIdFor(profession, career) >= 0) {
                return profession;
            }
        }
        return null;
    }

    private static int careerIdFor(VillagerRegistry.VillagerProfession profession, String career) {
        List<VillagerRegistry.VillagerCareer> careers = VillagerAccess.getCareers(profession);
        for (int i = 0; i < careers.size(); i++) {
            if (careers.get(i).getName().equals(career)) {
                return i;
            }
        }
        return -1;
    }
}
