package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.canoestudio.retrofuturegamedrops.frostbite.FrostbiteContent;
import com.canoestudio.retrofuturegamedrops.frostbite.ItemIceBall;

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
 * Game Drops' ice ball for other mods: the built-in one, and ice balls of your own.
 *
 * <p>An ice ball registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), stacking to 16, thrown at 1.5 with the ice ball's sound and impact, dispenser behaviour,
 * and - on the client - its standard item model. The model is registered through {@link ModernContent#model}: ship
 * {@code assets/<namespace>/models/item/<path>.json}. Register from your {@code RegistryEvent.Register<Item>} handler,
 * on both sides, before the model registry event.
 *
 * <p>The frostbite stream must be enabled in RetroFuture's config ({@code frostbite.enabled}, on by default); while
 * it is off the built-in ice ball is absent and {@link #register} returns null.
 */
public class IceBallItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureGameDrops.MOD_ID, "ice_ball");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemIceBall> CUSTOM = new LinkedHashMap<ResourceLocation, ItemIceBall>();

    IceBallItem() {
    }

    /** @return true while the frostbite stream (and with it the ice ball) is enabled */
    public static boolean enabled() {
        return FrostbiteContent.enabled();
    }

    /** @return the built-in ice ball, or null while the frostbite stream is off */
    @Nullable
    public static ItemIceBall builtIn() {
        return FrostbiteContent.iceBall;
    }

    /**
     * Registers an ice ball of your own, with the built-in ice ball's throwing, impact, dispenser behaviour and model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the ice ball's registry name, e.g. {@code mymod:ruby_ice_ball}
     * @return the ice ball registered, or null when the frostbite stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in ice ball's or already registered here
     */
    @Nullable
    public static ItemIceBall register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureGameDrops.LOGGER.warn("The frostbite stream is disabled in the config; the ice ball {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("An ice ball is already registered under the name " + id);
            }
            ItemIceBall ball = new ItemIceBall();
            ball.setRegistryName(id);
            ball.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(ball);
            event.getRegistry().register(ball);
            ModernContent.model(ball, 0, id);
            CUSTOM.put(id, ball);
            return ball;
        }
    }

    /** @return every ice ball registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemIceBall> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemIceBall>(CUSTOM));
        }
    }

    /** @return the built-in ice ball (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemIceBall> all() {
        List<ItemIceBall> balls = new ArrayList<ItemIceBall>();
        if (FrostbiteContent.iceBall != null) {
            balls.add(FrostbiteContent.iceBall);
        }
        synchronized (CUSTOM) {
            balls.addAll(CUSTOM.values());
        }
        return balls;
    }

    /** @return true for any ice ball item, built-in or registered through this API */
    public static boolean isIceBall(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemIceBall;
    }
}
