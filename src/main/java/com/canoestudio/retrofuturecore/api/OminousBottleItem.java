package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.trial.ItemOminousBottle;
import com.canoestudio.retrofuturetrickytrials.trial.TrialContent;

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
 * Tricky Trials' ominous bottle for other mods: the built-in one, and ominous bottles of your own.
 *
 * <p>An ominous bottle registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), drinkable, Bad Omen I to V by metadata 0-4 (100 minutes, the same merge rule as the
 * built-in bottle), the creative sub-items for every level, and - on the client - its model. The model is registered
 * through {@link ModernContent#model} at every metadata 0 to 4: ship {@code assets/<namespace>/models/item/<path>.json}
 * (one model for all five levels, as the built-in {@code ominous_bottle.json}). Register from your
 * {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The trials stream must be enabled in RetroFuture's config ({@code trials.enabled}, on by default); while it is
 * off the built-in ominous bottle is absent and {@link #register} returns null.
 */
public class OminousBottleItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, "ominous_bottle");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemOminousBottle> CUSTOM = new LinkedHashMap<ResourceLocation, ItemOminousBottle>();

    OminousBottleItem() {
    }

    /** @return true while the trials stream (and with it the ominous bottle) is enabled */
    public static boolean enabled() {
        return TrialContent.enabled();
    }

    /** @return the built-in ominous bottle, or null while the trials stream is off */
    @Nullable
    public static ItemOminousBottle builtIn() {
        Item bottle = TrialContent.ominousBottle;
        return bottle instanceof ItemOminousBottle ? (ItemOminousBottle) bottle : null;
    }

    /**
     * Registers an ominous bottle of your own, with the built-in bottle's five levels and client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the ominous bottle's registry name, e.g. {@code mymod:ruby_ominous_bottle}
     * @return the ominous bottle registered, or null when the trials stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in ominous bottle's or already registered here
     */
    @Nullable
    public static ItemOminousBottle register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("The trials stream is disabled in the config; the ominous bottle {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("An ominous bottle is already registered under the name " + id);
            }
            ItemOminousBottle bottle = new ItemOminousBottle();
            bottle.setRegistryName(id);
            bottle.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(bottle);
            event.getRegistry().register(bottle);
            for (int level = 0; level < ItemOminousBottle.LEVELS; level++) {
                ModernContent.model(bottle, level, id);
            }
            CUSTOM.put(id, bottle);
            return bottle;
        }
    }

    /** @return every ominous bottle registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemOminousBottle> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemOminousBottle>(CUSTOM));
        }
    }

    /** @return the built-in ominous bottle (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemOminousBottle> all() {
        List<ItemOminousBottle> bottles = new ArrayList<ItemOminousBottle>();
        ItemOminousBottle builtIn = builtIn();
        if (builtIn != null) {
            bottles.add(builtIn);
        }
        synchronized (CUSTOM) {
            bottles.addAll(CUSTOM.values());
        }
        return bottles;
    }

    /** @return true for any ominous bottle item, built-in or registered through this API */
    public static boolean isOminousBottle(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemOminousBottle;
    }
}
