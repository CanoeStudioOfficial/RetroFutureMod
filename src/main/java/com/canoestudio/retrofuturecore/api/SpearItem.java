package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.spear.ItemSpear;
import com.canoestudio.retrofuturetrickytrials.spear.SpearContent;
import com.canoestudio.retrofuturetrickytrials.spear.SpearTier;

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
import java.util.function.Supplier;

/**
 * Tricky Trials' spears (1.21.11): the seven built-in ones, and spears other mods register.
 *
 * <p>A spear registered with {@link #register} is a complete item: it has its registry name, translation key
 * ({@code <modid>.<path>}), the template tier's stats (durability, damage, swing, charge, repair), the jab and
 * charge attacks, Lunge, and - on the client - its models. The client half is automatic: {@code SpearClient}
 * registers the item variants and wraps them for every spear in {@link #all()}, so you only ship the two model
 * files under your own namespace:
 * <ul>
 *   <li>{@code assets/<namespace>/models/item/<path>.json} - the icon (GUI, ground, item frames);</li>
 *   <li>{@code assets/<namespace>/models/item/<path>_in_hand.json} - the held model (first person, third person,
 *       worn).</li>
 * </ul>
 * Register from your {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 * The spear streams must be enabled in RetroFuture's config ({@code spears.enabled}, on by default); while they are
 * off the built-in spears are absent and {@link #register} returns null.
 *
 * <p>Events and marks: a spear item extends {@link ItemSpear}; {@link SpearContent} holds the built-in items,
 * Lunge ({@link SpearContent#lunge}) and the {@code SPEAR} enchantment type.
 */
public class SpearItem {

    /** A spear registered through {@link #register}. */
    public static final class Custom {
        /** The registry name the spear was registered under. */
        public final ResourceLocation id;
        public final ItemSpear item;
        /** The built-in tier whose stats the spear uses. */
        public final SpearTier template;

        Custom(ResourceLocation id, ItemSpear item, SpearTier template) {
            this.id = id;
            this.item = item;
            this.template = template;
        }
    }

    /** Registration order. */
    private static final Map<ResourceLocation, Custom> CUSTOM = new LinkedHashMap<ResourceLocation, Custom>();

    SpearItem() {
    }

    /** @return true while the spear stream is enabled (the built-in spears exist) */
    public static boolean enabled() {
        return SpearContent.enabled();
    }

    /** @return the built-in spear of a tier, or null while the spear stream is off */
    @Nullable
    public static ItemSpear builtIn(SpearTier tier) {
        return SpearContent.spear(tier);
    }

    /** @return the seven built-in spears by tier, unmodifiable */
    public static Map<SpearTier, ItemSpear> builtIn() {
        return SpearContent.spears();
    }

    /**
     * Registers a spear of your own, using one of the seven built-in tiers' stats as its template.
     *
     * <p>The item is registered in the event's item registry under {@code id}; its client models are registered
     * by {@code SpearClient} at the model registry event (see the class comment for the two model files).
     *
     * @param event    your {@code RegistryEvent.Register<Item>}
     * @param id       the spear's registry name, e.g. {@code mymod:ruby_spear}
     * @param template the built-in tier whose stats it uses
     * @param repair   what repairs it (an ore dictionary name or an item), as in {@link ItemSpear}
     * @return the spear registered, or null when the spear stream is disabled in the config
     * @throws IllegalArgumentException if a spear was already registered under this name
     */
    @Nullable
    public static ItemSpear register(RegistryEvent.Register<Item> event, ResourceLocation id, SpearTier template,
                                     Supplier<Object> repair) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("Spears are disabled in the config; the spear {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A spear is already registered under the name " + id);
            }
            ItemSpear spear = new ItemSpear(template, repair);
            spear.setRegistryName(id);
            spear.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(spear);
            event.getRegistry().register(spear);
            CUSTOM.put(id, new Custom(id, spear, template));
            return spear;
        }
    }

    /** @return every spear registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, Custom> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, Custom>(CUSTOM));
        }
    }

    /** @return the built-in spears followed by the ones registered through {@link #register} */
    public static List<ItemSpear> all() {
        List<ItemSpear> spears = new ArrayList<ItemSpear>(SpearContent.spears().values());
        synchronized (CUSTOM) {
            for (Custom custom : CUSTOM.values()) {
                spears.add(custom.item);
            }
        }
        return spears;
    }

    /** @return true for any spear item, built-in or registered through this API */
    public static boolean isSpear(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSpear;
    }

    /** @return the tier whose stats a spear stack uses, or null if the stack is not a spear */
    @Nullable
    public static SpearTier tierOf(ItemStack stack) {
        return isSpear(stack) ? ((ItemSpear) stack.getItem()).getTier() : null;
    }
}
