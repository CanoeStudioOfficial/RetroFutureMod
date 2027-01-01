package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.illager.ItemPillagerCrossbow;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturevillageandpillage.illager.ItemPillagerCrossbow}: register custom pillagercrossbow items and test them with {@link #isPillagerCrossbow}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class PillagerCrossbowItem {

    private static final Map<ResourceLocation, ItemPillagerCrossbow> CUSTOM = new LinkedHashMap<ResourceLocation, ItemPillagerCrossbow>();

    PillagerCrossbowItem() {
    }

    /** Registers a custom PillagerCrossbow item. */
    public static ItemPillagerCrossbow register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A PillagerCrossbow item is already registered under the name " + id);
            }
            ItemPillagerCrossbow item = new ItemPillagerCrossbow();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom PillagerCrossbow item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemPillagerCrossbow> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemPillagerCrossbow>(CUSTOM));
        }
    }

    /** @return true for any PillagerCrossbow item of this kind */
    public static boolean isPillagerCrossbow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemPillagerCrossbow;
    }
}
