package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.building.ItemWoodSign;
import com.canoestudio.retrofuturevillageandpillage.building.SignWood;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturevillageandpillage.building.ItemWoodSign}: register custom sign items and test them with {@link #isSign}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SignItem {

    private static final Map<ResourceLocation, ItemWoodSign> CUSTOM = new LinkedHashMap<ResourceLocation, ItemWoodSign>();

    SignItem() {
    }

    /** Registers a custom Sign item with its constructor arguments. */
    public static ItemWoodSign register(RegistryEvent.Register<Item> event, ResourceLocation id, SignWood wood) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Sign item is already registered under the name " + id);
            }
            ItemWoodSign item = new ItemWoodSign(wood);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Sign item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemWoodSign> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemWoodSign>(CUSTOM));
        }
    }

    /** @return true for any Sign item of this kind */
    public static boolean isSign(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemWoodSign;
    }
}
