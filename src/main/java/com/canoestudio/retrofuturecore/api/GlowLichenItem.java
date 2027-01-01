package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturelushcave.lush.ItemGlowLichen;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturelushcave.lush.ItemGlowLichen}: register custom glowlichen items and test them with {@link #isGlowLichen}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class GlowLichenItem {

    private static final Map<ResourceLocation, ItemGlowLichen> CUSTOM = new LinkedHashMap<ResourceLocation, ItemGlowLichen>();

    GlowLichenItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom GlowLichen item with its constructor arguments. */
    public static ItemGlowLichen register(RegistryEvent.Register<Item> event, ResourceLocation id, Block block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A GlowLichen item is already registered under the name " + id);
            }
            ItemGlowLichen item = new ItemGlowLichen(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom GlowLichen item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemGlowLichen> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemGlowLichen>(CUSTOM));
        }
    }

    /** @return true for any GlowLichen item of this kind */
    public static boolean isGlowLichen(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemGlowLichen;
    }
}
