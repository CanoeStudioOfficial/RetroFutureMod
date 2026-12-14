package com.canoestudio.retrofuturelushcave.height;

public final class HeightLayout {

    public static final int VANILLA_SECTIONS = 16;
    public static final int EXTENDED_SECTIONS = 24;
    public static final int EXTENDED_MIN_Y = -64;
    public static final int EXTENDED_MAX_Y = 320;
    public static final int FIRST_LOW_SLOT = 20;

    public static final int OUTSIDE = 1 << 20;

    private HeightLayout() {
    }

    public static int slot(int y) {
        if (y >= 0) {
            return y < EXTENDED_MAX_Y ? y >> 4 : OUTSIDE;
        }
        return y >= EXTENDED_MIN_Y ? EXTENDED_SECTIONS + (y >> 4) : OUTSIDE;
    }

    public static int sectionSlot(int sectionY) {
        if (sectionY >= 0) {
            return sectionY < EXTENDED_MAX_Y >> 4 ? sectionY : OUTSIDE;
        }
        return sectionY >= EXTENDED_MIN_Y >> 4 ? EXTENDED_SECTIONS + sectionY : OUTSIDE;
    }

    public static int renderRegionY(int y) {
        return 0;
    }

    public static int slotBase(int slot) {
        return slot < FIRST_LOW_SLOT ? slot << 4 : (slot - EXTENDED_SECTIONS) << 4;
    }

    public static int byHeight(int fromBottom, int length) {
        if (length != EXTENDED_SECTIONS) {
            return fromBottom;
        }
        int low = EXTENDED_SECTIONS - FIRST_LOW_SLOT;
        return fromBottom < low ? FIRST_LOW_SLOT + fromBottom : fromBottom - low;
    }

    public static int listSection(int index, int lists) {
        int section = lists == EXTENDED_SECTIONS ? index + (EXTENDED_MIN_Y >> 4) : index;
        return section < 0 ? 0 : section >= VANILLA_SECTIONS ? VANILLA_SECTIONS - 1 : section;
    }

    public static int notBelow(int y) {
        return y >= EXTENDED_MIN_Y ? 0 : -1;
    }

    public static boolean inside(int y, int length) {
        return slot(y) < length;
    }
}
