package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.VillageNamesCompat;

import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Village Names' villager looks in this mod's skin: its skin tones, its clothes for biomes 1.14 has none for (forest,
 * ocean, mountains, mushroom, magical, grove, Nether, End) and its outfits for other mods' jobs.
 *
 * <p>Village Names draws a villager as a bare body in its skin tone with three layers over it. This mod's skin
 * ({@link LayerVillagerSkin}) is one whole texture on the same model, so it covered the body, tone and all. Now the
 * parts go into that texture, and Village Names' three layers rest while this mod's skin is drawn; with
 * {@code display.useModernVillagerSkins} off they are back and Village Names draws alone.
 *
 * <p>Its settings count: without its modern skins nothing here applies, without its skin tones the body is 1.14's.
 * In the biomes both have clothes for, 1.14's are drawn.
 */
@SideOnly(Side.CLIENT)
final class VillageNamesSkins {

    private static final String TEXTURES = "textures/entity/villager/";
    /** By Village Names' skin tone + 4. */
    private static final String[] TONES = {"d4", "d3", "d2", "d1", "m0", "l1", "l2", "l3"};
    /** By Village Names' biome type; null for plains, its word for any other biome too: this mod's own answer stays. */
    private static final String[] TYPES = {null, "magical", "highland", "forest", "aquatic", "jungle", "swamp", "taiga",
            "desert", "savanna", "mushroom", "snow", "end", "nether", "grove"};
    /** Those 1.14 has clothes for. */
    private static final java.util.Set<String> MODERN = new java.util.HashSet<String>(java.util.Arrays.asList(
            "jungle", "swamp", "taiga", "desert", "savanna", "snow"));

    private static boolean looked;
    @Nullable
    private static Capability<?> skin;
    private static Method tone;
    private static Method biomeType;
    private static Method career;
    private static Field modernSkins;
    private static Field skinTones;
    private static Field careerIds;
    private static Field careerAssets;

    @Nullable
    private static Field layerField;
    /** Village Names' own layers while they rest. */
    private static final List<LayerRenderer<?>> RESTING = new ArrayList<LayerRenderer<?>>();

    private VillageNamesSkins() {
    }

    /** @return whether Village Names is installed and draws its modern villagers */
    static boolean active() {
        if (!looked) {
            looked = true;
            if (ModIds.loaded(VillageNamesCompat.MOD_ID)) {
                find();
            }
        }
        return skin != null && on(modernSkins);
    }

    private static void find() {
        try {
            Capability<?> found = (Capability<?>) Class.forName("astrotibs.villagenames.capabilities.ModularSkinProvider").getField("MODULAR_SKIN").get(null);
            Class<?> data = Class.forName("astrotibs.villagenames.capabilities.IModularSkin");
            tone = data.getMethod("getSkinTone");
            biomeType = data.getMethod("getBiomeType");
            career = data.getMethod("getCareer");
            Class<?> config = Class.forName("astrotibs.villagenames.config.GeneralConfig");
            modernSkins = config.getField("modernVillagerSkins");
            skinTones = config.getField("villagerSkinTones");
            careerIds = config.getField("profession_concat_career_a");
            careerAssets = config.getField("careerAsset_a");
            skin = found;
            RetroFutureVillageAndPillage.LOGGER.info("Village Names found: villagers get its skin tones, biome clothes and job outfits.");
        } catch (ReflectiveOperationException | ClassCastException | LinkageError e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Village Names' villager looks could not be read; villagers keep 1.14's: {}", e.toString());
        }
    }

    private static boolean on(Field setting) {
        try {
            return setting.getBoolean(null);
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    /** What the server told Village Names' client of this villager, or {@code none} before that. */
    private static int read(EntityVillager villager, Method what, int none) {
        Object data = villager.getCapability(skin, null);
        if (data == null) {
            return none;
        }
        try {
            return (Integer) what.invoke(data);
        } catch (ReflectiveOperationException e) {
            return none;
        }
    }

    private static ResourceLocation texture(String path) {
        return new ResourceLocation(VillageNamesCompat.MOD_ID, TEXTURES + path + ".png");
    }

    /** @return the villager's body in its skin tone, or null for 1.14's */
    @Nullable
    static ResourceLocation body(EntityVillager villager) {
        if (!active()) {
            return null;
        }
        if (villager.hasCustomName()) {
            // Its author's own look, for a villager of that name.
            String name = villager.getCustomNameTag().toLowerCase(Locale.ROOT).trim();
            if (name.equals("tibs") || name.equals("astrotibs") || name.startsWith("tibs (") || name.startsWith("astrotibs (")) {
                return texture("skintone/t_v");
            }
        }
        if (!on(skinTones)) {
            return null;
        }
        int t = read(villager, tone, 0) + 4;
        return texture("skintone/" + TONES[t < 0 || t >= TONES.length ? 4 : t]);
    }

    /** @return the clothes for the biome Village Names says it is from, or null for this mod's answer */
    @Nullable
    static ResourceLocation type(EntityVillager villager) {
        if (!active()) {
            return null;
        }
        int t = read(villager, biomeType, 0);
        String type = t < 0 || t >= TYPES.length ? null : TYPES[t];
        return type == null ? null : MODERN.contains(type) ? VillagerSkin.type(type) : texture("type/" + type);
    }

    /** @return its outfit for another mod's job, or null for none (and for 1.12.2's jobs, which wear 1.14's) */
    @Nullable
    static ResourceLocation outfit(EntityVillager villager) {
        if (!active()) {
            return null;
        }
        VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
        if (profession == null || profession.getRegistryName() == null || VillagerSkin.isVanilla(profession)) {
            return null;
        }
        try {
            // Its lists: profession and career number in one word, -99 for every career; beside it the texture's name.
            List<?> ids = (List<?>) careerIds.get(null);
            List<?> assets = (List<?>) careerAssets.get(null);
            String id = profession.getRegistryName().toString();
            int at = Math.max(ids.indexOf(id + -99), ids.indexOf(id + read(villager, career, 0)));
            return at < 0 || at >= assets.size() ? null : texture("profession/" + assets.get(at));
        } catch (IllegalAccessException | ClassCastException e) {
            return null;
        }
    }

    /** @return whether the model draws 1.14's hat itself */
    static boolean drawsHat(net.minecraft.client.model.ModelBase model) {
        return skin != null && model.getClass().getName().startsWith("astrotibs.villagenames.");
    }

    /** Takes Village Names' layers off the renderer while this mod's skin has them in it, and puts them back after. */
    @SuppressWarnings("unchecked")
    static void restLayers(RenderLivingBase<?> renderer) {
        boolean rest = ModConfig.display.useModernVillagerSkins && active();
        if (rest != RESTING.isEmpty() || !renderer.getClass().getName().startsWith("astrotibs.villagenames.")) {
            return;
        }
        try {
            if (layerField == null) {
                layerField = ReflectionHelper.findField(RenderLivingBase.class, "layerRenderers", "field_177097_h");
            }
            List<LayerRenderer<?>> layers = (List<LayerRenderer<?>>) layerField.get(renderer);
            if (rest) {
                for (LayerRenderer<?> layer : layers) {
                    if (layer.getClass().getName().startsWith("astrotibs.villagenames.")) {
                        RESTING.add(layer);
                    }
                }
                layers.removeAll(RESTING);
            } else {
                layers.addAll(0, RESTING);
                RESTING.clear();
            }
        } catch (IllegalAccessException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Village Names' layers stay as they are: {}", e.toString());
        }
    }
}
