package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.coppergear.CopperGearContent;
import com.canoestudio.retrofuturetrickytrials.mounts.HorseArmor;
import com.canoestudio.retrofuturevillageandpillage.flora.ItemLeatherHorseArmor;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API for the horse armor items ({@code ItemLeatherHorseArmor}, {@code CopperGearContent.ItemCopperHorseArmor},
 * {@code HorseArmor.ItemNetheriteHorseArmor}). The models use the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}); built-in pieces stay registered by their modules.
 */
public class HorseArmorItem {

    private static final Map<ResourceLocation, Item> CUSTOM = new LinkedHashMap<ResourceLocation, Item>();

    HorseArmorItem() {
    }

    public static ItemLeatherHorseArmor registerLeather(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return register(event, id, new ItemLeatherHorseArmor(), ItemLeatherHorseArmor.class);
    }

    public static CopperGearContent.ItemCopperHorseArmor registerCopper(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return register(event, id, new CopperGearContent.ItemCopperHorseArmor(), CopperGearContent.ItemCopperHorseArmor.class);
    }

    public static HorseArmor.ItemNetheriteHorseArmor registerNetherite(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return register(event, id, new HorseArmor.ItemNetheriteHorseArmor(), HorseArmor.ItemNetheriteHorseArmor.class);
    }

    private static <T extends Item> T register(RegistryEvent.Register<Item> event, ResourceLocation id, T item, Class<T> type) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A horse armor item is already registered under the name " + id);
            }
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom horse armor item registered through this API, by registry name, unmodifiable */
    public static Map<ResourceLocation, Item> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, Item>(CUSTOM));
        }
    }

    /** @return true for any leather, copper or netherite horse armor item */
    public static boolean isHorseArmor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof ItemLeatherHorseArmor
                || item instanceof CopperGearContent.ItemCopperHorseArmor
                || item instanceof HorseArmor.ItemNetheriteHorseArmor;
    }
}
