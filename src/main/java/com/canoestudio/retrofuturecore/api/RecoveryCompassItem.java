package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.items.ItemsContent;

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
 * Wild Update's recovery compass for other mods: the built-in one, and recovery compasses of your own.
 *
 * <p>A recovery compass registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), and - on the client - the {@code angle} model property pointing at the local player's last
 * death and spinning elsewhere (the built-in compass is a plain item, as 1.12.2's compass cannot change its own
 * needle). {@code ItemsClient} adds the {@code angle} property to every recovery compass in {@link #all()}, and the
 * item model is registered through {@link ModernContent#model}: ship
 * {@code assets/<namespace>/models/item/<path>.json} with the built-in {@code recovery_compass.json}'s
 * {@code overrides} entries (predicate {@code angle}) pointing at your needle models. Register from your
 * {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The items stream must be enabled in RetroFuture's config ({@code items.enabled}, on by default); while it is
 * off the built-in recovery compass is absent and {@link #register} returns null.
 */
public class RecoveryCompassItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureWildUpdate.MOD_ID, "recovery_compass");

    /** Registration order. */
    private static final Map<ResourceLocation, Item> CUSTOM = new LinkedHashMap<ResourceLocation, Item>();

    RecoveryCompassItem() {
    }

    /** @return true while the items stream (and with it the recovery compass) is enabled */
    public static boolean enabled() {
        return ItemsContent.enabled();
    }

    /** @return the built-in recovery compass, or null while the items stream is off */
    @Nullable
    public static Item builtIn() {
        return ItemsContent.recoveryCompass();
    }

    /**
     * Registers a recovery compass of your own, with the built-in compass's needle and client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the compass's registry name, e.g. {@code mymod:ruby_recovery_compass}
     * @return the compass registered, or null when the items stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in recovery compass's or already registered here
     */
    @Nullable
    public static Item register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureWildUpdate.LOGGER.warn("The items stream is disabled in the config; the recovery compass {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A recovery compass is already registered under the name " + id);
            }
            Item compass = new Item();
            compass.setRegistryName(id);
            compass.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(compass);
            event.getRegistry().register(compass);
            ModernContent.model(compass, 0, id);
            CUSTOM.put(id, compass);
            return compass;
        }
    }

    /** @return every recovery compass registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, Item> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, Item>(CUSTOM));
        }
    }

    /** @return the built-in recovery compass (while enabled) followed by the ones registered through {@link #register} */
    public static List<Item> all() {
        List<Item> compasses = new ArrayList<Item>();
        Item builtIn = ItemsContent.recoveryCompass();
        if (builtIn != null) {
            compasses.add(builtIn);
        }
        synchronized (CUSTOM) {
            compasses.addAll(CUSTOM.values());
        }
        return compasses;
    }

    /** @return true for any recovery compass item, built-in or registered through this API; builds no list */
    public static boolean isRecoveryCompass(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (item == ItemsContent.recoveryCompass()) {
            return true;
        }
        synchronized (CUSTOM) {
            for (Item compass : CUSTOM.values()) {
                if (compass == item) {
                    return true;
                }
            }
        }
        return false;
    }
}
