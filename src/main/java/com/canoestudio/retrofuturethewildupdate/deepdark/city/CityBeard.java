package com.canoestudio.retrofuturethewildupdate.deepdark.city;

import com.canoestudio.retrofuturethewildupdate.deepdark.DeepDark;
import com.canoestudio.retrofuturethewildupdate.deepdark.DeepDarkContent;
import com.canoestudio.retrofuturethewildupdate.sculk.BlockSculkVein;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;

import java.util.ArrayList;
import java.util.List;

public final class CityBeard {

    static final double ROCK = 0.5 - 1.0 / 24.0;

    private static final float[] KERNEL = new float[24 * 24 * 24];

    static {
        for (int i = 0; i < 24; i++) {
            for (int j = 0; j < 24; j++) {
                for (int k = 0; k < 24; k++) {
                    double x = j - 12;
                    double y = (double) (k - 12) + 0.5D;
                    double z = i - 12;
                    KERNEL[i * 24 * 24 + j * 24 + k] = (float) Math.pow(Math.E, -(x * x + y * y + z * z) / 16.0D);
                }
            }
        }
    }

    private CityBeard() {
    }

    public static double density(List<? extends StructureComponent> components, int x, int y, int z) {
        List<int[]> rigids = new ArrayList<int[]>();
        List<int[]> junctions = new ArrayList<int[]>();
        for (StructureComponent c : components) {
            if (c instanceof CityPiece) {
                CityPiece piece = (CityPiece) c;
                StructureBoundingBox b = piece.getBoundingBox();
                if (piece.rigid()) {
                    rigids.add(new int[] {b.minX, b.minY + piece.groundLevelDelta(), b.minZ, b.maxX, b.maxY, b.maxZ});
                }
                int[] j = piece.junctions();
                for (int n = 0; n < j.length; n += 3) {
                    junctions.add(new int[] {j[n], j[n + 1], j[n + 2]});
                }
            }
        }
        return compute(rigids, junctions, x, y, z);
    }

    interface Blocks2 {
        IBlockState get(int x, int y, int z);

        void set(int x, int y, int z, IBlockState state);
    }

    public static void carvePrimer(World world, ChunkPrimer primer, int chunkX, int chunkZ, List<StructureComponent> components) {
        int bx = chunkX << 4;
        int bz = chunkZ << 4;
        StructureBoundingBox chunk = new StructureBoundingBox(bx, 0, bz, bx + 15, 255, bz + 15);
        carve(components, chunk, 0, 255, new Blocks2() {
            @Override
            public IBlockState get(int x, int y, int z) {
                return primer.getBlockState(x - bx, y, z - bz);
            }

            @Override
            public void set(int x, int y, int z, IBlockState state) {
                primer.setBlockState(x - bx, y, z - bz, state);
            }
        });
    }

