package com.canoestudio.retrofuturelushcave.terrain.core;

public final class Upgrade {
    private static final int MIN_Y = OverworldNoise.MIN_Y;
    private static final int HEIGHT = OverworldNoise.HEIGHT;

    public final boolean upgrading;
    public final boolean decorateAll;
    public final Blending.Blender blender;
    public final Blending.CarveMask carveMask;
    char[] old;
    private final boolean[] holes;
    private final byte[] oldBiomes;

    public Upgrade(boolean upgrading, boolean decorateAll, Blending.Blender blender, Blending.CarveMask carveMask, char[] old,
            boolean[] holes, byte[] oldBiomes) {
        this.upgrading = upgrading;
        this.decorateAll = decorateAll;
        this.blender = blender;
        this.carveMask = carveMask;
        this.old = old;
        this.holes = holes;
        this.oldBiomes = oldBiomes;
    }

    void applyBiomes(int cx, int cz, byte[] quarts) {
        for (int qx = 0; qx < 4; qx++) {
            for (int qz = 0; qz < 4; qz++) {
                int at = (qx * 4 + qz) * BiomeSource.QUARTS_Y;
                if (blender != null) {
                    int b = blender.blendBiome((cx << 2) + qx, (cz << 2) + qz);
                    if (b >= 0) {
                        java.util.Arrays.fill(quarts, at, at + BiomeSource.QUARTS_Y, (byte) b);
                    }
                }
                if (oldBiomes != null) {
                    column(quarts, at, oldBiomes[(qx * 4) * 16 + qz * 4], upgrading);
                }
            }
        }
    }

    public static void retrogenBiomes(byte[] quarts, byte[] oldBiomes) {
        for (int qx = 0; qx < 4; qx++) {
            for (int qz = 0; qz < 4; qz++) {
                column(quarts, (qx * 4 + qz) * BiomeSource.QUARTS_Y, oldBiomes[(qx * 4) * 16 + qz * 4], true);
            }
        }
    }

    private static void column(byte[] quarts, int at, int old, boolean upgrading) {
        if (old < 0) {
            return;
        }
        for (int qy = 0; qy < BiomeSource.QUARTS_Y; qy++) {
            int y = (qy << 2) + MIN_Y;
            int b = quarts[at + qy];
            // Below 0, 1.18's lush and dripstone caves stay (and the deep dark: 1.19's upgrade kept it too); everything
            // else is the old chunk's biome. An old chunk that is not upgrading (only read by its neighbors) keeps its
            // biomes from 0 up.
            if (y >= 0 || upgrading && b != Biomes.LUSH_CAVES && b != Biomes.DRIPSTONE_CAVES && b != Biomes.DEEP_DARK) {
                quarts[at + qy] = (byte) old;
            }
        }
    }

    void overlay(char[] blocks) {
        if (old == null) {
            return;
        }
        for (int c = 0; c < 256; c++) {
            System.arraycopy(old, c * 256, blocks, c * HEIGHT - MIN_Y, 256);
        }
    }

    static void replaceOldBedrock(char[] blocks) {
        for (int c = 0; c < 256; c++) {
            int at = c * HEIGHT - MIN_Y;
            for (int y = 0; y <= 4; y++) {
                if (blocks[at + y] == BlockCodes.BEDROCK) {
                    blocks[at + y] = (char) BlockCodes.DEEPSLATE;
                }
            }
        }
    }

    void applyBedrockMask(char[] blocks) {
        if (holes == null) {
            return;
        }
        for (int c = 0; c < 256; c++) {
            if (holes[c]) {
                java.util.Arrays.fill(blocks, c * HEIGHT, c * HEIGHT - MIN_Y, (char) BlockCodes.AIR);
            }
        }
    }
}
