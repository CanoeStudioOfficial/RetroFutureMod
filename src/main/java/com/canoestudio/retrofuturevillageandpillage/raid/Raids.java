package com.canoestudio.retrofuturevillageandpillage.raid;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipe;
import net.minecraftforge.event.village.MerchantTradeOffersEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class Raids {

    public enum Source {
        AUTO,
        OURS,
        RAIDS_BACKPORT,
        NONE
    }

    private static final Set<String> RAIDER_NAMES = new HashSet<String>(Arrays.asList(
            "pillager", "ravager", "witch",
            "vindicator", "vindication_illager",
            "evoker", "evocation_illager",
            "illusioner", "illusion_illager"));

    private static final ResourceLocation[] HERO_EFFECTS = {
            new ResourceLocation("minecraft", "hero_of_the_village"),
            new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "hero_of_the_village"),
            new ResourceLocation(RaidsBackportRaids.MOD_ID, "hero_of_the_village")
    };


    private static RaidView view = RaidView.NONE;

    @Nullable
    private static RaidsBackportRaids raidsBackport;

    private static boolean ownRaids;

    @Nullable
    private static Potion[] heroEffects;

    @Nullable
    private static Set<String> extraRaiders;

    public static void init() {
        Source source = ModConfig.compat.raids;
        boolean installed = Loader.isModLoaded(RaidsBackportRaids.MOD_ID);

        if ((source == Source.AUTO || source == Source.RAIDS_BACKPORT) && installed) {
            raidsBackport = RaidsBackportRaids.create();
            if (raidsBackport != null) {
                view = raidsBackport;
                RetroFutureVillageAndPillage.LOGGER.info("Villagers will live through Raids Backport's raids.");
                return;
            }
        }

        // Ours whenever Raids Backport is not taking them: on its own, or asked for by name.
        if (source == Source.OURS || (source == Source.AUTO && raidsBackport == null)) {
            ownRaids = true;
            view = RaidManager.VIEW;
            RetroFutureVillageAndPillage.LOGGER.info("Raids are this mod's own.");
        }
    }

    public static boolean usingOwnRaids() {
        return ownRaids;
    }

    public static RaidView view() {
        return view;
    }

    public static boolean usingRaidsBackport() {
        return raidsBackport != null;
    }

    public static boolean isRaider(Entity entity) {
        ResourceLocation name = EntityList.getKey(entity);
        if (name == null) {
            return false;
        }

        String path = name.getPath().toLowerCase(Locale.ROOT);
        return RAIDER_NAMES.contains(path) || extras().contains(name.toString()) || view.inRaid(entity);
    }

    public static double frightRange(Entity entity) {
        ResourceLocation name = EntityList.getKey(entity);
        if (name == null) {
            return 0.0D;
        }

        String path = name.getPath();
        if ("pillager".equals(path)) {
            return 15.0D;
        }
        if ("ravager".equals(path)) {
            return 12.0D;
        }
        // Witches are raiders but do not frighten villagers in 1.14; other mods' raiders do.
        if (extras().contains(name.toString())) {
            return 10.0D;
        }
        return 0.0D;
    }

    public static int heroLevel(EntityPlayer player) {
        for (Potion effect : heroEffects()) {
            PotionEffect active = player.getActivePotionEffect(effect);
            if (active != null) {
                return active.getAmplifier();
            }
        }
        return -1;
    }

    public static int heroDiscount(EntityPlayer player, int basePrice) {
        if (!ModConfig.raids.heroDiscount) {
            return 0;
        }

        int level = heroLevel(player);
        if (level < 0) {
            return 0;
        }

        int discount = (int) Math.floor((0.3D + 0.0625D * level) * basePrice);
        return -Math.max(discount, 1);
    }

    static boolean othersGiveGiftsFor(@Nullable VillagerRegistry.VillagerCareer career) {
        return raidsBackport != null && career != null && raidsBackport.givesGiftsFor(career);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTradeOffers(MerchantTradeOffersEvent event) {
        if (raidsBackport == null || event.getList() == null
                || !ModConfig.pricing.demandPricing || !ModConfig.raids.heroDiscount) {
            return;
        }

        for (MerchantRecipe recipe : event.getList()) {
            raidsBackport.clearDiscount(recipe);
        }
    }

    private static Potion[] heroEffects() {
        if (heroEffects == null) {
            java.util.List<Potion> found = new java.util.ArrayList<Potion>();
            for (ResourceLocation name : HERO_EFFECTS) {
                Potion potion = ForgeRegistries.POTIONS.getValue(name);
                if (potion != null) {
                    found.add(potion);
                }
            }
            heroEffects = found.toArray(new Potion[0]);
        }
        return heroEffects;
    }

    private static Set<String> extras() {
        if (extraRaiders == null) {
            Set<String> names = new HashSet<String>();
            for (String name : ModConfig.raids.extraRaiders) {
                if (name != null && !name.trim().isEmpty()) {
                    names.add(new ResourceLocation(name.trim()).toString());
                }
            }
            extraRaiders = names;
        }
        return extraRaiders;
    }

    public static void reloadConfig() {
        extraRaiders = null;
    }
}
