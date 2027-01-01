package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturelushcave.lush.ItemGlowBerries;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturelushcave.lush.ItemGlowBerries}: register custom glowberries items and test them with {@link #isGlowBerries}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class GlowBerriesItem {

    private static final Map<ResourceLocation, ItemGlowBerries> CUSTOM = new LinkedHashMap<ResourceLocation, ItemGlowBerries>();

    GlowBerriesItem() {
    }

    /** Registers a custom GlowBerries item. */
    public static ItemGlowBerries register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A GlowBerries item is already registered under the name " + id);
            }
            ItemGlowBerries item = new ItemGlowBerries();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom GlowBerries item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemGlowBerries> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemGlowBerries>(CUSTOM));
        }
    }

    /** @return true for any GlowBerries item of this kind */
    public static boolean isGlowBerries(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemGlowBerries;
    }
}
