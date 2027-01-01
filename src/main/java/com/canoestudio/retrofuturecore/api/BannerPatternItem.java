package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.item.ItemBannerPattern;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.BannerPattern;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturevillageandpillage.item.ItemBannerPattern}: register custom bannerpattern items and test them with {@link #isBannerPattern}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class BannerPatternItem {

    private static final Map<ResourceLocation, ItemBannerPattern> CUSTOM = new LinkedHashMap<ResourceLocation, ItemBannerPattern>();

    BannerPatternItem() {
    }

    /** Registers a custom BannerPattern item with its constructor arguments. */
    public static ItemBannerPattern register(RegistryEvent.Register<Item> event, ResourceLocation id, BannerPattern pattern, String fallbackDescription) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A BannerPattern item is already registered under the name " + id);
            }
            ItemBannerPattern item = new ItemBannerPattern(pattern, fallbackDescription);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom BannerPattern item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemBannerPattern> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemBannerPattern>(CUSTOM));
        }
    }

    /** @return true for any BannerPattern item of this kind */
    public static boolean isBannerPattern(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemBannerPattern;
    }
}
