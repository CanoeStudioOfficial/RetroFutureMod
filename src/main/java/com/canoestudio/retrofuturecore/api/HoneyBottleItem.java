package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturebuzzybees.honey.ItemHoneyBottle;
import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturebuzzybees.honey.ItemHoneyBottle}: register custom honeybottle items and test them with {@link #isHoneyBottle}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class HoneyBottleItem {

    private static final Map<ResourceLocation, ItemHoneyBottle> CUSTOM = new LinkedHashMap<ResourceLocation, ItemHoneyBottle>();

    HoneyBottleItem() {
    }

    /** Registers a custom HoneyBottle item. */
    public static ItemHoneyBottle register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A HoneyBottle item is already registered under the name " + id);
            }
            ItemHoneyBottle item = new ItemHoneyBottle();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom HoneyBottle item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemHoneyBottle> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemHoneyBottle>(CUSTOM));
        }
    }

    /** @return true for any HoneyBottle item of this kind */
    public static boolean isHoneyBottle(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemHoneyBottle;
    }
}
