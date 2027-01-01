package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.animals.FarmVariant;
import com.canoestudio.retrofuturetrickytrials.animals.ItemColoredEgg;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturetrickytrials.animals.ItemColoredEgg}: register custom coloredegg items and test them with {@link #isColoredEgg}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class ColoredEggItem {

    private static final Map<ResourceLocation, ItemColoredEgg> CUSTOM = new LinkedHashMap<ResourceLocation, ItemColoredEgg>();

    ColoredEggItem() {
    }

    /** Registers a custom ColoredEgg item with its constructor arguments. */
    public static ItemColoredEgg register(RegistryEvent.Register<Item> event, ResourceLocation id, FarmVariant variant) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A ColoredEgg item is already registered under the name " + id);
            }
            ItemColoredEgg item = new ItemColoredEgg(variant);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom ColoredEgg item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemColoredEgg> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemColoredEgg>(CUSTOM));
        }
    }

    /** @return true for any ColoredEgg item of this kind */
    public static boolean isColoredEgg(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemColoredEgg;
    }
}
