package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturethewildupdate.frog.ItemTadpoleBucket;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturethewildupdate.frog.ItemTadpoleBucket}: register custom tadpolebucket items and test them with {@link #isTadpoleBucket}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class TadpoleBucketItem {

    private static final Map<ResourceLocation, ItemTadpoleBucket> CUSTOM = new LinkedHashMap<ResourceLocation, ItemTadpoleBucket>();

    TadpoleBucketItem() {
    }

    /** Registers a custom TadpoleBucket item. */
    public static ItemTadpoleBucket register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A TadpoleBucket item is already registered under the name " + id);
            }
            ItemTadpoleBucket item = new ItemTadpoleBucket();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom TadpoleBucket item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemTadpoleBucket> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemTadpoleBucket>(CUSTOM));
        }
    }

    /** @return true for any TadpoleBucket item of this kind */
    public static boolean isTadpoleBucket(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemTadpoleBucket;
    }
}
