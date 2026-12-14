package com.canoestudio.retrofuturecore.shape;

import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Shape {

    static final double EPSILON = 1.0E-7;

    final double[] xs;
    final double[] ys;
    final double[] zs;
    final boolean[] cells;
    final int nx;
    final int ny;
    final int nz;

    private volatile List<AxisAlignedBB> boxes;
    private final AxisAlignedBB bounds;

    static final Shape EMPTY = new Shape(new double[0], new double[0], new double[0], new boolean[0]);

    private Shape(double[] xs, double[] ys, double[] zs, boolean[] cells) {
        this.xs = xs;
        this.ys = ys;
        this.zs = zs;
        this.cells = cells;
        this.nx = Math.max(0, xs.length - 1);
        this.ny = Math.max(0, ys.length - 1);
        this.nz = Math.max(0, zs.length - 1);
        this.bounds = this.nx == 0 ? null
                : new AxisAlignedBB(xs[0], ys[0], zs[0], xs[this.nx], ys[this.ny], zs[this.nz]);
    }

    static Shape of(double[] xs, double[] ys, double[] zs, boolean[] cells) {
        Grid g = new Grid(xs, ys, zs, cells);
        for (int axis = 0; axis < 3; axis++) {
            g = g.simplify(axis);
            if (g == null) {
                return EMPTY;
            }
        }
        return new Shape(g.c[0], g.c[1], g.c[2], g.cells);
    }

    // ---- queries

    public boolean isEmpty() {
        return this.nx == 0;
    }

    @Nullable
    public AxisAlignedBB bounds() {
        return this.bounds;
    }

    public List<AxisAlignedBB> toBoxes() {
        List<AxisAlignedBB> b = this.boxes;
        if (b == null) {
            b = Collections.unmodifiableList(mergeBoxes());
            this.boxes = b;
        }
        return b;
    }

    public boolean contains(double x, double y, double z) {
        int i = find(this.xs, x);
        int j = find(this.ys, y);
        int k = find(this.zs, z);
        return i >= 0 && j >= 0 && k >= 0 && filled(i, j, k);
    }

    public boolean isFaceFull(EnumFacing face) {
        if (isEmpty()) {
            return false;
        }
        int axis = face.getAxis().ordinal();
        double[] own = coords(axis);
        boolean positive = face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        if (positive ? Math.abs(own[own.length - 1] - 1.0) > EPSILON : Math.abs(own[0]) > EPSILON) {
            return false;
        }
        for (int other = 0; other < 3; other++) {
            if (other != axis) {
                double[] c = coords(other);
                if (Math.abs(c[0]) > EPSILON || Math.abs(c[c.length - 1] - 1.0) > EPSILON) {
                    return false;
                }
            }
        }
        int slab = positive ? own.length - 2 : 0;
        for (int i = 0; i < this.nx; i++) {
            for (int j = 0; j < this.ny; j++) {
                for (int k = 0; k < this.nz; k++) {
                    int s = axis == 0 ? i : axis == 1 ? j : k;
                    if (s == slab && !filled(i, j, k)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public BlockFaceShape faceShape(EnumFacing face) {
        return isFaceFull(face) ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }

    @Nullable
    public RayTraceResult clip(Vec3d start, Vec3d end, BlockPos pos) {
        if (isEmpty()) {
            return null;
        }
        Vec3d from = start.subtract(pos.getX(), pos.getY(), pos.getZ());
        Vec3d to = end.subtract(pos.getX(), pos.getY(), pos.getZ());
        List<AxisAlignedBB> list = toBoxes();
        RayTraceResult best = null;
        double bestDist = Double.MAX_VALUE;
        int bestIndex = -1;
        for (int n = 0; n < list.size(); n++) {
            RayTraceResult hit = list.get(n).calculateIntercept(from, to);
            if (hit != null) {
                double d = hit.hitVec.squareDistanceTo(from);
                if (d < bestDist) {
                    bestDist = d;
                    best = hit;
                    bestIndex = n;
                }
            }
        }
        if (best == null) {
            return null;
        }
        RayTraceResult result = new RayTraceResult(best.hitVec.add(pos.getX(), pos.getY(), pos.getZ()), best.sideHit, pos);
        result.subHit = bestIndex;
        return result;
    }

    public void addBoxes(BlockPos pos, AxisAlignedBB area, List<AxisAlignedBB> out) {
        for (AxisAlignedBB box : toBoxes()) {
            AxisAlignedBB placed = box.offset(pos);
            if (area.intersects(placed)) {
                out.add(placed);
            }
        }
    }

    public interface EdgeConsumer {
        void accept(double x1, double y1, double z1, double x2, double y2, double z2);
    }

    public void forAllEdges(EdgeConsumer out) {
        if (isEmpty()) {
            return;
        }
        // Lines along x: at each (y, z) grid line, the four cells round it.
        for (int j = 0; j <= this.ny; j++) {
            for (int k = 0; k <= this.nz; k++) {
                int start = -1;
                for (int i = 0; i <= this.nx; i++) {
                    boolean edge = i < this.nx && isEdge(filled(i, j - 1, k - 1), filled(i, j - 1, k), filled(i, j, k - 1), filled(i, j, k));
                    if (edge && start < 0) {
                        start = i;
                    } else if (!edge && start >= 0) {
                        out.accept(this.xs[start], this.ys[j], this.zs[k], this.xs[i], this.ys[j], this.zs[k]);
                        start = -1;
                    }
                }
            }
        }
        // Lines along y.
        for (int i = 0; i <= this.nx; i++) {
            for (int k = 0; k <= this.nz; k++) {
                int start = -1;
                for (int j = 0; j <= this.ny; j++) {
                    boolean edge = j < this.ny && isEdge(filled(i - 1, j, k - 1), filled(i - 1, j, k), filled(i, j, k - 1), filled(i, j, k));
                    if (edge && start < 0) {
                        start = j;
                    } else if (!edge && start >= 0) {
                        out.accept(this.xs[i], this.ys[start], this.zs[k], this.xs[i], this.ys[j], this.zs[k]);
                        start = -1;
                    }
                }
            }
        }
        // Lines along z.
        for (int i = 0; i <= this.nx; i++) {
            for (int j = 0; j <= this.ny; j++) {
                int start = -1;
                for (int k = 0; k <= this.nz; k++) {
                    boolean edge = k < this.nz && isEdge(filled(i - 1, j - 1, k), filled(i - 1, j, k), filled(i, j - 1, k), filled(i, j, k));
                    if (edge && start < 0) {
                        start = k;
                    } else if (!edge && start >= 0) {
                        out.accept(this.xs[i], this.ys[j], this.zs[start], this.xs[i], this.ys[j], this.zs[k]);
                        start = -1;
                    }
                }
            }
        }
    }

    private static boolean isEdge(boolean a, boolean b, boolean c, boolean d) {
        int count = (a ? 1 : 0) + (b ? 1 : 0) + (c ? 1 : 0) + (d ? 1 : 0);
        if (count == 1 || count == 3) {
            return true;
        }
        // Two filled: an edge only when they touch at the line alone (diagonal).
        return count == 2 && a == d;
    }

    // ---- transforms (each returns a new shape)

    public Shape move(double dx, double dy, double dz) {
        if (isEmpty()) {
            return this;
        }
        return of(shift(this.xs, dx), shift(this.ys, dy), shift(this.zs, dz), this.cells.clone());
    }

    public Shape rotate(net.minecraft.util.Rotation rotation) {
        switch (rotation) {
            case CLOCKWISE_90:
                return map(b -> new AxisAlignedBB(1 - b.maxZ, b.minY, b.minX, 1 - b.minZ, b.maxY, b.maxX));
            case CLOCKWISE_180:
                return map(b -> new AxisAlignedBB(1 - b.maxX, b.minY, 1 - b.maxZ, 1 - b.minX, b.maxY, 1 - b.minZ));
            case COUNTERCLOCKWISE_90:
                return map(b -> new AxisAlignedBB(b.minZ, b.minY, 1 - b.maxX, b.maxZ, b.maxY, 1 - b.minX));
            default:
                return this;
        }
    }

    public Shape mirror(net.minecraft.util.Mirror mirror) {
        switch (mirror) {
            case LEFT_RIGHT:
                return map(b -> new AxisAlignedBB(b.minX, b.minY, 1 - b.maxZ, b.maxX, b.maxY, 1 - b.minZ));
            case FRONT_BACK:
                return map(b -> new AxisAlignedBB(1 - b.maxX, b.minY, b.minZ, 1 - b.minX, b.maxY, b.maxZ));
            default:
                return this;
        }
    }

    public Shape facing(EnumFacing to) {
        switch (to) {
            case NORTH:
                return this;
            case EAST:
                return rotate(net.minecraft.util.Rotation.CLOCKWISE_90);
            case SOUTH:
                return rotate(net.minecraft.util.Rotation.CLOCKWISE_180);
            case WEST:
                return rotate(net.minecraft.util.Rotation.COUNTERCLOCKWISE_90);
            case UP:
                return map(b -> new AxisAlignedBB(b.minX, 1 - b.maxZ, b.minY, b.maxX, 1 - b.minZ, b.maxY));
            default:
                return map(b -> new AxisAlignedBB(b.minX, b.minZ, 1 - b.maxY, b.maxX, b.maxZ, 1 - b.minY));
        }
    }

    interface BoxMap {
        AxisAlignedBB apply(AxisAlignedBB box);
    }

    Shape map(BoxMap f) {
        if (isEmpty()) {
            return this;
        }
        List<AxisAlignedBB> mapped = new ArrayList<AxisAlignedBB>();
        for (AxisAlignedBB b : toBoxes()) {
            mapped.add(f.apply(b));
        }
        return Shapes.fromBoxes(mapped);
    }

    // ---- grid access

    boolean filled(int i, int j, int k) {
        return i >= 0 && j >= 0 && k >= 0 && i < this.nx && j < this.ny && k < this.nz && this.cells[(i * this.ny + j) * this.nz + k];
    }

    double[] coords(int axis) {
        return axis == 0 ? this.xs : axis == 1 ? this.ys : this.zs;
    }

    static int find(double[] c, double v) {
        if (c.length < 2 || v < c[0] || v >= c[c.length - 1]) {
            return -1;
        }
        int lo = 0;
        int hi = c.length - 2;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (c[mid] <= v) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    private static double[] shift(double[] c, double d) {
        double[] out = new double[c.length];
        for (int i = 0; i < c.length; i++) {
            out[i] = c[i] + d;
        }
        return out;
    }

    private List<AxisAlignedBB> mergeBoxes() {
        List<AxisAlignedBB> out = new ArrayList<AxisAlignedBB>();
        if (isEmpty()) {
            return out;
        }
        boolean[] used = new boolean[this.cells.length];
        for (int i = 0; i < this.nx; i++) {
            for (int j = 0; j < this.ny; j++) {
                for (int k = 0; k < this.nz; k++) {
                    if (!free(used, i, j, k)) {
                        continue;
                    }
                    int k2 = k + 1;
                    while (k2 < this.nz && free(used, i, j, k2)) {
                        k2++;
                    }
                    int j2 = j + 1;
                    while (j2 < this.ny && rowFree(used, i, j2, k, k2)) {
                        j2++;
                    }
                    int i2 = i + 1;
                    while (i2 < this.nx && layerFree(used, i2, j, j2, k, k2)) {
                        i2++;
                    }
                    for (int a = i; a < i2; a++) {
                        for (int b = j; b < j2; b++) {
                            for (int c = k; c < k2; c++) {
                                used[(a * this.ny + b) * this.nz + c] = true;
                            }
                        }
                    }
                    out.add(new AxisAlignedBB(this.xs[i], this.ys[j], this.zs[k], this.xs[i2], this.ys[j2], this.zs[k2]));
                }
            }
        }
        return out;
    }

    private boolean free(boolean[] used, int i, int j, int k) {
        int n = (i * this.ny + j) * this.nz + k;
        return this.cells[n] && !used[n];
    }

    private boolean rowFree(boolean[] used, int i, int j, int k1, int k2) {
        for (int k = k1; k < k2; k++) {
            if (!free(used, i, j, k)) {
                return false;
            }
        }
        return true;
    }

    private boolean layerFree(boolean[] used, int i, int j1, int j2, int k1, int k2) {
        for (int j = j1; j < j2; j++) {
            if (!rowFree(used, i, j, k1, k2)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Shape)) {
            return false;
        }
        Shape s = (Shape) o;
        return near(this.xs, s.xs) && near(this.ys, s.ys) && near(this.zs, s.zs) && Arrays.equals(this.cells, s.cells);
    }

    private static boolean near(double[] a, double[] b) {
        if (a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            if (Math.abs(a[i] - b[i]) > EPSILON) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(this.cells) * 31 + this.nx * 961 + this.ny * 31 + this.nz;
    }

    @Override
    public String toString() {
        return isEmpty() ? "Shape[empty]" : "Shape" + toBoxes();
    }

    private static final class Grid {
        final double[][] c;
        final boolean[] cells;
        final int[] n;

        Grid(double[] xs, double[] ys, double[] zs, boolean[] cells) {
            this.c = new double[][] {xs, ys, zs};
            this.cells = cells;
            this.n = new int[] {Math.max(0, xs.length - 1), Math.max(0, ys.length - 1), Math.max(0, zs.length - 1)};
        }

        boolean get(int[] at) {
            return this.cells[(at[0] * this.n[1] + at[1]) * this.n[2] + at[2]];
        }

        boolean[] slab(int axis, int s) {
            int a = (axis + 1) % 3;
            int b = (axis + 2) % 3;
            boolean[] out = new boolean[this.n[a] * this.n[b]];
            int[] at = new int[3];
            at[axis] = s;
            int p = 0;
            for (int u = 0; u < this.n[a]; u++) {
                for (int v = 0; v < this.n[b]; v++) {
                    at[a] = u;
                    at[b] = v;
                    out[p++] = get(at);
                }
            }
            return out;
        }

        @Nullable
        Grid simplify(int axis) {
            int count = this.n[axis];
            if (count == 0 || this.n[0] * this.n[1] * this.n[2] == 0) {
                return null;
            }
            boolean[][] slabs = new boolean[count][];
            for (int s = 0; s < count; s++) {
                slabs[s] = slab(axis, s);
            }
            int first = 0;
            while (first < count && empty(slabs[first])) {
                first++;
            }
            if (first == count) {
                return null;
            }
            int last = count - 1;
            while (empty(slabs[last])) {
                last--;
            }
            List<Integer> kept = new ArrayList<Integer>();
            List<Double> coords = new ArrayList<Double>();
            coords.add(this.c[axis][first]);
            for (int s = first; s <= last; s++) {
                if (!kept.isEmpty() && Arrays.equals(slabs[kept.get(kept.size() - 1)], slabs[s])) {
                    coords.set(coords.size() - 1, this.c[axis][s + 1]);
                } else {
                    kept.add(s);
                    coords.add(this.c[axis][s + 1]);
                }
            }
            if (kept.size() == count) {
                return this;
            }
            double[] nc = new double[coords.size()];
            for (int i = 0; i < nc.length; i++) {
                nc[i] = coords.get(i);
            }
            int[] nn = this.n.clone();
            nn[axis] = kept.size();
            boolean[] cells = new boolean[nn[0] * nn[1] * nn[2]];
            int a = (axis + 1) % 3;
            int b = (axis + 2) % 3;
            int[] at = new int[3];
            for (int s = 0; s < kept.size(); s++) {
                boolean[] slab = slabs[kept.get(s)];
                int p = 0;
                for (int u = 0; u < nn[a]; u++) {
                    for (int v = 0; v < nn[b]; v++) {
                        at[axis] = s;
                        at[a] = u;
                        at[b] = v;
                        cells[(at[0] * nn[1] + at[1]) * nn[2] + at[2]] = slab[p++];
                    }
                }
            }
            double[][] c = this.c.clone();
            c[axis] = nc;
            return new Grid(c[0], c[1], c[2], cells);
        }

        private static boolean empty(boolean[] slab) {
            for (boolean b : slab) {
                if (b) {
                    return false;
                }
            }
            return true;
        }
    }
}
