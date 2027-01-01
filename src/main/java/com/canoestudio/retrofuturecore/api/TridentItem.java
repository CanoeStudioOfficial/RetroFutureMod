package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.trident.ItemTrident;
import com.canoestudio.retrofutureupdateaquatic.trident.TridentContent;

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
 * Update Aquatic's tridents for other mods: the built-in one, and tridents of your own.
 *
 * <p>A trident registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), the trident's stats (250 durability, 9 attack damage, throw at 10 ticks held, Riptide),
 * its four enchantments, the thrown {@code EntityTrident}, and - on the client - its models. {@code TridentClient}
 * registers the model variants and wraps the baked model for every trident in {@link #all()}, so you only ship the
 * model files under your own namespace:
 * <ul>
 *   <li>{@code assets/<namespace>/models/item/<path>.json} - the flat icon (GUI, ground, item frames);</li>
 *   <li>{@code assets/<namespace>/models/item/<path>_in_hand.json} - the held model;</li>
 *   <li>{@code assets/<namespace>/models/item/<path>_throwing.json} - the raised model while it is being thrown
 *       (optional; without it the held model stays).</li>
 * </ul>
 * Register from your {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 * The trident stream must be enabled in RetroFuture's config ({@code trident.enabled}, on by default); while it is
 * off the built-in trident is absent and {@link #register} returns null. The throw damage stays the built-in 8; the
 * enchantments are {@link UpdateAquaticApi}'s.
 */
public class TridentItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureUpdateAquatic.MOD_ID, "trident");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemTrident> CUSTOM = new LinkedHashMap<ResourceLocation, ItemTrident>();

    TridentItem() {
    }

    /** @return true while the trident stream is enabled (the built-in trident and its enchantments exist) */
    public static boolean enabled() {
        return TridentContent.enabled();
    }

    /** @return the built-in trident, or null while the trident stream is off */
    @Nullable
    public static ItemTrident builtIn() {
        return TridentContent.trident();
    }

    /**
     * Registers a trident of your own, with the built-in trident's stats and its client models.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the trident's registry name, e.g. {@code mymod:ruby_trident}
     * @return the trident registered, or null when the trident stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in trident's or already registered here
     */
    @Nullable
    public static ItemTrident register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureUpdateAquatic.LOGGER.warn("Tridents are disabled in the config; the trident {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A trident is already registered under the name " + id);
            }
            ItemTrident trident = new ItemTrident();
            trident.setRegistryName(id);
            trident.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(trident);
            event.getRegistry().register(trident);
            CUSTOM.put(id, trident);
            return trident;
        }
    }

    /** @return every trident registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemTrident> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemTrident>(CUSTOM));
        }
    }

    /** @return the built-in trident (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemTrident> all() {
        List<ItemTrident> tridents = new ArrayList<ItemTrident>();
        ItemTrident builtIn = TridentContent.trident();
        if (builtIn != null) {
            tridents.add(builtIn);
        }
        synchronized (CUSTOM) {
            tridents.addAll(CUSTOM.values());
        }
        return tridents;
    }

    /** @return true for any trident item, built-in or registered through this API */
    public static boolean isTrident(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemTrident;
    }
}
