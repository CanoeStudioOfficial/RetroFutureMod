package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.flora.ItemSuspiciousStew;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturevillageandpillage.flora.ItemSuspiciousStew}: register custom suspiciousstew items and test them with {@link #isSuspiciousStew}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SuspiciousStewItem {

    private static final Map<ResourceLocation, ItemSuspiciousStew> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSuspiciousStew>();

    SuspiciousStewItem() {
    }

    /** Registers a custom SuspiciousStew item. */
    public static ItemSuspiciousStew register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A SuspiciousStew item is already registered under the name " + id);
            }
            ItemSuspiciousStew item = new ItemSuspiciousStew();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom SuspiciousStew item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSuspiciousStew> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSuspiciousStew>(CUSTOM));
        }
    }

    /** @return true for any SuspiciousStew item of this kind */
    public static boolean isSuspiciousStew(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSuspiciousStew;
    }
}
