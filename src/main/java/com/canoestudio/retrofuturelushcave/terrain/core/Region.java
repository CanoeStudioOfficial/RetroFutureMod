package com.canoestudio.retrofuturelushcave.terrain.core;

public final class Region {
    private static final int MIN_Y = OverworldNoise.MIN_Y;
    private static final int HEIGHT = OverworldNoise.HEIGHT;

    public static final int WORLD_SURFACE = 0;
    public static final int OCEAN_FLOOR = 1;
    public static final int MOTION_BLOCKING = 2;
    public static final int MOTION_BLOCKING_NO_LEAVES = 3;
    public static final int HEIGHTMAPS = 4;

    public static final int READ = 2;
    public static final int SIDE = 2 * READ + 1;
    public static final int CHUNKS = SIDE * SIDE;

    private final char[][] blocks = new char[CHUNKS][];
    private final int[][] oceanFloor = new int[CHUNKS][];
    private final int[][] heights = new int[CHUNKS][];
    private final Marks[] marks = new Marks[CHUNKS];
    int centerX;
    int centerZ;
    int rules = Rules.V118;
    private int minX;
    private int minZ;

    static final int OP_SET = 0;
    static final int OP_RAW = 1;
    static final int OP_MARK = 2;
    int[] ops = new int[4096];
    int opCount;
    boolean recording;
    int writeTop = Integer.MAX_VALUE;

    public void set(int cx, int cz, char[][] blocks9, int[][] oceanFloor9, int[][] heights9) {
        set(cx, cz, blocks9, oceanFloor9, heights9, null);
    }

    public void set(int cx, int cz, char[][] blocks9, int[][] oceanFloor9, int[][] heights9, Marks[] marks9) {
        centerX = cx;
        centerZ = cz;
        minX = (cx - READ) << 4;
        minZ = (cz - READ) << 4;
        for (int i = 0; i < CHUNKS; i++) {
            blocks[i] = blocks9[i];
            oceanFloor[i] = oceanFloor9[i];
            heights[i] = heights9[i];
            marks[i] = marks9 == null ? null : marks9[i];
        }
    }

    public static void worldgenHeights(char[] blocks, int[] out) {
        for (int c = 0; c < 256; c++) {
            int at = c * HEIGHT;
            int h = MIN_Y;
            for (int i = HEIGHT - 1; i >= 0; i--) {
                if (BlockCodes.blocksMotion(blocks[at + i])) {
                    h = MIN_Y + i + 1;
                    break;
                }
            }
            out[c] = h;
            h = MIN_Y;
            for (int i = HEIGHT - 1; i >= 0; i--) {
                if (!BlockCodes.isAir(blocks[at + i])) {
                    h = MIN_Y + i + 1;
                    break;
                }
            }
            out[256 + c] = h;
        }
    }

    public static void primeHeightmaps(char[] blocks, int[] out) {
        for (int c = 0; c < 256; c++) {
            int at = c * HEIGHT;
            for (int t = 0; t < HEIGHTMAPS; t++) {
                int h = MIN_Y;
                for (int i = HEIGHT - 1; i >= 0; i--) {
                    if (matches(t, blocks[at + i])) {
                        h = MIN_Y + i + 1;
                        break;
                    }
                }
                out[t * 256 + c] = h;
            }
        }
    }

    static boolean matches(int type, int code) {
        int f = BlockCodes.flags(code);
        switch (type) {
            case WORLD_SURFACE:
                return (f & BlockCodes.F_NOT_AIR) != 0;
            case OCEAN_FLOOR:
                return (f & BlockCodes.F_BLOCKS_MOTION) != 0;
            case MOTION_BLOCKING:
                return (f & (BlockCodes.F_BLOCKS_MOTION | BlockCodes.F_FLUID)) != 0;
            default:
                return (f & (BlockCodes.F_BLOCKS_MOTION | BlockCodes.F_FLUID)) != 0 && (f & BlockCodes.F_LEAVES) == 0;
        }
    }

    private int chunk(int x, int z) {
        int dx = (x - minX) >> 4;
        int dz = (z - minZ) >> 4;
        if (dx < 0 || dx >= SIDE || dz < 0 || dz >= SIDE) {
            throw new IllegalStateException("outside the region around " + centerX + "," + centerZ + ": " + x + "," + z);
        }
        return dx * SIDE + dz;
    }

    public int get(int x, int y, int z) {
        if (y < MIN_Y || y >= MIN_Y + HEIGHT) {
            return BlockCodes.AIR;
        }
        char[] b = blocks[chunk(x, z)];
        int c = b[((x & 15) * 16 + (z & 15)) * HEIGHT + y - MIN_Y];
        if (c == BlockCodes.CAVE_AIR && sectionOnlyAir(b, (y - MIN_Y) >> 4)) {
            return BlockCodes.AIR;
        }
        return c;
    }

