package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturethewildupdate.items.ItemDescribed;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturethewildupdate.items.ItemDescribed}: register custom described items and test them with {@link #isDescribed}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class DescribedItem {

    private static final Map<ResourceLocation, ItemDescribed> CUSTOM = new LinkedHashMap<ResourceLocation, ItemDescribed>();

    DescribedItem() {
    }

    /** Registers a custom Described item. */
    public static ItemDescribed register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Described item is already registered under the name " + id);
            }
            ItemDescribed item = new ItemDescribed();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Described item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemDescribed> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemDescribed>(CUSTOM));
        }
    }

    /** @return true for any Described item of this kind */
    public static boolean isDescribed(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemDescribed;
    }
}
