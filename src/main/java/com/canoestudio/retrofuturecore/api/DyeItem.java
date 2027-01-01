package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.flora.ItemModernDye;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturevillageandpillage.flora.ItemModernDye}: register custom dye items and test them with {@link #isDye}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class DyeItem {

    private static final Map<ResourceLocation, ItemModernDye> CUSTOM = new LinkedHashMap<ResourceLocation, ItemModernDye>();

    DyeItem() {
    }

    /** Registers a custom Dye item with its constructor arguments. */
    public static ItemModernDye register(RegistryEvent.Register<Item> event, ResourceLocation id, EnumDyeColor color) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Dye item is already registered under the name " + id);
            }
            ItemModernDye item = new ItemModernDye(color);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Dye item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemModernDye> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemModernDye>(CUSTOM));
        }
    }

    /** @return true for any Dye item of this kind */
    public static boolean isDye(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemModernDye;
    }
}
