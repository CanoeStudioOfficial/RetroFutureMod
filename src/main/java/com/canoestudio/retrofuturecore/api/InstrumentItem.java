package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.items.ItemGoatHorn;
import com.canoestudio.retrofuturethewildupdate.items.ItemsContent;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.RegistryEvent.Register;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;

/**
 * Wild Update's goat horns for other mods: the built-in one, and goat horns of your own.
 *
 * <p>A goat horn registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), the instrument system ({@code Instrument}, {@link ItemGoatHorn#create}), the
 * instrument_play game event, the 140-tick cooldown and - on the client - its model. {@code ItemsClient} adds the
 * 1.19 {@code tooting} model property to every horn in {@link #all()}, and the item model is registered through
 * {@link ModernContent#model}, so ship {@code assets/<namespace>/models/item/<path>.json} with the built-in
 * {@code goat_horn.json}'s {@code overrides} entry (predicate {@code tooting}) pointing at your tooting model.
 * Register from your {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The items stream must be enabled in RetroFuture's config ({@code items.enabled}, on by default); while it is
 * off the built-in goat horn is absent and {@link #register} returns null.
 */
public class InstrumentItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureWildUpdate.MOD_ID, "goat_horn");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemGoatHorn> CUSTOM = new LinkedHashMap<ResourceLocation, ItemGoatHorn>();

    InstrumentItem() {
    }

    /** @return true while the items stream (and with it the goat horn) is enabled */
    public static boolean enabled() {
        return ItemsContent.enabled();
    }

    /** @return the built-in goat horn, or null while the items stream is off */
    @Nullable
    public static ItemGoatHorn builtIn() {
        return ItemsContent.goatHorn();
    }

    /**
     * Registers a goat horn of your own, with the built-in goat horn's behaviour and client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the goat horn's registry name, e.g. {@code mymod:ruby_horn}
     * @return the goat horn registered, or null when the items stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in goat horn's or already registered here
     */
    @Nullable
    public static ItemGoatHorn register(Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureWildUpdate.LOGGER.warn("The items stream is disabled in the config; the goat horn {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A goat horn is already registered under the name " + id);
            }
            ItemGoatHorn horn = new ItemGoatHorn();
            horn.setRegistryName(id);
            horn.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(horn);
            event.getRegistry().register(horn);
            ModernContent.model(horn, 0, id);
            CUSTOM.put(id, horn);
            return horn;
        }
    }

    /** @return every goat horn registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemGoatHorn> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemGoatHorn>(CUSTOM));
        }
    }

    /** @return the built-in goat horn (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemGoatHorn> all() {
        List<ItemGoatHorn> horns = new ArrayList<ItemGoatHorn>();
        ItemGoatHorn builtIn = ItemsContent.goatHorn();
        if (builtIn != null) {
            horns.add(builtIn);
        }
        synchronized (CUSTOM) {
            horns.addAll(CUSTOM.values());
        }
        return horns;
    }

    /** @return true for any goat horn item, built-in or registered through this API */
    public static boolean isHorn(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemGoatHorn;
    }
}