    static void carve(World world, List<StructureComponent> components, StructureBoundingBox chunk) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        carve(components, chunk, DeepDark.minY(world) + 1, DeepDark.maxYExclusive(world) - 1, new Blocks2() {
            @Override
            public IBlockState get(int x, int y, int z) {
                return world.getBlockState(p.setPos(x, y, z));
            }

            @Override
            public void set(int x, int y, int z, IBlockState state) {
                world.setBlockState(p.setPos(x, y, z), state, 2);
            }
        });
    }

    private static void carve(List<StructureComponent> components, StructureBoundingBox chunk, int minY, int maxY, Blocks2 blocks) {
        List<int[]> rigids = new ArrayList<int[]>();
        List<int[]> junctions = new ArrayList<int[]>();
        int lowY = Integer.MAX_VALUE;
        int highY = Integer.MIN_VALUE;
        for (StructureComponent c : components) {
            if (!(c instanceof CityPiece)) {
                continue;
            }
            CityPiece piece = (CityPiece) c;
            StructureBoundingBox b = piece.getBoundingBox();
            if (b.maxX + 12 < chunk.minX || b.minX - 12 > chunk.maxX || b.maxZ + 12 < chunk.minZ || b.minZ - 12 > chunk.maxZ) {
                continue;
            }
            if (piece.rigid()) {
                int ground = b.minY + piece.groundLevelDelta();
                rigids.add(new int[] {b.minX, ground, b.minZ, b.maxX, b.maxY, b.maxZ});
                lowY = Math.min(lowY, Math.min(ground, b.maxY) - 11);
                highY = Math.max(highY, Math.max(ground, b.maxY) + 11);
            }
            int[] j = piece.junctions();
            for (int n = 0; n < j.length; n += 3) {
                junctions.add(new int[] {j[n], j[n + 1], j[n + 2]});
                lowY = Math.min(lowY, j[n + 1] - 12);
                highY = Math.max(highY, j[n + 1] + 11);
            }
        }
        if (rigids.isEmpty() && junctions.isEmpty()) {
            return;
        }
        lowY = Math.max(lowY, minY);
        highY = Math.min(highY, maxY);
        IBlockState air = Blocks.AIR.getDefaultState();
        IBlockState fill = DeepDarkContent.fillBlock();
        for (int x = chunk.minX; x <= chunk.maxX; x++) {
            for (int z = chunk.minZ; z <= chunk.maxZ; z++) {
                for (int y = lowY; y <= highY; y++) {
                    double beard = compute(rigids, junctions, x, y, z);
                    if (beard == 0.0D) {
                        continue;
                    }
                    IBlockState s = blocks.get(x, y, z);
                    // Veins a neighbor's decoration grew in the cavern already carved (the primer's) stay.
                    if (CityProcessors.cannotReplace(s.getBlock()) || BlockSculkVein.isVein(s)) {
                        continue;
                    }
                    Material m = s.getMaterial();
                    boolean open = m == Material.AIR || m.isLiquid();
                    if (ROCK + beard < 0.0D && m != Material.AIR) {
                        // Rock, or liquid 1.12.2 left in the cavern: 26.3's beard is in the noise, before any liquid.
                        blocks.set(x, y, z, air);
                    } else if (open && beard - ROCK > 0.0D && s != fill) {
                        blocks.set(x, y, z, fill);
                    }
                }
            }
        }
    }

    static double compute(List<int[]> rigids, List<int[]> junctions, int x, int y, int z) {
        double d = 0.0D;
        for (int[] r : rigids) {
            int dx = Math.max(0, Math.max(r[0] - x, x - r[3]));
            int dz = Math.max(0, Math.max(r[2] - z, z - r[5]));
            int toGround = y - r[1];
            int dy = Math.max(0, Math.max(r[1] - y, y - r[4]));
            d += contribution(dx, dy, dz, toGround) * 0.8D;
        }
        int cx = x >> 4 << 4;
        int cz = z >> 4 << 4;
        for (int[] j : junctions) {
            if (j[0] > cx - 12 && j[2] > cz - 12 && j[0] < cx + 15 + 12 && j[2] < cz + 15 + 12) {
                int dy = y - j[1];
                d += contribution(x - j[0], dy, z - j[2], dy) * 0.4D;
            }
        }
        return d;
    }

    static double contribution(int x, int y, int z, int yToGround) {
        int i = x + 12;
        int j = y + 12;
        int k = z + 12;
        if (i < 0 || i >= 24 || j < 0 || j >= 24 || k < 0 || k >= 24) {
            return 0.0D;
        }
        double d = (double) yToGround + 0.5D;
        double e = (double) x * (double) x + d * d + (double) z * (double) z;
        double f = -d * fastInvSqrt(e / 2.0D) / 2.0D;
        return f * (double) KERNEL[k * 24 * 24 + i * 24 + j];
    }

    private static double fastInvSqrt(double v) {
        double half = 0.5D * v;
        long i = Double.doubleToRawLongBits(v);
        i = 6910469410427058090L - (i >> 1);
        v = Double.longBitsToDouble(i);
        return v * (1.5D - half * v * v);
    }
}