    public static boolean sectionOnlyAir(char[] blocks, int section) {
        int y0 = section << 4;
        for (int col = 0; col < 256; col++) {
            int at = col * HEIGHT + y0;
            for (int i = 0; i < 16; i++) {
                if (!BlockCodes.isAir(blocks[at + i])) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void readAsVanilla(char[] blocks) {
        for (int s = 0; s < HEIGHT >> 4; s++) {
            if (sectionOnlyAir(blocks, s)) {
                for (int col = 0; col < 256; col++) {
                    int at = col * HEIGHT + (s << 4);
                    for (int i = 0; i < 16; i++) {
                        blocks[at + i] = (char) BlockCodes.AIR;
                    }
                }
            }
        }
    }

    public void setRaw(int x, int y, int z, int code) {
        if (y >= writeTop) {
            return;
        }
        int k = chunk(x, z);
        int col = (x & 15) * 16 + (z & 15);
        blocks[k][col * HEIGHT + y - MIN_Y] = (char) code;
        if (recording) {
            record(OP_RAW, k, col, y, code);
        }
    }

    private void record(int kind, int k, int col, int y, int value) {
        if (opCount + 2 > ops.length) {
            ops = java.util.Arrays.copyOf(ops, ops.length * 2);
        }
        ops[opCount++] = kind << 30 | k << 25 | col << 17 | (y - MIN_Y);
        ops[opCount++] = value;
    }

    static void apply(int op, int value, char[] b, int[] h, Marks m) {
        int col = op >> 17 & 255;
        int y = (op & 511) + MIN_Y;
        switch (op >>> 30) {
            case OP_SET:
                place(b, h, m, col, y, value);
                break;
            case OP_RAW:
                b[col * HEIGHT + y - MIN_Y] = (char) value;
                break;
            default:
                m.add(value);
                break;
        }
    }

    static int opChunk(int op) {
        return op >> 25 & 31;
    }

    public boolean set(int x, int y, int z, int code) {
        if (!canWrite(x, z) || outsideBuildHeight(y) || y >= writeTop) {
            return false;
        }
        int k = chunk(x, z);
        int col = (x & 15) * 16 + (z & 15);
        place(blocks[k], heights[k], marks[k], col, y, code);
        if (recording) {
            record(OP_SET, k, col, y, code);
        }
        return true;
    }

    private static void place(char[] b, int[] h, Marks m, int col, int y, int code) {
        int at = col * HEIGHT - MIN_Y;
        b[at + y] = (char) code;
        if ((BlockCodes.flags(code) & BlockCodes.F_POST) != 0 && m != null) {
            // WorldGenRegion.setBlock: a block with hasPostProcess marks its position.
            m.add(Marks.pack(col >> 4, y, col & 15, Marks.POST));
        }
        for (int t = 0; t < HEIGHTMAPS; t++) {
            int i = h[t * 256 + col];
            if (y <= i - 2) {
                continue;
            }
            if (matches(t, code)) {
                if (y >= i) {
                    h[t * 256 + col] = y + 1;
                }
            } else if (i - 1 == y) {
                int n = MIN_Y;
                for (int j = y - 1; j >= MIN_Y; --j) {
                    if (matches(t, b[at + j])) {
                        n = j + 1;
                        break;
                    }
                }
                h[t * 256 + col] = n;
            }
        }
    }

    public void mark(int x, int y, int z, int kind) {
        if (!canWrite(x, z) || outsideBuildHeight(y) || y >= writeTop) {
            return;
        }
        int k = chunk(x, z);
        Marks m = marks[k];
        if (m != null) {
            int entry = Marks.pack(x, y, z, kind);
            m.add(entry);
            if (recording) {
                record(OP_MARK, k, (x & 15) * 16 + (z & 15), y, entry);
            }
        }
    }

    public void markAbove(int x, int y, int z) {
        for (int i = 1; i <= 2; i++) {
            if (BlockCodes.isAir(get(x, y + i, z))) {
                return;
            }
            mark(x, y + i, z, Marks.POST);
        }
    }

    public boolean canRead(int x, int z) {
        return Math.abs((x >> 4) - centerX) <= READ && Math.abs((z >> 4) - centerZ) <= READ;
    }

    public boolean canWrite(int x, int z) {
        return Math.abs((x >> 4) - centerX) <= 1 && Math.abs((z >> 4) - centerZ) <= 1;
    }

    public int oceanFloor(int x, int z) {
        return oceanFloor[chunk(x, z)][(x & 15) * 16 + (z & 15)];
    }

    public int worldSurfaceWg(int x, int z) {
        return oceanFloor[chunk(x, z)][256 + (x & 15) * 16 + (z & 15)];
    }

    public int height(int type, int x, int z) {
        return heights[chunk(x, z)][type * 256 + (x & 15) * 16 + (z & 15)];
    }

    public int blockLight(int x, int y, int z) {
        return 0;
    }

    public int rawBrightness(int x, int y, int z, int amount) {
        return Math.max(0, 15 - amount);
    }

    public static boolean outsideBuildHeight(int y) {
        return y < MIN_Y || y >= MIN_Y + HEIGHT;
    }
}
