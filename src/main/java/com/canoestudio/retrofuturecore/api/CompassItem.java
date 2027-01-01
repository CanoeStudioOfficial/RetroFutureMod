package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.blocks.BlocksContent;
import com.canoestudio.retrofuturenetherupdate.blocks.ItemLodestoneCompass;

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
 * Nether Update's lodestone compass for other mods: the built-in one, and lodestone compasses of your own.
 *
 * <p>A lodestone compass registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), binding to a lodestone by use (vanilla compasses still turn into the built-in one),
 * pointing at it from anywhere in its dimension and spinning elsewhere or once it is gone, the enchanted glint, and -
 * on the client - its needle model. {@code BlocksClient} adds the {@code angle} model property to every lodestone
 * compass in {@link #all()}, and the item model is registered through {@link ModernContent#model}: ship
 * {@code assets/<namespace>/models/item/<path>.json} with the built-in {@code lodestone_compass.json}'s
 * {@code overrides} entries (predicate {@code angle}) pointing at your needle models. Register from your
 * {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The lodestone stream must be enabled in RetroFuture's config; while it is off the built-in lodestone and compass
 * are absent and {@link #register} returns null.
 */
public class CompassItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, "lodestone_compass");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemLodestoneCompass> CUSTOM = new LinkedHashMap<ResourceLocation, ItemLodestoneCompass>();

    CompassItem() {
    }

    /** @return true while the lodestone stream is enabled */
    public static boolean enabled() {
        return BlocksContent.enabled();
    }

    /** @return the built-in lodestone compass, or null while the lodestone stream is off */
    @Nullable
    public static ItemLodestoneCompass builtIn() {
        return BlocksContent.lodestoneCompass;
    }

    /**
     * Registers a lodestone compass of your own, with the built-in compass's binding, needle and client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the compass's registry name, e.g. {@code mymod:ruby_lodestone_compass}
     * @return the compass registered, or null when the lodestone stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in lodestone compass's or already registered here
     */
    @Nullable
    public static ItemLodestoneCompass register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureNetherUpdate.LOGGER.warn("The lodestone stream is disabled in the config; the lodestone compass {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A lodestone compass is already registered under the name " + id);
            }
            ItemLodestoneCompass compass = new ItemLodestoneCompass();
            compass.setRegistryName(id);
            compass.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(compass);
            event.getRegistry().register(compass);
            ModernContent.model(compass, 0, id);
            CUSTOM.put(id, compass);
            return compass;
        }
    }

    /** @return every lodestone compass registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemLodestoneCompass> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemLodestoneCompass>(CUSTOM));
        }
    }

    /** @return the built-in lodestone compass (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemLodestoneCompass> all() {
        List<ItemLodestoneCompass> compasses = new ArrayList<ItemLodestoneCompass>();
        if (BlocksContent.lodestoneCompass != null) {
            compasses.add(BlocksContent.lodestoneCompass);
        }
        synchronized (CUSTOM) {
            compasses.addAll(CUSTOM.values());
        }
        return compasses;
    }

    /** @return true for any lodestone compass item, built-in or registered through this API */
    public static boolean isLodestoneCompass(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemLodestoneCompass;
    }
}
