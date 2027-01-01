package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofutureupdateaquatic.turtle.ItemScute;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofutureupdateaquatic.turtle.ItemScute}: register custom scute items and test them with {@link #isScute}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class ScuteItem {

    private static final Map<ResourceLocation, ItemScute> CUSTOM = new LinkedHashMap<ResourceLocation, ItemScute>();

    ScuteItem() {
    }

    /** Registers a custom Scute item. */
    public static ItemScute register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Scute item is already registered under the name " + id);
            }
            ItemScute item = new ItemScute();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Scute item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemScute> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemScute>(CUSTOM));
        }
    }

    /** @return true for any Scute item of this kind */
    public static boolean isScute(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemScute;
    }
}
