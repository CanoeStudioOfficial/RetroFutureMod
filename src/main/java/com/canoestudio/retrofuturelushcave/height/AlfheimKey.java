package com.canoestudio.retrofuturelushcave.height;

public final class AlfheimKey {

    public static final long NARROW_Y_CHECK = 1L << 60;
    public static final long NARROW_CHUNK_MASK = (0x3FFFFF0L << 26) | 0x3FFFFF0L;

    static final long M25 = (1L << 25) - 1;
    static final long M26 = (1L << 26) - 1;
    static final int WIDE_XZ_OFFSET = 1 << 24;
    static final int NARROW_XZ_OFFSET = 1 << 25;
    static final int WIDE_Y_OFFSET = 64;
    public static final int WIDE_Y_SHIFT = 50;
    public static final int WIDE_X_SHIFT = 25;
    public static final int NARROW_Y_SHIFT = 52;
    public static final int NARROW_X_SHIFT = 26;
    public static final long WIDE_CHUNK_MASK = ((M25 & ~15L) << 25) | (M25 & ~15L);

    private AlfheimKey() {
    }

    public static long encode(int x, int y, int z, boolean wide) {
        if (!wide) {
            // Alfheim's encodeWorldCoord, exactly (y unmasked: a y outside 0..255 garbles into other bits).
            return (long) y << 52 | ((long) x + NARROW_XZ_OFFSET) << 26 | ((long) z + NARROW_XZ_OFFSET);
        }
        return ((long) ((y + WIDE_Y_OFFSET) & 511)) << WIDE_Y_SHIFT
                | (((long) x + WIDE_XZ_OFFSET) & M25) << WIDE_X_SHIFT
                | (((long) z + WIDE_XZ_OFFSET) & M25);
    }

    public static int x(long key, boolean wide) {
        return wide ? (int) ((key >> WIDE_X_SHIFT) & M25) - WIDE_XZ_OFFSET : (int) ((key >> 26) & M26) - NARROW_XZ_OFFSET;
    }

    public static int y(long key, boolean wide) {
        return wide ? (int) ((key >> WIDE_Y_SHIFT) & 511) - WIDE_Y_OFFSET : (int) ((key >> 52) & 255);
    }

    public static int z(long key, boolean wide) {
        return wide ? (int) (key & M25) - WIDE_XZ_OFFSET : (int) (key & M26) - NARROW_XZ_OFFSET;
    }

    public static int yShift(boolean wide) {
        return wide ? WIDE_Y_SHIFT : NARROW_Y_SHIFT;
    }

    public static int xShift(boolean wide) {
        return wide ? WIDE_X_SHIFT : NARROW_X_SHIFT;
    }

    public static long chunkMask(boolean wide) {
        return wide ? WIDE_CHUNK_MASK : NARROW_CHUNK_MASK;
    }

    public static long neighborShift(int dx, int dy, int dz, boolean wide) {
        return (long) dy << yShift(wide) | (long) dx << xShift(wide) | (long) dz;
    }

    public static boolean outside(long key, boolean wide, int minY, int maxY) {
        if (!wide) {
            return (key & NARROW_Y_CHECK) != 0;
        }
        int y = y(key, true);
        return y < minY || y >= maxY;
    }

    // ---------------------------------------------------------------------------------------------
    // Boundary flags: Alfheim keeps one short per boundary, one bit per section. An extended world's 24 sections
    // share them two to a bit (bit b: sections minSection + 2b and + 2b + 1); a flagged pair rechecks both.
    // ---------------------------------------------------------------------------------------------

    public static int flagMask(int sectionY, boolean extended, int minSection) {
        return extended ? 1 << ((sectionY - minSection) >> 1) : 1 << sectionY;
    }

    public static int flagBottom(int bit, boolean extended, int minY) {
        return extended ? minY + (bit << 5) : bit << 4;
    }

    public static int flagTop(int bit, boolean extended, int minY) {
        return extended ? minY + (bit << 5) + 31 : (bit << 4) + 15;
    }
}
