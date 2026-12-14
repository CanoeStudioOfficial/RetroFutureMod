package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

@SideOnly(Side.CLIENT)
public final class VanillaSkinSuppressor {

    private static final ResourceLocation BLANK =
            new ResourceLocation("retrofuturevillageandpillage", "blank_villager_skin");

    private static boolean applied;

    private static final java.util.Map<VillagerRegistry.VillagerProfession, ResourceLocation> ORIGINALS =
            new java.util.HashMap<VillagerRegistry.VillagerProfession, ResourceLocation>();

    private VanillaSkinSuppressor() {
    }

    public static void apply() {
        if (applied || !ModConfig.display.useModernVillagerSkins) {
            return;
        }
        applied = true;

        try {
            registerBlankTexture();

            Field texture = ReflectionHelper.findField(
                    VillagerRegistry.VillagerProfession.class, "texture", "texture");
            unfinalise(texture);

            textureField = texture;
            int count = 0;
            for (VillagerRegistry.VillagerProfession profession : ForgeRegistries.VILLAGER_PROFESSIONS) {
                ORIGINALS.put(profession, profession.getSkin());
                if (!VillagerSkin.isVanilla(profession)) {
                    // Another mod's: blanked only while the renderer this mod draws on is drawing it.
                    continue;
                }

                texture.set(profession, BLANK);
                count++;
            }

            RetroFutureVillageAndPillage.LOGGER.info("Suppressed the vanilla texture on {} villager professions.", count);
        } catch (Exception e) {
            // Not fatal. The composed skin still renders on top; the old texture is simply still
            // underneath it, which is how this looked before and is far better than no villagers.
            RetroFutureVillageAndPillage.LOGGER.error(
                    "Could not suppress the vanilla villager textures. The 1.14 skins will still be "
                            + "drawn, but over the old ones rather than instead of them.", e);
        }
    }

    private static Field textureField;

    @javax.annotation.Nullable
    private static VillagerRegistry.VillagerProfession blanked;

    public static void blankWhileDrawing(@javax.annotation.Nullable VillagerRegistry.VillagerProfession profession) {
        restore();
        if (textureField == null || profession == null || VillagerSkin.isVanilla(profession)
                || !ORIGINALS.containsKey(profession)) {
            return;
        }
        try {
            textureField.set(profession, BLANK);
            blanked = profession;
        } catch (Exception e) {
            // Left as it was: the mod's own texture shows, as before.
        }
    }

    public static void restore() {
        if (blanked == null) {
            return;
        }
        try {
            textureField.set(blanked, ORIGINALS.get(blanked));
        } catch (Exception ignored) {
            // The field was writable a moment ago; nothing more to do.
        }
        blanked = null;
    }

    @javax.annotation.Nullable
    public static ResourceLocation original(@javax.annotation.Nullable VillagerRegistry.VillagerProfession profession) {
        return profession == null ? null : ORIGINALS.get(profession);
    }

    private static void registerBlankTexture() {
        BufferedImage blank = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        blank.setRGB(0, 0, 0x00000000);
        Minecraft.getMinecraft().getTextureManager().loadTexture(BLANK, new DynamicTexture(blank));
    }

    private static void unfinalise(Field field) throws Exception {
        field.setAccessible(true);
        Field modifiers = Field.class.getDeclaredField("modifiers");
        modifiers.setAccessible(true);
        modifiers.setInt(field, field.getModifiers() & ~Modifier.FINAL);
    }
}
