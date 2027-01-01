package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.sulfurcube.ItemSulfurCubeBucket;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturegamedrops.sulfurcube.ItemSulfurCubeBucket}: register custom sulfurcubebucket items and test them with {@link #isSulfurCubeBucket}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SulfurCubeBucketItem {

    private static final Map<ResourceLocation, ItemSulfurCubeBucket> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSulfurCubeBucket>();

    SulfurCubeBucketItem() {
    }

    /** Registers a custom SulfurCubeBucket item. */
    public static ItemSulfurCubeBucket register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A SulfurCubeBucket item is already registered under the name " + id);
            }
            ItemSulfurCubeBucket item = new ItemSulfurCubeBucket();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom SulfurCubeBucket item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSulfurCubeBucket> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSulfurCubeBucket>(CUSTOM));
        }
    }

    /** @return true for any SulfurCubeBucket item of this kind */
    public static boolean isSulfurCubeBucket(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSulfurCubeBucket;
    }
}
