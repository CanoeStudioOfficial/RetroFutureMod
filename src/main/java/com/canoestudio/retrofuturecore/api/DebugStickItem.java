package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturecore.item.ItemDebugStick;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturecore.item.ItemDebugStick}: register custom debugstick items and test them with {@link #isDebugStick}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class DebugStickItem {

    private static final Map<ResourceLocation, ItemDebugStick> CUSTOM = new LinkedHashMap<ResourceLocation, ItemDebugStick>();

    DebugStickItem() {
    }

    /** Registers a custom DebugStick item. */
    public static ItemDebugStick register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A DebugStick item is already registered under the name " + id);
            }
            ItemDebugStick item = new ItemDebugStick();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom DebugStick item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemDebugStick> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemDebugStick>(CUSTOM));
        }
    }

    /** @return true for any DebugStick item of this kind */
    public static boolean isDebugStick(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemDebugStick;
    }
}
