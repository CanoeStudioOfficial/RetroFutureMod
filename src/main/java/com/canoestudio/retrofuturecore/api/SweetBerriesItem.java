package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.fox.ItemSweetBerries;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturevillageandpillage.fox.ItemSweetBerries}: register custom sweetberries items and test them with {@link #isSweetBerries}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SweetBerriesItem {

    private static final Map<ResourceLocation, ItemSweetBerries> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSweetBerries>();

    SweetBerriesItem() {
    }

    /** Registers a custom SweetBerries item. */
    public static ItemSweetBerries register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A SweetBerries item is already registered under the name " + id);
            }
            ItemSweetBerries item = new ItemSweetBerries();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom SweetBerries item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSweetBerries> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSweetBerries>(CUSTOM));
        }
    }

    /** @return true for any SweetBerries item of this kind */
    public static boolean isSweetBerries(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSweetBerries;
    }
}
