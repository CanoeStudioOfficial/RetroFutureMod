package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.decor.ItemPattern;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.BannerPattern;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturetrickytrials.decor.ItemPattern}: register custom pattern items and test them with {@link #isPattern}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class PatternItem {

    private static final Map<ResourceLocation, ItemPattern> CUSTOM = new LinkedHashMap<ResourceLocation, ItemPattern>();

    PatternItem() {
    }

    /** Registers a custom Pattern item with its constructor arguments. */
    public static ItemPattern register(RegistryEvent.Register<Item> event, ResourceLocation id, BannerPattern pattern, boolean description, EnumRarity rarity) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Pattern item is already registered under the name " + id);
            }
            ItemPattern item = new ItemPattern(pattern, description, rarity);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Pattern item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemPattern> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemPattern>(CUSTOM));
        }
    }

    /** @return true for any Pattern item of this kind */
    public static boolean isPattern(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemPattern;
    }
}
