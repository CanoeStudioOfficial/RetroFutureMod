package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.restock.WorkSounds;
import com.canoestudio.retrofuturevillageandpillage.trade.TradeTables;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import java.lang.reflect.Method;

public final class TradeStagesCompat {

    public static final String MOD_ID = "tradestages";

    private static final String WRAPPER = "tradestages.mixinwrapper.IMerchantRecipeWrapper";

    private static boolean resolved;
    private static Class<?> wrapper;
    private static Method getLevel;
    private static Method setLevel;
    private static Method setCareer;
    private static Method setProfession;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getWorld().isRemote && event.getTarget() instanceof EntityVillager) {
            label((EntityVillager) event.getTarget());
        }
    }

    public static void label(EntityVillager villager) {
        if (!available()) {
            return;
        }

        MerchantRecipeList list = VillagerAccess.getBuyingList(villager);
        if (list == null || list.isEmpty()) {
            return;
        }

        VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
        VillagerRegistry.VillagerCareer career = WorkSounds.careerOf(villager);
        String professionName = profession == null || profession.getRegistryName() == null
                ? "minecraft:villager" : profession.getRegistryName().toString();
        String careerName = career == null ? "unknown" : career.getName();

        try {
            for (int i = 0; i < list.size(); i++) {
                MerchantRecipe recipe = list.get(i);
                if (!wrapper.isInstance(recipe)) {
                    continue;
                }

                setProfession.invoke(recipe, professionName);
                setCareer.invoke(recipe, careerName);

                // This mod's record of where each level ends. A list vanilla built has no record,
                // and TradeStages Legacy labeled those itself, so their levels are left alone.
                int tier = TradeTables.tierOf(villager, i);
                if (tier > 0) {
                    setLevel.invoke(recipe, tier);
                } else if ((Integer) getLevel.invoke(recipe) <= 0) {
                    setLevel.invoke(recipe, Math.max(1, VillagerAccess.getCareerLevel(villager)));
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not label trades for TradeStages Legacy; its career and level"
                    + " rules will not match this villager's trades.", e);
            wrapper = null;
        }
    }

    private static boolean available() {
        if (!resolved) {
            resolved = true;

            if (Loader.isModLoaded(MOD_ID)) {
                try {
                    wrapper = Class.forName(WRAPPER);
                    getLevel = wrapper.getMethod("tsl$getTradeLevel");
                    setLevel = wrapper.getMethod("tsl$setTradeLevel", int.class);
                    setCareer = wrapper.getMethod("tsl$setCareer", String.class);
                    setProfession = wrapper.getMethod("tsl$setProfession", String.class);
                    RetroFutureVillageAndPillage.LOGGER.info("TradeStages Legacy found: labeling this mod's trades for its rules.");
                } catch (ReflectiveOperationException e) {
                    RetroFutureVillageAndPillage.LOGGER.warn("TradeStages Legacy is installed but its trade labels"
                            + " could not be found; its career and level rules will not see this mod's trades.");
                    wrapper = null;
                }
            }
        }

        return wrapper != null;
    }
}
