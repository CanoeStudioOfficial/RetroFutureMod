package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;
import com.canoestudio.retrofuturevillageandpillage.trade.Gossip;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

public final class ConvertedVillagers {

    private static final String INFERNAL_DONE = "InfernalMobsInitialized";
    private static final String INFERNAL_MODIFIERS = "InfernalMobsMod";
    private static final String SCALING_HEALTH_DONE = "scalinghealth:difficulty";

    private static final String BERIAN_CHECKED = "BerianCheck";
    private static final String[] BERIANS = {"Sussyberian", "Mentalberian"};

    private static final String CURED = "Cured";

    private static boolean reflected;
    @Nullable private static Method championshipOf;
    @Nullable private static Method championRank;
    @Nullable private static Method setChampionRank;
    @Nullable private static Method emptyRank;
    @Nullable private static Method infernalIsRare;
    @Nullable private static Method infernalRemove;

    public static void keepOrdinary(EntityLiving entity) {
        if (!ModConfig.compat.convertedStayOrdinary || entity.world.isRemote) {
            return;
        }

        NBTTagCompound data = entity.getEntityData();
        data.setBoolean(INFERNAL_DONE, true);
        if (data.getShort(SCALING_HEALTH_DONE) == 0) {
            data.setShort(SCALING_HEALTH_DONE, (short) 1);
        }
        noChampion(entity);

        if (entity instanceof EntityVillager) {
            VillagerTradeData.root((EntityVillager) entity).setBoolean(CURED, true);
            notBerian((EntityVillager) entity);
        }
    }

    public static void notBerian(EntityVillager villager) {
        NBTTagCompound data = villager.getEntityData();
        data.setBoolean(BERIAN_CHECKED, true);
        for (String berian : BERIANS) {
            data.removeTag(berian);
            if (berian.equals(villager.getCustomNameTag())) {
                villager.setCustomNameTag("");
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onVillagerJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !ModConfig.compat.convertedStayOrdinary
                || !(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();
        if (!isBerian(villager)) {
            return;
        }

        if (VillagerTradeData.root(villager).getBoolean(CURED) || Gossip.wasCured(villager)
                || VillagerTradeData.getXp(villager) > 0) {
            notBerian(villager);
            RetroFutureVillageAndPillage.LOGGER.info("Turned a cured berian at {} back into an ordinary villager.",
                    villager.getPosition());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void afterJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !ModConfig.compat.convertedStayOrdinary
                || !(event.getEntity() instanceof EntityLivingBase)) {
            return;
        }

        EntityLivingBase entity = (EntityLivingBase) event.getEntity();
        if (!entity.getEntityData().getBoolean(INFERNAL_DONE) || !isConverted(entity)) {
            return;
        }

        reflect();
        if (infernalIsRare == null || infernalRemove == null) {
            return;
        }
        try {
            if ((Boolean) infernalIsRare.invoke(null, entity)) {
                infernalRemove.invoke(null, entity);
                entity.getEntityData().removeTag(INFERNAL_MODIFIERS);
            }
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.debug("Could not take an Infernal Mobs elite back apart.", e);
        }
    }

    private static boolean isConverted(EntityLivingBase entity) {
        if (entity instanceof EntityVillager) {
            return VillagerTradeData.root((EntityVillager) entity).getBoolean(CURED);
        }
        return com.canoestudio.retrofuturevillageandpillage.trade.Zombification.isCarrying(entity);
    }

    private static boolean isBerian(EntityVillager villager) {
        NBTTagCompound data = villager.getEntityData();
        for (String berian : BERIANS) {
            if (data.getBoolean(berian)) {
                return true;
            }
        }
        return false;
    }

    private static void noChampion(EntityLiving entity) {
        reflect();
        if (championshipOf == null || championRank == null || setChampionRank == null || emptyRank == null) {
            return;
        }
        try {
            Object championship = championshipOf.invoke(null, entity);
            if (championship != null && championRank.invoke(championship) == null) {
                setChampionRank.invoke(championship, emptyRank.invoke(null));
            }
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.debug("Could not keep a converted villager from becoming a Champion.", e);
        }
    }

    private static synchronized void reflect() {
        if (reflected) {
            return;
        }
        reflected = true;

        try {
            Class<?> capability = Class.forName("c4.champions.common.capability.CapabilityChampionship");
            Class<?> championship = Class.forName("c4.champions.common.capability.IChampionship");
            Class<?> rank = Class.forName("c4.champions.common.rank.Rank");
            Class<?> ranks = Class.forName("c4.champions.common.rank.RankManager");
            championshipOf = capability.getMethod("getChampionship", EntityLiving.class);
            championRank = championship.getMethod("getRank");
            setChampionRank = championship.getMethod("setRank", rank);
            emptyRank = ranks.getMethod("getEmptyRank");
        } catch (ClassNotFoundException e) {
            // Champions is not installed.
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Champions is installed but could not be read; converted villagers may "
                    + "still become Champions.", e);
            championshipOf = null;
        }

        try {
            Class<?> core = Class.forName("atomicstryker.infernalmobs.common.InfernalMobsCore");
            infernalIsRare = core.getMethod("getIsRareEntity", EntityLivingBase.class);
            infernalRemove = core.getMethod("removeEntFromElites", EntityLivingBase.class);
        } catch (ClassNotFoundException e) {
            // Infernal Mobs is not installed.
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Infernal Mobs is installed but could not be read; without RLTweaker, "
                    + "converted villagers may still become elites.", e);
            infernalIsRare = null;
        }
    }

}
