package com.canoestudio.retrofuturevillageandpillage.mechanics.client;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.passive.HorseArmorType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class HorseArmorClient {

    private static final String TEXTURE_NAME = "field_188586_e";
    // Not an EnumMap: leather horse armor is added to HorseArmorType after this class loads, and an EnumMap sized for
    // the four vanilla types throws on a fifth (the render error spammed on every leather-armored horse).
    private static final Map<HorseArmorType, ResourceLocation> TEXTURES = new HashMap<HorseArmorType, ResourceLocation>();
    private static boolean active;

    private HorseArmorClient() {
    }

    public static void init() {
        if (!ModConfig.mechanics.horseArmorLayer) {
            return;
        }
        try {
            for (HorseArmorType type : new HorseArmorType[] {HorseArmorType.IRON, HorseArmorType.GOLD, HorseArmorType.DIAMOND}) {
                String name = ObfuscationReflectionHelper.getPrivateValue(HorseArmorType.class, type, TEXTURE_NAME);
                if (name == null) {
                    continue;
                }
                TEXTURES.put(type, new ResourceLocation(name));
                ObfuscationReflectionHelper.setPrivateValue(HorseArmorType.class, type, null, TEXTURE_NAME);
            }
            active = true;
        } catch (RuntimeException e) {
            // Put back whatever was taken, so armor is never lost from sight.
            for (Map.Entry<HorseArmorType, ResourceLocation> e2 : TEXTURES.entrySet()) {
                ObfuscationReflectionHelper.setPrivateValue(HorseArmorType.class, e2.getKey(), e2.getValue().toString(), TEXTURE_NAME);
            }
            TEXTURES.clear();
            RetroFutureVillageAndPillage.LOGGER.warn("Horse armor stays baked into the horse's texture (1.12.2's way)", e);
        }
    }

    public static boolean active() {
        return active;
    }

    @Nullable
    public static ResourceLocation texture(ItemStack armor) {
        if (!active || armor.isEmpty()) {
            return null;
        }
        return TEXTURES.get(armor.getItem().getHorseArmorType(armor));
    }
}
