package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturenetherupdate.piglin.PiglinContent.ItemSnoutPattern;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturenetherupdate.piglin.PiglinContent.ItemSnoutPattern}: register custom snoutpattern items and test them with {@link #isSnoutPattern}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SnoutPatternItem {

    private static final Map<ResourceLocation, ItemSnoutPattern> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSnoutPattern>();

    SnoutPatternItem() {
    }

    /** Registers a custom SnoutPattern item. */
    public static ItemSnoutPattern register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A SnoutPattern item is already registered under the name " + id);
            }
            ItemSnoutPattern item = new ItemSnoutPattern();
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom SnoutPattern item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSnoutPattern> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSnoutPattern>(CUSTOM));
        }
    }

    /** @return true for any SnoutPattern item of this kind */
    public static boolean isSnoutPattern(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSnoutPattern;
    }
}
