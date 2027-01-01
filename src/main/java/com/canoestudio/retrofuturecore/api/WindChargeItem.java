package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.breeze.BreezeContent;
import com.canoestudio.retrofuturetrickytrials.breeze.EntityWindCharge;
import com.canoestudio.retrofuturetrickytrials.breeze.ItemWindCharge;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.IProjectile;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tricky Trials' wind charge for other mods: the built-in one, and wind charges of your own.
 *
 * <p>A wind charge registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), throwing a {@link EntityWindCharge} at 1.5 blocks a tick with half a second between
 * throws, dispenser behaviour, and - on the client - its standard item model. The model is registered through
 * {@link ModernContent#model}: ship {@code assets/<namespace>/models/item/<path>.json}. Register from your
 * {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The breeze stream must be enabled in RetroFuture's config ({@code breeze.enabled}, on by default); while it is
 * off the built-in wind charge is absent and {@link #register} returns null.
 */
public class WindChargeItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, "wind_charge");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemWindCharge> CUSTOM = new LinkedHashMap<ResourceLocation, ItemWindCharge>();

    WindChargeItem() {
    }

    /** @return true while the breeze stream (and with it the wind charge) is enabled */
    public static boolean enabled() {
        return BreezeContent.enabled();
    }

    /** @return the built-in wind charge, or null while the breeze stream is off */
    @Nullable
    public static ItemWindCharge builtIn() {
        return BreezeContent.windCharge;
    }

    /**
     * Registers a wind charge of your own, with the built-in wind charge's throwing, dispenser behaviour and model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the wind charge's registry name, e.g. {@code mymod:ruby_wind_charge}
     * @return the wind charge registered, or null when the breeze stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in wind charge's or already registered here
     */
    @Nullable
    public static ItemWindCharge register(RegistryEvent.Register<Item> event, final ResourceLocation id) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("The breeze stream is disabled in the config; the wind charge {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A wind charge is already registered under the name " + id);
            }
            final ItemWindCharge charge = new ItemWindCharge();
            charge.setRegistryName(id);
            charge.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(charge);
            event.getRegistry().register(charge);
            ModernContent.model(charge, 0, id);
            BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(charge, new BehaviorProjectileDispense() {
                @Override
                protected IProjectile getProjectileEntity(World world, IPosition position, ItemStack stack) {
                    return new EntityWindCharge(world, position.getX(), position.getY(), position.getZ());
                }

                @Override
                protected float getProjectileInaccuracy() {
                    return 6.6666665F;
                }

                @Override
                protected float getProjectileVelocity() {
                    return 1.0F;
                }
            });
            CUSTOM.put(id, charge);
            return charge;
        }
    }

    /** @return every wind charge registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemWindCharge> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemWindCharge>(CUSTOM));
        }
    }

    /** @return the built-in wind charge (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemWindCharge> all() {
        List<ItemWindCharge> charges = new ArrayList<ItemWindCharge>();
        ItemWindCharge builtIn = BreezeContent.windCharge;
        if (builtIn != null) {
            charges.add(builtIn);
        }
        synchronized (CUSTOM) {
            charges.addAll(CUSTOM.values());
        }
        return charges;
    }

    /** @return true for any wind charge item, built-in or registered through this API */
    public static boolean isWindCharge(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemWindCharge;
    }
}
