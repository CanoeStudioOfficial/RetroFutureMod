package com.canoestudio.retrofuturetrickytrials.chambers;

import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.terrain.TerrainHeights;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraftforge.event.terraingen.ChunkGeneratorEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.21's {@code terrain_adaptation: encapsulate} for a terrain that cannot add it to its own density (1.12.2's, and
 * Caves &amp; Cliffs' 1.18 generator, whose Beardifier has no encapsulate). 1.21.11's {@code Beardifier.compute}
 * gives every rigid chamber piece {@code getBuryContribution(dx / 2, dy / 2, dz / 2) * 0.8}, the distances outside
 * its box, and every junction {@code getBeardContribution * 0.4}; the terrain adds that to its density, so where a
 * chamber reaches the sea or a cave it is wrapped in rock rather than left open. Here the sum is added, exactly, to a
 * density read off the blocks already there, {@link #ROCK} for rock and minus it for open space (air or liquid), as
 * Wild Update Backport's ancient city beard does: open space within about five blocks of a piece becomes rock, and a
 * junction's slope carves a little rock away above its ground.
 *
 * <p>Without it, a chamber whose top rises above the sea bed (1.21's layouts reach 70 blocks above the start, which
 * 1.12.2's shallower world puts at the sea bed or above) stands bare in the water.
 */
public final class ChamberShell {

    /** {@code squeeze(1)}: 1/2 - 1/24, solid rock's final density. */
    static final double ROCK = 0.5 - 1.0 / 24.0;

    /** 1.21.11's BEARD_KERNEL: exp(-lengthSquared(x, y + 0.5, z) / 16), x, y and z -12..11, as floats. */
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

    private ChamberShell() {
    }

    /** Where a shell reads and writes blocks: the world, or a chunk's primer. */
    interface Blocks2 {
        IBlockState get(int x, int y, int z);

        void set(int x, int y, int z, IBlockState state);
    }

    /** @return true where the chunk generator is Caves &amp; Cliffs' 1.18 terrain, which has no 1.12 primer */
    static boolean modern(World world) {
        if (!(world instanceof WorldServer)) {
            return false;
        }
        Object generator = ((WorldServer) world).getChunkProvider().chunkGenerator;
        return generator != null && generator.getClass().getName().equals("com.canoestudio.retrofuturelushcave.terrain.ModernGenerator");
    }

    private static Boolean terrainEncapsulates;

    /** @return true where the 1.18 terrain's Beardifier encapsulates itself (an ENCAPSULATE effect), so nothing is left to do */
    static synchronized boolean terrainEncapsulates(World world) {
        if (!modern(world)) {
            return false;
        }
        if (terrainEncapsulates == null) {
            boolean found;
            try {
                // In terrain.core: looked for in terrain until 1.3.1, so the shell was built a second time, by hand.
                Class.forName("com.canoestudio.retrofuturelushcave.terrain.core.Beardifier", false, ChamberShell.class.getClassLoader())
                        .getField("ENCAPSULATE");
                found = true;
            } catch (ReflectiveOperationException | LinkageError e) {
                found = false;
            }
            terrainEncapsulates = found;
        }
        return terrainEncapsulates;
    }

    /**
     * 1.21.11's Beardifier sum at a block over chambers' pieces, every rigid one {@code encapsulate}, the junctions those
     * of its chunk's Beardifier (sources inside the chunk grown by 12, exclusive).
     */
    public static double density(List<? extends StructureComponent> components, int x, int y, int z) {
        List<int[]> rigids = new ArrayList<int[]>();
        List<int[]> junctions = new ArrayList<int[]>();
        collect(components, null, rigids, junctions);
        return compute(rigids, junctions, x, y, z);
    }

    /**
     * Wraps a chunk as 1.12.2's generator makes it (Forge's {@code ReplaceBiomeBlocks}, before the surface, the carvers
     * and decoration), the nearest 1.12 has to 1.21 adding it to the noise: the biome's surface then covers it as 1.21's
     * surface rules cover its rock.
     */
    public static final class PrimerShell {
        @SubscribeEvent
        public void replaceBiomeBlocks(ChunkGeneratorEvent.ReplaceBiomeBlocks event) {
            World world = event.getWorld();
            ChunkPrimer primer = event.getPrimer();
            if (world == null || world.isRemote || primer == null || world.provider.getDimension() != 0 || !ChambersContent.generates()
                    || modern(world) || WorldHeights.minY(world) < 0) {
                return;
            }
            ScatteredStructure s = ScatteredStructure.of(world, Structures.TRIAL_CHAMBERS);
            if (!(s instanceof TrialChambersStructure)) {
                return;
            }
            List<StructureComponent> pieces = new ArrayList<StructureComponent>();
            ((TrialChambersStructure) s).startsNear(world, event.getX(), event.getZ(), start -> pieces.addAll(start.getComponents()));
            if (pieces.isEmpty()) {
                return;
            }
            int bx = event.getX() << 4;
            int bz = event.getZ() << 4;
            wrap(pieces, new StructureBoundingBox(bx, 0, bz, bx + 15, 255, bz + 15), 1, 255, false, true, new Blocks2() {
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
    }

    /**
     * Wraps one populate area (x and z of {@code area}) in the world, for a terrain that neither encapsulates nor lets
     * this into its primer. Before the pieces are placed.
     */
    static void wrap(World world, List<StructureComponent> components, StructureBoundingBox area) {
        wrap(world, components, area, false);
    }

    /**
     * @return true where the chambers get their shell in the world, under the ground only: a world that goes below y 0
     *         on a 1.12 terrain (Caves &amp; Cliffs' extended height on Default, Biomes O' Plenty, RTG, OTG and the
     *         like), whose primer cannot reach under y 0, so {@link PrimerShell} leaves it
     */
    static boolean wrapsUnderGround(World world) {
        return !modern(world) && WorldHeights.minY(world) < 0;
    }

    /**
     * Wraps one populate area in the world, before the pieces are placed.
     *
     * @param underGround as {@link #wrap(List, StructureBoundingBox, int, int, boolean, boolean, Blocks2)}'s: caves and
     *        aquifers round a buried chamber are closed, the sea and the air over the ground never are
     */
    static void wrap(World world, List<StructureComponent> components, StructureBoundingBox area, boolean underGround) {
        wrap(world, components, area, underGround, false);
    }

    /**
     * Closes again, in the world, the shell a carver cut open to the sky (a ravine or a cave mouth in a 0-255 1.12
     * terrain, whose shell went into the primer before its carvers ran): seed 1013's ravine at 814,1214 left a chamber's
     * roof bare on its floor. Before the pieces are placed.
     */
    static void reclose(World world, List<StructureComponent> components, StructureBoundingBox area) {
        if (TerrainHeights.forWorld(world) != null) {
            wrap(world, components, area, true, true);
        }
    }

    private static void wrap(World world, List<StructureComponent> components, StructureBoundingBox area, boolean underGround, boolean carvedOnly) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        wrap(components, area, WorldHeights.minY(world) + 1, WorldHeights.maxYExclusive(world) - 1, WorldHeights.minY(world) < 0, underGround,
                underGround ? TerrainHeights.forWorld(world) : null, carvedOnly, new Blocks2() {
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

    private static void collect(List<? extends StructureComponent> components, StructureBoundingBox area, List<int[]> rigids, List<int[]> junctions) {
        for (StructureComponent c : components) {
            StructureBoundingBox b = c.getBoundingBox();
            if (area != null && (b.maxX + 12 < area.minX || b.minX - 12 > area.maxX || b.maxZ + 12 < area.minZ || b.minZ - 12 > area.maxZ)) {
                continue;
            }
            if (c instanceof ChamberPiece) {
                ChamberPiece piece = (ChamberPiece) c;
                if (piece.rigid()) {
                    rigids.add(new int[] {b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ});
                }
                int[] j = piece.junctions();
                for (int n = 0; n < j.length; n += 3) {
                    junctions.add(new int[] {j[n], j[n + 1], j[n + 2]});
                }
            } else {
                rigids.add(new int[] {b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ});
            }
        }
    }

    private static Block deepslate;
    private static boolean deepslateLooked;

    /** 1.21's rock at a height: deepslate below y 0 in a world that goes that deep (where there is any), else stone. */
    private static IBlockState rock(boolean extended, int y) {
        if (extended && y < 0) {
            if (!deepslateLooked) {
                deepslateLooked = true;
                Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("retrofuturelushcave", "deepslate"));
                deepslate = b == Blocks.AIR ? null : b;
            }
            if (deepslate != null) {
                return deepslate.getDefaultState();
            }
        }
        return Blocks.STONE.getDefaultState();
    }

    /**
     * @param underGround fill only open space under a column's highest solid block (caves, overhangs), never the sea
     *        or the air over the ground: in a world that starts at y 0 the layout is buried so its shell is under the
     *        ground ({@link TrialChambersStructure#bury}), and where the terrain differs from that prediction the
     *        rock would otherwise stand in the sea as a grassy island, as 1.21's never does
     */
    static void wrap(List<StructureComponent> components, StructureBoundingBox area, int minY, int maxY, boolean extended, boolean underGround,
            Blocks2 blocks) {
        wrap(components, area, minY, maxY, extended, underGround, null, false, blocks);
    }

    /**
     * @param bare where not null (the world, after the carvers), a column the shell reaches over its ground that a
     *        carver cut under the bare terrain's ground, dry, is filled up to the bare terrain's ground, as the primer
     *        or the noise had it: {@link TrialChambersStructure#bury} keeps the shell under the bare ground, and a
     *        ravine through it otherwise left the chambers' roof open to the sky. Asked only for such a column
     * @param carvedOnly only the open space over such a column's ground (the rest was wrapped in the primer)
     */
    static void wrap(List<StructureComponent> components, StructureBoundingBox area, int minY, int maxY, boolean extended, boolean underGround,
            TerrainHeights bare, boolean carvedOnly, Blocks2 blocks) {
        List<int[]> rigids = new ArrayList<int[]>();
        List<int[]> junctions = new ArrayList<int[]>();
        collect(components, area, rigids, junctions);
        if (rigids.isEmpty() && junctions.isEmpty()) {
            return;
        }
        int lowY = Integer.MAX_VALUE;
        int highY = Integer.MIN_VALUE;
        for (int[] r : rigids) {
            lowY = Math.min(lowY, r[1] - 11);
            highY = Math.max(highY, r[4] + 11);
        }
        for (int[] j : junctions) {
            lowY = Math.min(lowY, j[1] - 12);
            highY = Math.max(highY, j[1] + 11);
        }
        lowY = Math.max(lowY, minY);
        highY = Math.min(highY, maxY);
        IBlockState air = Blocks.AIR.getDefaultState();
        // Per column, only the pieces and junctions that can add anything there ({@link #compute} gives exactly 0 for
        // the rest), in their order, so every sum is the same double: the chunk's whole list for every block of every
        // column was 1.5% of the server thread flying into new chunks (2026-12-01 Spark profile).
        List<int[]> colRigids = new ArrayList<int[]>(rigids.size());
        List<int[]> colJunctions = new ArrayList<int[]>(junctions.size());
        for (int x = area.minX; x <= area.maxX; x++) {
            for (int z = area.minZ; z <= area.maxZ; z++) {
                column(rigids, junctions, x, z, colRigids, colJunctions);
                if (colRigids.isEmpty() && colJunctions.isEmpty()) {
                    continue;
                }
                int ground = Integer.MAX_VALUE;
                if (underGround) {
                    ground = maxY;
                    while (ground > minY && notGround(blocks.get(x, ground, z))) {
                        ground--;
                    }
                }
                int fill = ground;
                boolean asked = bare == null;
                for (int y = lowY; y <= highY; y++) {
                    double shell = compute(colRigids, colJunctions, x, y, z);
                    if (shell == 0.0D) {
                        continue;
                    }
                    IBlockState s = blocks.get(x, y, z);
                    if (s.getBlock() == Blocks.BEDROCK || ChamberPiece.cannotReplace().contains(s.getBlock())) {
                        continue;
                    }
                    Material m = s.getMaterial();
                    boolean open = m == Material.AIR || m.isLiquid();
                    if (open && shell - ROCK > 0.0D && y >= fill && !asked) {
                        // The shell reaches over this column's ground: carved there, unless under water (a sea bed the
                        // prediction puts a little high would get an island).
                        asked = true;
                        int floor = bare.floor(x, z);
                        if (floor > fill && blocks.get(x, ground + 1, z).getMaterial() != Material.WATER) {
                            fill = floor;
                        }
                    }
                    if (open && shell - ROCK > 0.0D && y < fill && (!carvedOnly || y > ground)) {
                        blocks.set(x, y, z, rock(extended, y));
                    } else if (!open && ROCK + shell < 0.0D && !carvedOnly) {
                        blocks.set(x, y, z, air);
                    }
                }
            }
        }
    }

    /** Told, for each column a layout reaches, how high it reaches there. */
    public interface ColumnTops {
        /**
         * @param pieceTop the highest block of a piece over the column, or {@link Integer#MIN_VALUE}
         * @param shellTop the highest block the shell would make rock if open space reached it (a piece's own blocks
         *        included), or {@link Integer#MIN_VALUE}
         */
        void column(int x, int z, int pieceTop, int shellTop);
    }

    /** Lets {@link #columns} skip a column whose reach cannot matter. */
    public interface ColumnFilter {
        /** @param bound the highest any piece or shell of the layout could reach over the column */
        boolean skip(int x, int z, int bound);
    }

    /**
     * Every column within the shell's reach of a layout, where it is now: the highest piece block and the highest
     * block {@link #wrap} would make rock in open space (the sum over {@link #ROCK}).
     */
    public static void columns(List<? extends StructureComponent> components, ColumnFilter filter, ColumnTops out) {
        List<int[]> rigids = new ArrayList<int[]>();
        List<int[]> junctions = new ArrayList<int[]>();
        List<int[]> boxes = new ArrayList<int[]>();
        collect(components, null, rigids, junctions);
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (StructureComponent c : components) {
            StructureBoundingBox b = c.getBoundingBox();
            boxes.add(new int[] {b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ});
            minX = Math.min(minX, b.minX - 12);
            minZ = Math.min(minZ, b.minZ - 12);
            maxX = Math.max(maxX, b.maxX + 12);
            maxZ = Math.max(maxZ, b.maxZ + 12);
        }
        if (boxes.isEmpty()) {
            return;
        }
        List<int[]> rr = new ArrayList<int[]>();
        List<int[]> jj = new ArrayList<int[]>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                rr.clear();
                jj.clear();
                int bound = Integer.MIN_VALUE, low = Integer.MAX_VALUE;
                for (int[] r : rigids) {
                    // bury() is 0 at 12 blocks or more out on x or z alone.
                    if (x > r[0] - 12 && x < r[3] + 12 && z > r[2] - 12 && z < r[5] + 12) {
                        rr.add(r);
                        bound = Math.max(bound, r[4] + 11);
                        low = Math.min(low, r[1] - 11);
                    }
                }
                int cx = x >> 4 << 4, cz = z >> 4 << 4;
                for (int[] j : junctions) {
                    if (j[0] > cx - 12 && j[2] > cz - 12 && j[0] < cx + 15 + 12 && j[2] < cz + 15 + 12
                            && Math.abs(x - j[0]) < 12 && Math.abs(z - j[2]) < 12) {
                        jj.add(j);
                        bound = Math.max(bound, j[1] + 11);
                        low = Math.min(low, j[1] - 12);
                    }
                }
                int pieceTop = Integer.MIN_VALUE;
                for (int[] b : boxes) {
                    if (x >= b[0] && x <= b[3] && z >= b[2] && z <= b[5]) {
                        pieceTop = Math.max(pieceTop, b[4]);
                    }
                }
                bound = Math.max(bound, pieceTop);
                if (bound == Integer.MIN_VALUE || (filter != null && filter.skip(x, z, bound))) {
                    continue;
                }
                int shellTop = pieceTop;
                for (int y = bound; y > Math.max(low, pieceTop) - 1 && y > shellTop; y--) {
                    if (compute(rr, jj, x, y, z) - ROCK > 0.0D) {
                        shellTop = y;
                        break;
                    }
                }
                out.column(x, z, pieceTop, shellTop);
            }
        }
    }

    private static boolean open(IBlockState s) {
        Material m = s.getMaterial();
        return m == Material.AIR || m.isLiquid();
    }

    /**
     * Open space, or what stands on the ground rather than being it (trees, plants, snow): in a primer there is only
     * rock, water and air, so this is {@link #open} there; in the world a tree's crown is not the ground under it.
     */
    private static boolean notGround(IBlockState s) {
        if (open(s)) {
            return true;
        }
        Material m = s.getMaterial();
        return m == Material.LEAVES || m == Material.WOOD || m == Material.PLANTS || m == Material.VINE || m == Material.SNOW
                || m == Material.CACTUS || m == Material.GOURD || m == Material.WEB || m == Material.CORAL || m == Material.ICE;
    }

    /**
     * The rigid pieces and junctions of the lists that can add to {@link #compute} anywhere in column (x, z), in their
     * order: for the rest it adds exactly 0 there (a piece 12 or more blocks away on an axis is 6 or more in bury's
     * halved distance; a junction outside its 24-block kernel, or outside the column's chunk grown by 12).
     */
    static void column(List<int[]> rigids, List<int[]> junctions, int x, int z, List<int[]> colRigids, List<int[]> colJunctions) {
        colRigids.clear();
        colJunctions.clear();
        for (int[] r : rigids) {
            if (Math.max(r[0] - x, x - r[3]) < 12 && Math.max(r[2] - z, z - r[5]) < 12) {
                colRigids.add(r);
            }
        }
        int cx = x >> 4 << 4;
        int cz = z >> 4 << 4;
        for (int[] j : junctions) {
            if (j[0] > cx - 12 && j[2] > cz - 12 && j[0] < cx + 15 + 12 && j[2] < cz + 15 + 12
                    && x - j[0] >= -12 && x - j[0] < 12 && z - j[2] >= -12 && z - j[2] < 12) {
                colJunctions.add(j);
            }
        }
    }

    /** For the self-test: {@link #collect} over a whole layout. */
    static void sources(List<? extends StructureComponent> components, List<int[]> rigids, List<int[]> junctions) {
        collect(components, null, rigids, junctions);
    }

    /** 1.21.11's {@code Beardifier.compute} at a block: every rigid piece ENCAPSULATE, then the junctions. */
    static double compute(List<int[]> rigids, List<int[]> junctions, int x, int y, int z) {
        double d = 0.0D;
        for (int[] r : rigids) {
            int dx = Math.max(0, Math.max(r[0] - x, x - r[3]));
            int dz = Math.max(0, Math.max(r[2] - z, z - r[5]));
            int dy = Math.max(0, Math.max(r[1] - y, y - r[4]));
            d += bury((double) dx / 2.0D, (double) dy / 2.0D, (double) dz / 2.0D) * 0.8D;
        }
        int cx = x >> 4 << 4;
        int cz = z >> 4 << 4;
        for (int[] j : junctions) {
            if (j[0] > cx - 12 && j[2] > cz - 12 && j[0] < cx + 15 + 12 && j[2] < cz + 15 + 12) {
                int dy = y - j[1];
                d += beard(x - j[0], dy, z - j[2], dy) * 0.4D;
            }
        }
        return d;
    }

    /** 1.21.11's {@code getBuryContribution}: {@code clampedMap(length, 0, 6, 1, 0)}. */
    static double bury(double x, double y, double z) {
        double len = Math.sqrt(x * x + y * y + z * z);
        return len >= 6.0D ? 0.0D : 1.0D - len / 6.0D;
    }

    /** 1.21.11's {@code getBeardContribution}. */
    static double beard(int x, int y, int z, int yToGround) {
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

    /** {@code Mth.fastInvSqrt}. */
    private static double fastInvSqrt(double v) {
        double half = 0.5D * v;
        long i = Double.doubleToRawLongBits(v);
        i = 6910469410427058090L - (i >> 1);
        v = Double.longBitsToDouble(i);
        return v * (1.5D - half * v * v);
    }
}
