package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturelushcave.deepslate.ItemModdedRawOre;
import com.canoestudio.retrofuturelushcave.deepslate.ModdedRawOres;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturelushcave.deepslate.ItemModdedRawOre}: register custom moddedrawore items and test them with {@link #isModdedRawOre}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class ModdedRawOreItem {

    private static final Map<ResourceLocation, ItemModdedRawOre> CUSTOM = new LinkedHashMap<ResourceLocation, ItemModdedRawOre>();

    ModdedRawOreItem() {
    }

    /** Registers a custom ModdedRawOre item with its constructor arguments. */
    public static ItemModdedRawOre register(RegistryEvent.Register<Item> event, ResourceLocation id, ModdedRawOres.Metal metal) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A ModdedRawOre item is already registered under the name " + id);
            }
            ItemModdedRawOre item = new ItemModdedRawOre(metal);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom ModdedRawOre item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemModdedRawOre> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemModdedRawOre>(CUSTOM));
        }
    }

    /** @return true for any ModdedRawOre item of this kind */
    public static boolean isModdedRawOre(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemModdedRawOre;
    }
}
