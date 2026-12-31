package com.canoestudio.retrofuturegamedrops.camps;

import com.canoestudio.retrofuturecore.structure.TerrainAdaptation;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;

/**
 * The land's height where a levelled site ({@link TerrainAdaptation.Kind#PLATEAU}: RLCraft Dregora's cities and
 * towers, Recurrent Complex's planned structures) reshapes it: Caves &amp; Cliffs Backport levels the ground in a
 * site's footprint and ramps it back to its own height over the margin, after the bare terrain the heights come from.
 * A camp laid out on the bare heights there would float over the levelled ground or sink into it.
 *
 * <p>Mirrors the generator's plateau: the nearest site rules; across its margin the ground eases (smoothstep) from the
 * site's ground to the land's own, at full weight over the margin's inner half, then fading out.
 */
final class PlateauHeights {

    private static final double HOLD = 0.5D;
    private static final int OTHER_MARGIN = 24;

    private PlateauHeights() {
    }

    /** The bare heights with every plateau near each column applied; the bare heights where none is registered. */
    static IntBinaryOperator over(World world, IntBinaryOperator bare) {
        final List<TerrainAdaptation.Entry> plateaus = new ArrayList<TerrainAdaptation.Entry>();
        try {
            // Only a generator that shapes its terrain to structures (Caves & Cliffs Backport's 1.18) levels the land.
            com.canoestudio.retrofuturecore.terrain.ModernGeneration g = com.canoestudio.retrofuturecore.terrain.ModernGeneration.of(world);
            if (g == null || !g.generationVersion().startsWith("1.18")) {
                return bare;
            }
            for (TerrainAdaptation.Entry e : TerrainAdaptation.registered()) {
                // Sites on fixed ground only (Dregora's): Recurrent Complex's planned structures keep their distance from
                // camps through Structure Spacing, which asks whether a camp starts, so reading them here would loop.
                if (e.adaptation == TerrainAdaptation.Kind.PLATEAU && !e.kind.startsWith("reccomplex:")) {
                    plateaus.add(e);
                }
            }
        } catch (LinkageError e) {
            // A RetroFutureCore without plateaus: nothing levels the land.
            return bare;
        }
        if (plateaus.isEmpty()) {
            return bare;
        }
        final Map<Long, int[]> byChunk = new HashMap<Long, int[]>();
        return (x, z) -> {
            int h = bare.applyAsInt(x, z);
            long key = ((long) (x >> 4) << 32) ^ ((z >> 4) & 0xFFFFFFFFL);
            int[] sites = byChunk.get(key);
            if (sites == null) {
                sites = sites(world, plateaus, x >> 4, z >> 4);
                byChunk.put(key, sites);
            }
            double bestF = 2.0D;
            double bestW = 0.0D;
            int bestG = 0;
            for (int at = 0; at < sites.length; at += 6) {
                int m = sites[at + 5];
                int dx = Math.max(0, Math.max(sites[at] - x, x - sites[at + 2]));
                int dz = Math.max(0, Math.max(sites[at + 1] - z, z - sites[at + 3]));
                double r = Math.sqrt((double) dx * dx + (double) dz * dz);
                if (r >= m) {
                    continue;
                }
                double u = r / m;
                double f = u * u * (3.0D - 2.0D * u);
                if (f < bestF) {
                    double v = Math.max(0.0D, (u - HOLD) / (1.0D - HOLD));
                    bestF = f;
                    bestW = 1.0D - v * v * (3.0D - 2.0D * v);
                    bestG = sites[at + 4];
                }
            }
            if (bestF > 1.0D) {
                return h;
            }
            double target = bestG + (h - bestG) * bestF;
            return (int) Math.round(h + bestW * (target - h));
        };
    }

    /** The plateau pieces reaching a chunk: minX minZ maxX maxZ groundY margin, six ints each. */
    private static int[] sites(World world, List<TerrainAdaptation.Entry> plateaus, int cx, int cz) {
        final List<int[]> found = new ArrayList<int[]>();
        for (TerrainAdaptation.Entry e : plateaus) {
            try {
                e.planner.startsNear(world, cx, cz, start -> {
                    for (StructureComponent c : start.getComponents()) {
                        StructureBoundingBox b = c.getBoundingBox();
                        if (c instanceof TerrainAdaptation.PlateauPiece) {
                            TerrainAdaptation.PlateauPiece p = (TerrainAdaptation.PlateauPiece) c;
                            found.add(new int[] {b.minX, b.minZ, b.maxX, b.maxZ, p.groundY(), Math.max(1, p.margin())});
                        } else {
                            found.add(new int[] {b.minX, b.minZ, b.maxX, b.maxZ, b.minY, OTHER_MARGIN});
                        }
                    }
                });
            } catch (RuntimeException ignored) {
                // A site that cannot be laid out does not level the land either.
            }
        }
        int[] out = new int[found.size() * 6];
        for (int i = 0; i < found.size(); i++) {
            System.arraycopy(found.get(i), 0, out, i * 6, 6);
        }
        return out;
    }
}
