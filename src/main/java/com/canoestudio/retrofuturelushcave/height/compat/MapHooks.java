package com.canoestudio.retrofuturelushcave.height.compat;

import com.canoestudio.retrofuturelushcave.height.HeightHooks;
import com.canoestudio.retrofuturelushcave.height.HeightLayout;
import com.canoestudio.retrofuturelushcave.height.Heights;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

public final class MapHooks {

    private MapHooks() {
    }

    // ---------------------------------------------------------------------------------------------
    // Chunks by height
    // ---------------------------------------------------------------------------------------------

    public static ExtendedBlockStorage[] sectionsUp(Chunk chunk) {
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        if (sections.length != HeightLayout.EXTENDED_SECTIONS) {
            return sections;
        }
        ExtendedBlockStorage[] up = new ExtendedBlockStorage[sections.length];
        for (int i = 0; i < up.length; i++) {
            up[i] = sections[HeightLayout.byHeight(i, sections.length)];
        }
        return up;
    }

    public static int sectionIndex(int y, Chunk chunk) {
        return (y >> 4) - lowestSection(chunk);
    }

    public static int sectionBase(int index, Chunk chunk) {
        return (index + lowestSection(chunk)) << 4;
    }

    private static int lowestSection(Chunk chunk) {
        return chunk.getBlockStorageArray().length == HeightLayout.EXTENDED_SECTIONS ? HeightLayout.EXTENDED_MIN_Y >> 4 : 0;
    }

    public static int floorY(double y, World world) {
        return Heights.isTall(world) ? MathHelper.floor(y) : (int) y;
    }

    // ---------------------------------------------------------------------------------------------
    // Saved chunks
    // ---------------------------------------------------------------------------------------------

    public static NBTTagList savedSections(NBTTagCompound level, String key, int type) {
        NBTTagList sections = level.getTagList(key, type);
        if (!level.hasKey(HeightHooks.SECTIONS, 9)) {
            return sections;
        }
        NBTTagList extra = level.getTagList(HeightHooks.SECTIONS, 10);
        NBTTagCompound[] byHeight = new NBTTagCompound[HeightLayout.EXTENDED_SECTIONS];
        place(byHeight, sections);
        place(byHeight, extra);
        NBTTagList all = new NBTTagList();
        for (NBTTagCompound section : byHeight) {
            if (section != null) {
                all.appendTag(section);
            }
        }
        return all;
    }

    private static void place(NBTTagCompound[] byHeight, NBTTagList sections) {
        for (int i = 0; i < sections.tagCount(); i++) {
            NBTTagCompound section = sections.getCompoundTagAt(i);
            int at = section.getByte("Y") - (HeightLayout.EXTENDED_MIN_Y >> 4);
            if (at >= 0 && at < byHeight.length) {
                byHeight[at] = section;
            }
        }
    }

    public static int savedBottom(NBTTagList sections) {
        return sections.tagCount() == 0 ? 0 : Math.min(0, sections.getCompoundTagAt(0).getByte("Y") * 16);
    }

    public static int savedTop(NBTTagList sections) {
        return sections.tagCount() == 0 ? 255
                : Math.max(255, sections.getCompoundTagAt(sections.tagCount() - 1).getByte("Y") * 16 + 15);
    }

    // ---------------------------------------------------------------------------------------------
    // Xaero's World Map: a map block's stored height
    // ---------------------------------------------------------------------------------------------

    public static int packHeight(int height) {
        return (height & 0xFF) << 12 | (height >> 8 & 0xF) << 25;
    }

    public static int unpackHeight(int parameters) {
        return signed12(parameters >> 12 & 0xFF | (parameters >> 25 & 0xF) << 8);
    }

    public static int packTopHeight(int parameters, int height, int topHeight) {
        return parameters | ((topHeight >> 8) - (height >> 8) & 3) << 29;
    }

    public static int unpackTopHeight(int low, int parameters) {
        return ((unpackHeight(parameters) >> 8) + (parameters >> 29 & 3) << 8) + (low & 0xFF);
    }

    private static int signed12(int value) {
        return value << 20 >> 20;
    }

    public static int encodeHeight(int height) {
        if (height >= 0 && height <= 255) {
            return 256 | height;
        }
        return height > 0 ? Math.min(height, 383) - 255 : 256 + Math.max(height, -127);
    }

    public static int decodeHeight(int value) {
        return value >= 256 ? value & 255 : value <= 128 ? value + 255 : known(value - 256);
    }

    public static int known(int height) {
        return height == -1 ? 0 : height;
    }

    // ---------------------------------------------------------------------------------------------
    // Xaero's Minimap
    // ---------------------------------------------------------------------------------------------

    public static int caveStart(int start) {
        return start == -1 ? -2 : start;
    }

    public static long codeHeight(long y) {
        return (y & 0xFF) << 21 | (y >> 8 & 3) << 18;
    }

    // ---------------------------------------------------------------------------------------------
    // JourneyMap 5
    // ---------------------------------------------------------------------------------------------

    public static int floor(int zero, int y, World world) {
        return Math.max(zero + Heights.minY(world), y);
    }

    public static float slope(float y, float neighbor, World world) {
        if (Heights.isTall(world)) {
            float up = Math.max(0.0F, 16.0F - Math.min(y, neighbor));
            return (y + up) / (neighbor + up);
        }
        return y / neighbor;
    }

    // ---------------------------------------------------------------------------------------------
    // JourneyMap 6: it finds the world's bottom itself but keeps it from before the client knew the world's height
    // ---------------------------------------------------------------------------------------------

    public static int bottomOr(int probed, World world) {
        return Heights.isTall(world) ? Heights.minY(world) : probed;
    }

    public static int topOr(int probed, World world) {
        return Heights.isTall(world) ? Heights.maxY(world) : probed;
    }

    // ---------------------------------------------------------------------------------------------
    // One-byte heights, and MapWriter's copy of a chunk (an array of sections: 16, or 24 with those above y 255 and
    // below y 0 in the world's own slots)
    // ---------------------------------------------------------------------------------------------

    public static int packByte(int y, boolean solid) {
        int packed = y & 255;
        if (packed == 0 && y != 0) {
            return 1;
        }
        // -1 stays 255: it is how "solid" is stored.
        return solid && packed == 255 && y != -1 ? 254 : packed;
    }

    public static int copySlot(int sectionY) {
        return HeightLayout.sectionSlot(sectionY);
    }

    public static int copySlot(int y, ExtendedBlockStorage[] sections) {
        if (sections.length != HeightLayout.EXTENDED_SECTIONS) {
            return y >> 4 & 15;
        }
        return HeightLayout.sectionSlot(MathHelper.clamp(y >> 4, HeightLayout.EXTENDED_MIN_Y >> 4, (HeightLayout.EXTENDED_MAX_Y >> 4) - 1));
    }

    public static int copyTop(int top, ExtendedBlockStorage[] sections) {
        for (int i = 16; i < sections.length; i++) {
            if (sections[i] != null) {
                top = Math.max(top, sections[i].getYLocation() + 15);
            }
        }
        return top;
    }
}
