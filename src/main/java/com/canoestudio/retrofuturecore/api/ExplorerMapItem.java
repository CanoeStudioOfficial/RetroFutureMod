package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.camps.ItemExplorerMap;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturegamedrops.camps.ItemExplorerMap}: register custom explorermap items and test them with {@link #isExplorerMap}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class ExplorerMapItem {

    private static final Map<ResourceLocation, ItemExplorerMap> CUSTOM = new LinkedHashMap<ResourceLocation, ItemExplorerMap>();

    ExplorerMapItem() {
    }

    /** Registers a custom ExplorerMap item. */
    public static ItemExplorerMap register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A ExplorerMap item is already registered under the name " + id);
            }
            ItemExplorerMap item = new ItemExplorerMap();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom ExplorerMap item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemExplorerMap> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemExplorerMap>(CUSTOM));
        }
    }

    /** @return true for any ExplorerMap item of this kind */
    public static boolean isExplorerMap(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemExplorerMap;
    }
}
