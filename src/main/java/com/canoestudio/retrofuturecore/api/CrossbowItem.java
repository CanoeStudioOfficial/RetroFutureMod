package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.crossbow.CrossbowContent;
import com.canoestudio.retrofuturevillageandpillage.crossbow.ItemCrossbow;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Village &amp; Pillage's crossbows for other mods: the built-in one, and crossbows of your own.
 *
 * <p>A crossbow registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), the crossbow's stats (465 durability, load and fire, Multishot, Piercing, Quick Charge),
 * the 1.14 arm and first-person poses, and - on the client - its model. The model location is registered through
 * {@link ModernContent#model} and the baked model is wrapped in the same seam fix as the built-in crossbow, for every
 * crossbow in {@link #all()}. Ship {@code assets/<namespace>/models/item/<path>.json} with the built-in crossbow's
 * property overrides, whose predicate names are {@code retrofuturevillageandpillage:pulling}, {@code :pull},
 * {@code :charged} and {@code :firework} (see the built-in {@code crossbow.json}). Register from your
 * {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The crossbow stream must be enabled in RetroFuture's config ({@code compat.crossbow}, and no other mod's
 * crossbow installed); while it is off the built-in crossbow is absent and {@link #register} returns null.
 */
public class CrossbowItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "crossbow");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemCrossbow> CUSTOM = new LinkedHashMap<ResourceLocation, ItemCrossbow>();

    CrossbowItem() {
    }

    /** @return true while this mod's crossbow is enabled (the built-in crossbow and its enchantments exist) */
    public static boolean enabled() {
        return CrossbowContent.enabled();
    }

    /** @return the built-in crossbow, or null while the crossbow stream is off */
    @Nullable
    public static ItemCrossbow builtIn() {
        return CrossbowContent.crossbow;
    }

    /**
     * Registers a crossbow of your own, with the built-in crossbow's stats, poses and client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the crossbow's registry name, e.g. {@code mymod:ruby_crossbow}
     * @return the crossbow registered, or null when the crossbow stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in crossbow's or already registered here
     */
    @Nullable
    public static ItemCrossbow register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureVillageAndPillage.LOGGER.warn("Crossbows are disabled in the config; the crossbow {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A crossbow is already registered under the name " + id);
            }
            ItemCrossbow crossbow = new ItemCrossbow();
            crossbow.setRegistryName(id);
            crossbow.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(crossbow);
            event.getRegistry().register(crossbow);
            ModernContent.model(crossbow, 0, id);
            CUSTOM.put(id, crossbow);
            return crossbow;
        }
    }

    /** @return every crossbow registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemCrossbow> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemCrossbow>(CUSTOM));
        }
    }

    /** @return the built-in crossbow (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemCrossbow> all() {
        List<ItemCrossbow> crossbows = new ArrayList<ItemCrossbow>();
        if (CrossbowContent.crossbow != null) {
            crossbows.add(CrossbowContent.crossbow);
        }
        synchronized (CUSTOM) {
            crossbows.addAll(CUSTOM.values());
        }
        return crossbows;
    }

    /** @return true for any crossbow item, built-in or registered through this API */
    public static boolean isCrossbow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemCrossbow;
    }
}
