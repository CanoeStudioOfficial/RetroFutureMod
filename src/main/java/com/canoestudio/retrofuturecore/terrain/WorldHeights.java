package com.canoestudio.retrofuturecore.terrain;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import java.lang.reflect.Method;

public final class WorldHeights {

    private static final String FFD_HOOKS = "xy177.farmersfuturedelight.core.FFDHeightHooks";
    private static final String CAVE_BIOMES_API = "net.celestiald.cavebiomes.api.WorldHeightAPI";
    private static final String CC_HEIGHTS = "com.canoestudio.retrofuturelushcave.height.Heights";

    private static boolean looked;
    private static Method minY;
    private static Method maxYExclusive;
    private static Method storageIndex;
    private static Method enterFullHeight;

    private static Method ccIsExtended;
    private static Method ccMinY;
    private static Method ccMaxY;
    private static Method ccSlot;

    private static Method cbUsesExtendedHeight;
    private static Method cbMinY;
    private static Method cbMaxY;
    private static Method cbSectionIndex;

    private WorldHeights() {
    }

    private static synchronized void lookUp() {
        if (looked) {
            return;
        }
        looked = true;
        try {
            Class<?> heights = Class.forName(CC_HEIGHTS, false, WorldHeights.class.getClassLoader());
            ccIsExtended = heights.getMethod("isExtended", World.class);
            ccMinY = heights.getMethod("minY", World.class);
            ccMaxY = heights.getMethod("maxY", World.class);
            ccSlot = heights.getMethod("slot", World.class, int.class);
            RetroFutureCore.LOGGER.info("Caves & Cliffs Backport found; structures follow its world heights.");
            return;
        } catch (ClassNotFoundException e) {
            // Not installed.
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Caves & Cliffs Backport's height API has changed; structures may be built at the "
                    + "wrong height in its worlds.", e);
            ccIsExtended = null;
        }
        try {
            Class<?> api = Class.forName(CAVE_BIOMES_API, false, WorldHeights.class.getClassLoader());
            cbUsesExtendedHeight = api.getMethod("usesExtendedHeight", World.class);
            cbMinY = api.getMethod("getMinY");
            cbMaxY = api.getMethod("getMaxY");
            cbSectionIndex = api.getMethod("sectionIndex", int.class);
            RetroFutureCore.LOGGER.info("Cave Biomes API found; structures follow its world heights.");
            return;
        } catch (ClassNotFoundException e) {
            // Not installed.
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Cave Biomes API's height API has changed; structures may be built at the "
                    + "wrong height in its worlds.", e);
            cbUsesExtendedHeight = null;
        }
        try {
            Class<?> hooks = Class.forName(FFD_HOOKS, false, WorldHeights.class.getClassLoader());
            minY = hooks.getMethod("minY", World.class);
            maxYExclusive = hooks.getMethod("maxYExclusive", World.class);
            storageIndex = hooks.getMethod("storageIndex", int.class, World.class);
            enterFullHeight = hooks.getMethod("enterExtendedWorldgenHeight");
            RetroFutureCore.LOGGER.info("Farmer's Future Delight found; structures follow its world heights.");
        } catch (ClassNotFoundException e) {
            // Not installed: vanilla heights.
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Farmer's Future Delight's height API has changed; assuming vanilla heights.", e);
            minY = null;
            maxYExclusive = null;
            storageIndex = null;
            enterFullHeight = null;
        }
    }

    public static AutoCloseable enterFullHeight() {
        lookUp();
        if (enterFullHeight != null) {
            try {
                Object scope = enterFullHeight.invoke(null);
                if (scope instanceof AutoCloseable) {
                    return (AutoCloseable) scope;
                }
            } catch (Exception e) {
                // Fall through: generation stays inside that mod's 0 to 255 scope.
                com.canoestudio.retrofuturecore.util.RetroFutureCheck.failedOnce("heights:fullHeight", "could not open"
                        + " Farmer's Future Delight's full-height scope; structures placed in its legacy scope stay"
                        + " within y 0 to 255.", e);
            }
        }
        return NOTHING;
    }

    private static final AutoCloseable NOTHING = new AutoCloseable() {
        @Override
        public void close() {
        }
    };

    public static int minY(World world) {
        lookUp();
        if (ccIsExtended != null) {
            try {
                return (Integer) ccMinY.invoke(null, world);
            } catch (Exception ignored) {
                return 0;
            }
        }
        if (cbUsesExtendedHeight != null) {
            try {
                return (Boolean) cbUsesExtendedHeight.invoke(null, world) ? (Integer) cbMinY.invoke(null) : 0;
            } catch (Exception ignored) {
                return 0;
            }
        }
        if (minY != null) {
            try {
                return (Integer) minY.invoke(null, world);
            } catch (Exception ignored) {
                // Fall through to vanilla.
            }
        }
        return 0;
    }

    public static int maxYExclusive(World world) {
        lookUp();
        if (ccIsExtended != null) {
            try {
                return (Integer) ccMaxY.invoke(null, world);
            } catch (Exception ignored) {
                return world.getHeight();
            }
        }
        if (cbUsesExtendedHeight != null) {
            try {
                if ((Boolean) cbUsesExtendedHeight.invoke(null, world)) {
                    return (Integer) cbMaxY.invoke(null);
                }
            } catch (Exception ignored) {
                // Fall through to vanilla.
            }
            return world.getHeight();
        }
        if (maxYExclusive != null) {
            try {
                return (Integer) maxYExclusive.invoke(null, world);
            } catch (Exception ignored) {
                // Fall through to vanilla.
            }
        }
        return world.getHeight();
    }

    public static int storageIndex(World world, int y) {
        lookUp();
        if (ccIsExtended != null) {
            if (y < minY(world) || y >= maxYExclusive(world)) {
                return -1;
            }
            try {
                return (Integer) ccSlot.invoke(null, world, y);
            } catch (Exception ignored) {
                return -1;
            }
        }
        if (cbUsesExtendedHeight != null) {
            if (y < minY(world) || y >= maxYExclusive(world)) {
                return -1;
            }
            try {
                return (Integer) cbSectionIndex.invoke(null, y);
            } catch (Exception ignored) {
                return -1;
            }
        }
        if (storageIndex != null) {
            try {
                return (Integer) storageIndex.invoke(null, y, world);
            } catch (Exception ignored) {
                // Fall through to vanilla.
            }
        }
        return y >= 0 && y < 256 ? y >> 4 : -1;
    }

    public static boolean isCavesAndCliffsExtended(World world) {
        lookUp();
        if (ccIsExtended == null) {
            return false;
        }
        try {
            return (Boolean) ccIsExtended.invoke(null, world);
        } catch (Exception ignored) {
            return false;
        }
    }

    public static int topOfFilledSections(World world, Chunk chunk) {
        ExtendedBlockStorage[] storage = chunk.getBlockStorageArray();
        int bottom = minY(world);
        for (int y = maxYExclusive(world) - 16; y >= bottom; y -= 16) {
            int index = storageIndex(world, y);
            if (index >= 0 && index < storage.length && storage[index] != Chunk.NULL_BLOCK_STORAGE
                    && !storage[index].isEmpty()) {
                return (y & ~15) + 15;
            }
        }
        return bottom;
    }
}
