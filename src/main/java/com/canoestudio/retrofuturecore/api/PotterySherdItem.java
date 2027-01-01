package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ArchaeologyContent;
import com.canoestudio.retrofuturetrickytrials.decor.DecorContent;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pottery sherds for other mods: the built-in ones (Trails &amp; Tales' twenty and Tricky Trials' three) and sherds
 * of your own.
 *
 * <p>A sherd registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), registered in the {@code potterySherd} ore dictionary (so the decorated pot recipe accepts
 * it on its faces), the uncommon name color by default, and - on the client - its standard item model. The model is
 * registered through {@link ModernContent#model}: ship {@code assets/<namespace>/models/item/<path>.json}. Register
 * from your {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 */
public class PotterySherdItem {

    /** The ore dictionary name the decorated pot recipe reads. */
    public static final String ORE = "potterySherd";

    /** Registration order. */
    private static final Map<ResourceLocation, Item> CUSTOM = new LinkedHashMap<ResourceLocation, Item>();

    PotterySherdItem() {
    }

    /** Registers a pottery sherd, uncommon as the built-in ones. */
    public static Item register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return register(event, id, EnumRarity.UNCOMMON);
    }

    /**
     * Registers a pottery sherd with a rarity of your own.
     *
     * @param event  your {@code RegistryEvent.Register<Item>}
     * @param id     the sherd's registry name, e.g. {@code mymod:ruby_pottery_sherd}
     * @param rarity the name color
     * @return the sherd registered
     * @throws IllegalArgumentException if that name was already registered here
     */
    public static Item register(RegistryEvent.Register<Item> event, ResourceLocation id, final EnumRarity rarity) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A pottery sherd is already registered under the name " + id);
            }
            Item sherd = new Item() {
                @Override
                public EnumRarity getRarity(ItemStack stack) {
                    return rarity;
                }
            };
            sherd.setRegistryName(id);
            sherd.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(sherd);
            event.getRegistry().register(sherd);
            ModernContent.model(sherd, 0, id);
            OreDictionary.registerOre(ORE, sherd);
            CUSTOM.put(id, sherd);
            return sherd;
        }
    }

    /** @return every sherd registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, Item> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, Item>(CUSTOM));
        }
    }

    /** @return the built-in sherds (while their streams are enabled) followed by the ones registered here */
    public static List<Item> all() {
        List<Item> sherds = new ArrayList<Item>();
        if (ArchaeologyContent.enabled()) {
            sherds.addAll(ArchaeologyContent.SHERD_ITEMS.values());
        }
        if (DecorContent.enabled()) {
            sherds.addAll(DecorContent.SHERD_ITEMS.values());
        }
        synchronized (CUSTOM) {
            sherds.addAll(CUSTOM.values());
        }
        return sherds;
    }

    /** @return true for any pottery sherd, built-in or registered through this API */
    public static boolean isSherd(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        for (ItemStack sherd : OreDictionary.getOres(ORE)) {
            if (sherd.getItem() == stack.getItem()) {
                return true;
            }
        }
        return false;
    }
}
