package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Structures {

    public static final String SHIPWRECK = "shipwreck";
    public static final String OCEAN_RUIN = "ocean_ruin";
    public static final String BURIED_TREASURE = "buried_treasure";
    public static final String RUINED_PORTAL = "ruined_portal";
    public static final String BASTION_REMNANT = "bastion_remnant";
    public static final String NETHER_FOSSIL = "nether_fossil";
    public static final String ANCIENT_CITY = "ancient_city";
    public static final String TRAIL_RUINS = "trail_ruins";
    public static final String TRIAL_CHAMBERS = "trial_chambers";
    public static final String VILLAGE = "village";
    public static final String PILLAGER_OUTPOST = "pillager_outpost";

    @FunctionalInterface
    public interface Locator {
        @Nullable
        BlockPos nearest(WorldServer world, BlockPos from, int radiusChunks);
    }

    private static final Map<String, Locator> LOCATORS = new LinkedHashMap<String, Locator>();

    private Structures() {
    }

    public static synchronized void register(String kind, Locator locator) {
        Locator old = LOCATORS.put(kind, locator);
        if (old != null && old != locator) {
            RetroFutureCore.LOGGER.debug("A second locator was registered for structure kind {}; the newer one is used.", kind);
        }
    }

    public static synchronized void unregister(String kind) {
        LOCATORS.remove(kind);
    }

    public static synchronized boolean has(String kind) {
        return LOCATORS.containsKey(kind);
    }

    @Nullable
    public static BlockPos nearest(WorldServer world, String kind, BlockPos from, int radiusChunks) {
        Locator locator;
        synchronized (Structures.class) {
            locator = LOCATORS.get(kind);
        }
        if (locator == null || !FlatWorlds.structure(world, kind)) {
            // A superflat world without the kind in its preset has none, whoever registered a locator.
            return null;
        }
        try {
            return locator.nearest(world, from, radiusChunks);
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.error("Looking for the nearest {} failed.", kind, e);
            return null;
        }
    }

    @Nullable
    public static BlockPos nearestOf(WorldServer world, BlockPos from, int radiusChunks, String... kinds) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (String kind : kinds) {
            BlockPos pos = nearest(world, kind, from, radiusChunks);
            if (pos != null) {
                double d = pos.distanceSq(from.getX(), pos.getY(), from.getZ());
                if (d < bestDistance) {
                    best = pos;
                    bestDistance = d;
                }
            }
        }
        return best;
    }
}
