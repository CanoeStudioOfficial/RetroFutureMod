package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;

public final class VillagerAccess {

    @Nullable
    private static Field buyingList;

    @Nullable
    private static Field timeUntilReset;

    @Nullable
    private static Field careerLevel;

    @Nullable
    private static Field careerId;

    @Nullable
    private static Field needsInitilization;

    @Nullable
    private static java.lang.reflect.Method populateBuyingList;

    @Nullable
    private static Field careersField;

    private static boolean initialised;

    private static boolean available;

    private VillagerAccess() {
    }

    public static void init() {
        if (initialised) {
            return;
        }
        initialised = true;

        buyingList = find(EntityVillager.class, "buyingList", "field_70963_i");
        timeUntilReset = find(EntityVillager.class, "timeUntilReset", "field_70961_j");
        careerLevel = find(EntityVillager.class, "careerLevel", "field_175562_bw");
        careerId = find(EntityVillager.class, "careerId", "field_175563_bv");
        needsInitilization = find(EntityVillager.class, "needsInitilization", "field_70959_by");
        populateBuyingList = findMethod(EntityVillager.class, "populateBuyingList", "func_175554_cu");
        careersField = find(VillagerRegistry.VillagerProfession.class, "careers", "careers");

        available = buyingList != null && timeUntilReset != null && careerLevel != null
                && careerId != null && needsInitilization != null && populateBuyingList != null;

        if (!available) {
            RetroFutureVillageAndPillage.LOGGER.error(
                    "Could not resolve EntityVillager's private trading fields. Villager Trading "
                            + "Revamp is standing down - villagers will use vanilla 1.12.2 restock "
                            + "behaviour. This usually means another coremod has rewritten "
                            + "EntityVillager.");
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    @Nullable
    private static Field find(Class<?> owner, String... names) {
        try {
            Field f = ReflectionHelper.findField(owner, names);
            f.setAccessible(true);
            return f;
        } catch (ReflectionHelper.UnableToFindFieldException e) {
            RetroFutureVillageAndPillage.LOGGER.error("Unable to find field {} on {}", names[0], owner.getName(), e);
            return null;
        }
    }

    @Nullable
    public static MerchantRecipeList getBuyingList(EntityVillager villager) {
        if (buyingList == null) {
            return null;
        }
        try {
            return (MerchantRecipeList) buyingList.get(villager);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    public static boolean isVanillaResetPending(EntityVillager villager) {
        if (timeUntilReset == null) {
            return false;
        }
        try {
            return timeUntilReset.getInt(villager) > 0;
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    @Nullable
    private static java.lang.reflect.Method findMethod(Class<?> owner, String... names) {
        try {
            java.lang.reflect.Method m = ReflectionHelper.findMethod(owner, names[0], names[1]);
            m.setAccessible(true);
            return m;
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.error("Unable to find method {} on {}", names[0], owner.getName(), e);
            return null;
        }
    }

    public static boolean clearPendingTierUnlock(EntityVillager villager) {
        if (needsInitilization == null) {
            return false;
        }
        try {
            if (!needsInitilization.getBoolean(villager)) {
                return false;
            }
            needsInitilization.setBoolean(villager, false);
            return true;
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    public static void cancelPendingReset(EntityVillager villager) {
        clearPendingTierUnlock(villager);

        if (timeUntilReset == null) {
            return;
        }
        try {
            if (timeUntilReset.getInt(villager) > 0) {
                timeUntilReset.setInt(villager, 0);
            }
        } catch (IllegalAccessException e) {
            // Nothing useful to do; the reset simply runs as vanilla intended.
        }
    }

    public static void unlockTier(EntityVillager villager, int tier) {
        if (populateBuyingList == null || careerLevel == null) {
            return;
        }
        try {
            careerLevel.setInt(villager, Math.max(0, tier - 1));
            populateBuyingList.invoke(villager);
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Failed to unlock trade tier {} for a villager", tier, e);
        }
    }

    public static int getCareerId(EntityVillager villager) {
        if (careerId == null) {
            return 0;
        }
        try {
            return careerId.getInt(villager);
        } catch (IllegalAccessException e) {
            return 0;
        }
    }

    public static int getCareerLevel(EntityVillager villager) {
        if (careerLevel == null) {
            return 1;
        }
        try {
            return Math.max(1, careerLevel.getInt(villager));
        } catch (IllegalAccessException e) {
            return 1;
        }
    }

    public static void setCareerId(EntityVillager villager, int id) {
        if (careerId == null) {
            return;
        }
        try {
            careerId.setInt(villager, id);
        } catch (IllegalAccessException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not set a villager's career.", e);
        }
    }

    public static void setCareerLevel(EntityVillager villager, int level) {
        if (careerLevel == null) {
            return;
        }
        try {
            careerLevel.setInt(villager, level);
        } catch (IllegalAccessException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not set a villager's career level.", e);
        }
    }

    public static void clearBuyingList(EntityVillager villager) {
        if (buyingList == null) {
            return;
        }
        try {
            buyingList.set(villager, null);
        } catch (IllegalAccessException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not clear a villager's trades.", e);
        }
    }

    public static void setBuyingList(EntityVillager villager, MerchantRecipeList list) {
        if (buyingList == null) {
            return;
        }
        try {
            buyingList.set(villager, list);
        } catch (IllegalAccessException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not set a villager's trades.", e);
        }
    }

    @SuppressWarnings("unchecked")
    public static java.util.List<VillagerRegistry.VillagerCareer> getCareers(
            VillagerRegistry.VillagerProfession profession) {
        if (careersField == null || profession == null) {
            return java.util.Collections.emptyList();
        }
        try {
            java.util.List<VillagerRegistry.VillagerCareer> careers =
                    (java.util.List<VillagerRegistry.VillagerCareer>) careersField.get(profession);
            return careers == null ? java.util.Collections.<VillagerRegistry.VillagerCareer>emptyList() : careers;
        } catch (IllegalAccessException e) {
            return java.util.Collections.emptyList();
        }
    }

    public static boolean resetUses(MerchantRecipe recipe) {
        try {
            net.minecraft.nbt.NBTTagCompound tag = recipe.writeToTags();
            tag.setInteger("uses", 0);
            recipe.readFromTags(tag);
            return true;
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Failed to reset uses on a merchant recipe", e);
            return false;
        }
    }
}
