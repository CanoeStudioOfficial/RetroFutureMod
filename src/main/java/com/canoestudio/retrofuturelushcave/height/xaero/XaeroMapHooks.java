package com.canoestudio.retrofuturelushcave.height.xaero;

import com.canoestudio.retrofuturelushcave.height.HeightLayout;
import com.canoestudio.retrofuturelushcave.height.Heights;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Called from the Xaero World Map sites patched by {@code asm/XaeroMapPatches} and the Xaero Minimap sites patched by
 * {@code asm/XaeroMinimapPatches}. Every method answers the map's own 0-255 value in a world that is not extended, so a
 * pack without Caves &amp; Cliffs sees no change. In an extended world the maps' cave layer can sit below y 0: the layer's
 * cave start is no longer clamped at 0, the column scans follow the chunk's slot layout ({@link HeightLayout}), and a
 * pixel's stored byte height is read back as a signed height there.
 */
public final class XaeroMapHooks {

    private XaeroMapHooks() {
    }

    public static int minY(World world) {
        return Heights.minY(world);
    }

    /** The highest y a map column can be scanned from, 255 in a world of 0-255. */
    public static int topY(World world) {
        return Heights.maxY(world) - 1;
    }

    /** The number of chunk sections in height order, the length of {@code Chunk.getBlockStorageArray()} in 0-255. */
    public static int maxSection(World world) {
        return Heights.maxY(world) >> 4;
    }

    /**
     * {@code MapWriter.getSectionBasedHeight}: the last y of the highest non-empty section at or above {@code startY},
     * else of the nearest one below it, else -1. A section is addressed through {@link HeightLayout#sectionSlot} because
     * an extended chunk keeps the sections below y 0 at the top of its array.
     */
    public static int sectionBasedHeight(Chunk chunk, int startY) {
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        int count = sections.length;
        int start = startY >> 4;
        if (count != HeightLayout.EXTENDED_SECTIONS) {
            int result = -1;
            for (int i = start; i < count; ++i) {
                if (sections[i] != Chunk.NULL_BLOCK_STORAGE) {
                    result = (i << 4) + 15;
                }
            }
            if (start > 0 && result == -1) {
                for (int i = start - 1; i >= 0; --i) {
                    if (sections[i] != Chunk.NULL_BLOCK_STORAGE) {
                        result = (i << 4) + 15;
                        break;
                    }
                }
            }
            return result;
        }
        int result = -1;
        for (int sy = start; sy < (HeightLayout.EXTENDED_MAX_Y >> 4); ++sy) {
            int slot = HeightLayout.sectionSlot(sy);
            if (slot >= count) {
                break;
            }
            if (sections[slot] != Chunk.NULL_BLOCK_STORAGE) {
                result = HeightLayout.slotBase(slot) + 15;
            }
        }
        if (result == -1) {
            for (int sy = start - 1; sy >= (HeightLayout.EXTENDED_MIN_Y >> 4); --sy) {
                int slot = HeightLayout.sectionSlot(sy);
                if (slot >= count) {
                    continue;
                }
                if (sections[slot] != Chunk.NULL_BLOCK_STORAGE) {
                    result = HeightLayout.slotBase(slot) + 15;
                    break;
                }
            }
        }
        return result;
    }

    /**
     * The map stores a pixel height in eight unsigned bits. Only a cave layer below y 0 has negative heights, so only
     * there are the bits read back as a negative height. -1 means "no pixel" and is kept.
     */
    public static int signedHeight(int height, int caveStart) {
        if (caveStart >= 0 || height < 0) {
            return height;
        }
        return (byte) height;
    }

    /** A pixel with no block at all sits at the bottom of the scan; vanilla puts it at 0. */
    public static int emptyHeight(int lowY, World world) {
        return Heights.isExtended(world) ? lowY : 0;
    }

    /**
     * The height as it is stored (eight unsigned bits) for the slope math, which only compares pixel heights with each
     * other and so stays right in that representation, as it always did in 0-255.
     */
    public static int storedHeight(int height) {
        return height & 0xFF;
    }

    /** The lowest y the cave-start slider of the world map can pick: the bottom of the world it is open on. */
    public static int layerMin() {
        return minY(Minecraft.getMinecraft().world);
    }

    /** The highest y the cave-start slider can pick, 255 in a world of 0-255. */
    public static int layerMax() {
        World world = Minecraft.getMinecraft().world;
        return world == null ? 255 : topY(world);
    }

    /**
     * The minimap's terrain slope between a pixel and its neighbour. Both heights go through eight bits once (the
     * minimap keeps them in a byte), so a difference taken across y 0 wraps, and one taken above y 255 wraps too. The
     * difference at the stored precision is exact as long as the two pixels are less than 128 apart, which is what the
     * caller clamps to anyway.
     */
    public static int heightDiff(int blockY, int neighbour) {
        return (byte) (blockY - neighbour);
    }
}
