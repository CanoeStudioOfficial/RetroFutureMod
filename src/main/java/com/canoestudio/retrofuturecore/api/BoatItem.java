package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.boat.BoatWood;
import com.canoestudio.retrofuturecore.boat.ItemWoodBoat;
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
 * API for {@code com.canoestudio.retrofuturecore.boat.ItemWoodBoat}: register custom boat items and test them with {@link #isBoat}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class BoatItem {

    private static final Map<ResourceLocation, ItemWoodBoat> CUSTOM = new LinkedHashMap<ResourceLocation, ItemWoodBoat>();

    BoatItem() {
    }

    /** Registers a custom Boat item with its constructor arguments. */
    public static ItemWoodBoat register(RegistryEvent.Register<Item> event, ResourceLocation id, BoatWood wood, boolean chest) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Boat item is already registered under the name " + id);
            }
            ItemWoodBoat item = new ItemWoodBoat(wood, chest);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Boat item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemWoodBoat> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemWoodBoat>(CUSTOM));
        }
    }

    /** @return true for any Boat item of this kind */
    public static boolean isBoat(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemWoodBoat;
    }
}
