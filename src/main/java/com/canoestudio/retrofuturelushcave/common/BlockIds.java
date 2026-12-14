package com.canoestudio.retrofuturelushcave.common;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.IForgeRegistry;

import java.lang.reflect.Field;
import java.util.BitSet;

public final class BlockIds {

    public static final int RESERVE = 32;

    private static Field availability;
    private static Field max;
    private static Field min;
    private static boolean looked;
    private static boolean warned;

    private BlockIds() {
    }

    public static int free(IForgeRegistry<?> registry) {
        if (!(registry instanceof ForgeRegistry)) {
            return Integer.MAX_VALUE;
        }
        try {
            if (!looked) {
                looked = true;
                availability = ForgeRegistry.class.getDeclaredField("availabilityMap");
                availability.setAccessible(true);
                max = ForgeRegistry.class.getDeclaredField("max");
                max.setAccessible(true);
                min = ForgeRegistry.class.getDeclaredField("min");
                min.setAccessible(true);
            }
            if (availability == null) {
                return Integer.MAX_VALUE;
            }
            BitSet used = (BitSet) availability.get(registry);
            long room = (long) max.getInt(registry) - min.getInt(registry) + 1 - used.cardinality();
            return (int) Math.max(0, Math.min(Integer.MAX_VALUE, room));
        } catch (Exception e) {
            availability = null;
            return Integer.MAX_VALUE;
        }
    }

    public static boolean room(IForgeRegistry<?> registry, String what) {
        if (free(registry) > RESERVE) {
            return true;
        }
        if (!warned) {
            warned = true;
            RetroFutureLushCave.LOGGER.warn("The block id limit is almost reached ({} ids left), so {} and any after it "
                    + "are not added. Install JustEnoughIDs or RoughlyEnoughIDs to raise the limit.", free(registry), what);
        }
        return false;
    }
}
