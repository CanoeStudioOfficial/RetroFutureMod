package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturelushcave.axolotl.ItemAxolotlBucket;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturelushcave.axolotl.ItemAxolotlBucket}: register custom axolotlbucket items and test them with {@link #isAxolotlBucket}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class AxolotlBucketItem {

    private static final Map<ResourceLocation, ItemAxolotlBucket> CUSTOM = new LinkedHashMap<ResourceLocation, ItemAxolotlBucket>();

    AxolotlBucketItem() {
    }

    /** Registers a custom AxolotlBucket item. */
    public static ItemAxolotlBucket register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A AxolotlBucket item is already registered under the name " + id);
            }
            ItemAxolotlBucket item = new ItemAxolotlBucket();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom AxolotlBucket item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemAxolotlBucket> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemAxolotlBucket>(CUSTOM));
        }
    }

    /** @return true for any AxolotlBucket item of this kind */
    public static boolean isAxolotlBucket(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemAxolotlBucket;
    }
}
