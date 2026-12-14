package com.canoestudio.retrofuturecore.ownership;

import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

public final class ItemOwnership {

    private static final Map<String, String> ITEMS = new LinkedHashMap<String, String>();
    private static final Map<String, String> EFFECTS = new LinkedHashMap<String, String>();
    private static final Map<String, BooleanSupplier> PROVIDES = new HashMap<String, BooleanSupplier>();

    static {
        // Caves & Cliffs (1.17): copper's items.
        ITEMS.put("copper_ingot", "retrofuturelushcave");
        ITEMS.put("raw_copper", "retrofuturelushcave");
        ITEMS.put("amethyst_shard", "retrofuturelushcave");
        // Buzzy Bees (1.15): honeycomb, which waxes copper and makes candles.
        ITEMS.put("honeycomb", "retrofuturebuzzybees");
        // Tricky Trials (1.21): the ominous bottle (metadata 0-4 = levels I-V), which 1.21 added. Village & Pillage's
        // until Core 1.4.5; a world's retrofuturevillageandpillage:ominous_bottle becomes Tricky Trials' (CopyRemapping).
        ITEMS.put("ominous_bottle", "retrofuturetrickytrials");
        // Village & Pillage (1.14): Bad Omen, which its raids use.
        EFFECTS.put("bad_omen", "retrofuturevillageandpillage");
    }

    private ItemOwnership() {
    }

    public static synchronized boolean declareItems(String ownerModId, String... names) {
        return declare(ITEMS, ownerModId, names);
    }

    public static synchronized boolean declareEffects(String ownerModId, String... names) {
        return declare(EFFECTS, ownerModId, names);
    }

    private static boolean declare(Map<String, String> table, String ownerModId, String... names) {
        boolean all = true;
        for (String name : names) {
            String owner = table.get(name);
            if (owner == null || ownerModId.startsWith(owner + ":")) {
                table.put(name, ownerModId);
            } else if (!owner.equals(ownerModId)) {
                all = false;
            }
        }
        return all;
    }

    public static synchronized void provides(BooleanSupplier registering, String... names) {
        for (String name : names) {
            PROVIDES.put(name, registering);
        }
    }

    @Nullable
    public static synchronized String itemOwner(String name) {
        return ITEMS.get(name);
    }

    @Nullable
    public static synchronized String effectOwner(String name) {
        return EFFECTS.get(name);
    }

    private static synchronized boolean provided(@Nullable String owner, String name) {
        if (owner == null || !Loader.isModLoaded(owner)) {
            return false;
        }
        BooleanSupplier registering = PROVIDES.get(name);
        return registering == null || registering.getAsBoolean();
    }

    public static boolean itemProvided(String name) {
        return provided(itemOwner(name), name);
    }

    public static boolean effectProvided(String name) {
        return provided(effectOwner(name), name);
    }

    public static boolean shouldRegisterItem(String modId, String name) {
        return modId.equals(itemOwner(name)) || !itemProvided(name);
    }

    public static boolean shouldRegisterEffect(String modId, String name) {
        return modId.equals(effectOwner(name)) || !effectProvided(name);
    }

    @Nullable
    public static Item item(String name, String fallbackModId) {
        return lookup(ForgeRegistries.ITEMS, itemProvided(name) ? itemOwner(name) : fallbackModId, name);
    }

    @Nullable
    public static Potion effect(String name, String fallbackModId) {
        Potion vanilla = lookup(ForgeRegistries.POTIONS, "minecraft", name);
        if (vanilla != null) {
            return vanilla;
        }
        return lookup(ForgeRegistries.POTIONS, effectProvided(name) ? effectOwner(name) : fallbackModId, name);
    }

    @Nullable
    private static <T extends IForgeRegistryEntry<T>> T lookup(IForgeRegistry<T> registry, @Nullable String modId, String name) {
        if (modId == null) {
            return null;
        }
        ResourceLocation id = new ResourceLocation(modId, name);
        T value = registry.getValue(id);
        return value == null || !id.equals(value.getRegistryName()) ? null : value;
    }

    public static synchronized Map<String, String> items() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, String>(ITEMS));
    }

    public static synchronized Map<String, String> effects() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, String>(EFFECTS));
    }
}
