package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.softblocks.ItemCushion;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturegamedrops.softblocks.ItemCushion}: register custom cushion items and test them with {@link #isCushion}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class CushionItem {

    private static final Map<ResourceLocation, ItemCushion> CUSTOM = new LinkedHashMap<ResourceLocation, ItemCushion>();

    CushionItem() {
    }

    /** Registers a custom Cushion item. */
    public static ItemCushion register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Cushion item is already registered under the name " + id);
            }
            ItemCushion item = new ItemCushion();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Cushion item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemCushion> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemCushion>(CUSTOM));
        }
    }

    /** @return true for any Cushion item of this kind */
    public static boolean isCushion(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemCushion;
    }
}
