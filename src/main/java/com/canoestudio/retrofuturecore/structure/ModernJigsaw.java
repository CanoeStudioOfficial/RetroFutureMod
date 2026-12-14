package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.terrain.TerrainHeights;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.IntBinaryOperator;

public final class ModernJigsaw<P extends JigsawPiece & ModernJigsaw.Joined> {

    public interface Joined {
        void addJunction(int x, int groundY, int z);
    }

    @FunctionalInterface
    public interface PieceFactory<P> {
        P create(JigsawElement element, BlockPos position, int groundLevelDelta, Rotation rotation, StructureBoundingBox box);
    }

    private final PieceFactory<P> factory;
    private int maxDepth = 7;
    private boolean expansionHack;
    private boolean priorities;
    private boolean namelessFeatures;
    private Map<String, String> aliases = Collections.emptyMap();
    @Nullable
    private IntBinaryOperator surface;

    private ModernJigsaw(PieceFactory<P> factory) {
        this.factory = factory;
    }

    public static <P extends JigsawPiece & Joined> ModernJigsaw<P> of(PieceFactory<P> factory) {
        return new ModernJigsaw<P>(factory);
    }

    public ModernJigsaw<P> maxDepth(int maxDepth) {
        this.maxDepth = maxDepth;
        return this;
    }

    public ModernJigsaw<P> expansionHack(boolean expansionHack) {
        this.expansionHack = expansionHack;
        return this;
    }

    public ModernJigsaw<P> priorities(boolean priorities) {
        this.priorities = priorities;
        return this;
    }

    public ModernJigsaw<P> namelessFeatures(boolean nameless) {
        this.namelessFeatures = nameless;
        return this;
    }

    public ModernJigsaw<P> aliases(Map<String, String> aliases) {
        this.aliases = aliases;
        return this;
    }

    public ModernJigsaw<P> surface(@Nullable IntBinaryOperator surface) {
        this.surface = surface;
        return this;
    }

    public String pool(String pool) {
        String full = full(pool);
        String to = this.aliases.get(full);
        return to == null ? full : to;
    }

    public List<P> assemble(P start, StructureBoundingBox bounds, Random random) {
        List<P> pieces = new ArrayList<P>();
        pieces.add(start);
        if (this.maxDepth > 0) {
            Space cube = new Space(new StructureBoundingBox(bounds));
            cube.taken.add(new StructureBoundingBox(start.getBoundingBox()));
            Placing<P> placing = new Placing<P>();
            placing.add(new State<P>(start, cube, 0), 0);
            State<P> next;
            while ((next = placing.next()) != null) {
                tryPlacingChildren(next.piece, next.free, next.depth, pieces, placing, random);
            }
        }
        StructureBoundingBox b = start.getBoundingBox();
        BlockPos pivot = new BlockPos(b.minX + (b.maxX - b.minX + 1) / 2, b.minY, b.minZ + (b.maxZ - b.minZ + 1) / 2);
        for (P piece : pieces) {
            piece.setPivot(pivot);
        }
        return pieces;
    }

    // ---- a jigsaw block's Generate: JigsawPlacement.generateJigsaw

    public static class GeneratedPiece extends JigsawPiece implements Joined {
        public GeneratedPiece() {
        }

        public GeneratedPiece(JigsawElement element, BlockPos position, int groundLevelDelta, Rotation rotation, StructureBoundingBox box) {
            super(element, position, groundLevelDelta, rotation, box);
        }

        @Override
        public void addJunction(int x, int groundY, int z) {
        }
    }

    @Nullable
    public static List<GeneratedPiece> layout(net.minecraft.world.World world, ResourceLocation poolId, String target, int levels,
                                              BlockPos position) {
        JigsawPools.Pool pool = JigsawPools.pool(poolId);
        if (pool == null) {
            RetroFutureCore.LOGGER.error("Jigsaw generate: no pool {}", poolId);
            return null;
        }
        Random random = StructureRandoms.start(world.getSeed(), position.getX() >> 4, position.getZ() >> 4);
        Rotation rotation = Rotation.values()[random.nextInt(Rotation.values().length)];
        if (pool.size() == 0) {
            return null;
        }
        JigsawElement element = pool.random(random);
        if (element.isEmpty()) {
            return null;
        }
        TerrainHeights terrain = TerrainHeights.forWorld(world);
        ModernJigsaw<GeneratedPiece> placer = of(GeneratedPiece::new).maxDepth(levels).priorities(true).namelessFeatures(true)
                .expansionHack(false)
                .surface(terrain != null ? terrain::height : (x, z) -> world.getHeight(x, z));
        BlockPos anchor = null;
        String wanted = full(target);
        for (JigsawElement.Connector c : placer.shuffledJoints(element, position, rotation, random)) {
            if (wanted.equals(full(c.name))) {
                anchor = c.pos;
                break;
            }
        }
        if (anchor == null) {
            RetroFutureCore.LOGGER.error("No starting jigsaw {} found in start pool {}", target, poolId);
            return null;
        }
        BlockPos local = anchor.subtract(position);
        BlockPos adjusted = position.subtract(local);
        GeneratedPiece start = new GeneratedPiece(element, adjusted, element.groundLevelDelta(), rotation, element.box(adjusted, rotation));
        StructureBoundingBox box = start.getBoundingBox();
        int centerX = (box.maxX + box.minX) / 2;
        int centerZ = (box.maxZ + box.minZ) / 2;
        int bottomY = adjusted.getY();
        start.offset(0, bottomY - (box.minY + start.groundLevelDelta()), 0);
        int centerY = bottomY + local.getY();
        int top = world.getHeight() - 1;
        StructureBoundingBox bounds = new StructureBoundingBox(centerX - 128, Math.max(centerY - 128, 0), centerZ - 128,
                centerX + 128, Math.min(centerY + 128, top), centerZ + 128);
        List<GeneratedPiece> pieces = placer.assemble(start, bounds, random);
        for (GeneratedPiece piece : pieces) {
            piece.setPivot(position);
        }
        return pieces;
    }

    public static boolean generate(net.minecraft.world.World world, ResourceLocation poolId, String target, int levels, BlockPos position,
                                   boolean keepJigsaws) {
        ModernTemplate.forgetWorldTemplates();
        List<GeneratedPiece> pieces = layout(world, poolId, target, levels, position);
        if (pieces == null) {
            return false;
        }
        StructureBoundingBox everywhere = new StructureBoundingBox(-30000000, 0, -30000000, 30000000, world.getHeight() - 1, 30000000);
        for (GeneratedPiece piece : pieces) {
            piece.setKeepJigsaws(keepJigsaws);
            piece.addComponentParts(world, world.rand, everywhere);
        }
        return true;
    }

    // ---- free space: today's VoxelShapes, for whole-block boxes

    private static final class Space {
        @Nullable
        final StructureBoundingBox outside;
        final List<StructureBoundingBox> taken = new ArrayList<StructureBoundingBox>();

        Space(@Nullable StructureBoundingBox outside) {
            this.outside = outside;
        }

        boolean fits(StructureBoundingBox box) {
            if (this.outside != null && !(this.outside.minX <= box.minX && box.maxX <= this.outside.maxX
                    && this.outside.minY <= box.minY && box.maxY <= this.outside.maxY
                    && this.outside.minZ <= box.minZ && box.maxZ <= this.outside.maxZ)) {
                return false;
            }
            for (StructureBoundingBox t : this.taken) {
                if (t.intersectsWith(box)) {
                    return false;
                }
            }
            return true;
        }
    }

    private static final class State<P> {
        final P piece;
        final Space free;
        final int depth;

        State(P piece, Space free, int depth) {
            this.piece = piece;
            this.free = free;
            this.depth = depth;
        }
    }

    private static final class Placing<P> {
        private final TreeMap<Integer, ArrayDeque<State<P>>> queues = new TreeMap<Integer, ArrayDeque<State<P>>>();

        void add(State<P> s, int priority) {
            ArrayDeque<State<P>> q = this.queues.get(priority);
            if (q == null) {
                q = new ArrayDeque<State<P>>();
                this.queues.put(priority, q);
            }
            q.addLast(s);
        }

        @Nullable
        State<P> next() {
            while (!this.queues.isEmpty()) {
                Map.Entry<Integer, ArrayDeque<State<P>>> top = this.queues.lastEntry();
                State<P> s = top.getValue().pollFirst();
                if (top.getValue().isEmpty()) {
                    this.queues.remove(top.getKey());
                }
                if (s != null) {
                    return s;
                }
            }
            return null;
        }
    }

    private static final Comparator<JigsawElement.Connector> HIGHEST_SELECTION_PRIORITY_FIRST =
            Comparator.comparingInt((JigsawElement.Connector c) -> c.selectionPriority).reversed();

    private List<JigsawElement.Connector> shuffledJoints(JigsawElement element, BlockPos pos, Rotation rotation, Random random) {
        List<JigsawElement.Connector> out = shuffled(element.connectors(pos, rotation), random);
        if (this.priorities) {
            out.sort(HIGHEST_SELECTION_PRIORITY_FIRST);
        }
        return out;
    }

    @Nullable
    static BlockPos namedJoint(JigsawElement element, BlockPos pos, Rotation rotation, Random random, String name) {
        List<JigsawElement.Connector> out = shuffled(element.connectors(pos, rotation), random);
        out.sort(HIGHEST_SELECTION_PRIORITY_FIRST);
        String full = full(name);
        for (JigsawElement.Connector c : out) {
            if (full.equals(full(c.name))) {
                return c.pos;
            }
        }
        return null;
    }

    private boolean canAttach(JigsawElement.Connector source, JigsawElement.Connector target, boolean targetNameless) {
        boolean rollable = "rollable".equals(source.joint);
        return source.front == target.front.getOpposite() && (rollable || source.top == target.top)
                && (targetNameless || source.target.equals(target.name));
    }

    private void tryPlacingChildren(P parent, Space outerFree, int depth, List<P> pieces, Placing<P> placing, Random random) {
        JigsawElement element = parent.element();
        BlockPos position = parent.position();
        Rotation rotation = parent.rotation();
        boolean parentRigid = element.rigid();
        Space inner = null;
        StructureBoundingBox parentBox = parent.getBoundingBox();
        int parentMinY = parentBox.minY;

        connectorLoop:
        for (JigsawElement.Connector connector : shuffledJoints(element, position, rotation, random)) {
            EnumFacing front = connector.front;
            BlockPos at = connector.pos;
            BlockPos target = at.offset(front);
            int connectorY = at.getY() - parentMinY;
            int surfaceY = Integer.MIN_VALUE;
            ResourceLocation poolId = new ResourceLocation(pool(connector.pool));
            JigsawPools.Pool pool = JigsawPools.pool(poolId);
            if (pool == null || (pool.size() == 0 && !poolId.equals(JigsawPools.EMPTY))) {
                RetroFutureCore.LOGGER.warn("Empty or non-existent pool: {}", poolId);
                continue;
            }
            ResourceLocation fallbackId = pool.fallback();
            JigsawPools.Pool fallback = JigsawPools.pool(fallbackId);
            if (fallback == null || (fallback.size() == 0 && !fallbackId.equals(JigsawPools.EMPTY))) {
                RetroFutureCore.LOGGER.warn("Empty or non-existent fallback pool: {}", fallbackId);
                continue;
            }
            Space free;
            if (parentBox.isVecInside(target)) {
                if (inner == null) {
                    inner = new Space(new StructureBoundingBox(parentBox));
                }
                free = inner;
            } else {
                free = outerFree;
            }
            List<JigsawElement> candidates = new ArrayList<JigsawElement>();
            if (depth != this.maxDepth) {
                candidates.addAll(shuffled(pool.elements(), random));
            }
            candidates.addAll(shuffled(fallback.elements(), random));
            int placementPriority = this.priorities ? connector.placementPriority : 0;

            for (JigsawElement candidate : candidates) {
                if (candidate.isEmpty()) {
                    break;
                }
                boolean nameless = this.namelessFeatures && candidate instanceof JigsawElement.Feature;
                for (Rotation r : shuffled(Arrays.asList(Rotation.values()), random)) {
                    List<JigsawElement.Connector> theirs = shuffledJoints(candidate, BlockPos.ORIGIN, r, random);
                    int expandTo = 0;
                    if (this.expansionHack) {
                        StructureBoundingBox hackBox = candidate.box(BlockPos.ORIGIN, r);
                        if (hackBox.getYSize() <= 16) {
                            for (JigsawElement.Connector j : theirs) {
                                if (!hackBox.isVecInside(j.pos.offset(j.front))) {
                                    continue;
                                }
                                JigsawPools.Pool child = JigsawPools.pool(new ResourceLocation(pool(j.pool)));
                                int size = child == null ? 0 : child.maxSize();
                                JigsawPools.Pool childFallback = child == null ? null : JigsawPools.pool(child.fallback());
                                int fallbackSize = childFallback == null ? 0 : childFallback.maxSize();
                                expandTo = Math.max(expandTo, Math.max(size, fallbackSize));
                            }
                        }
                    }
                    for (JigsawElement.Connector their : theirs) {
                        if (!canAttach(connector, their, nameless)) {
                            continue;
                        }
                        BlockPos theirPos = their.pos;
                        BlockPos offset = target.subtract(theirPos);
                        StructureBoundingBox childBox = candidate.box(offset, r);
                        boolean childRigid = candidate.rigid();
                        int theirY = theirPos.getY();
                        int delta = connectorY - theirY + front.getYOffset();
                        int targetMinY;
                        if (parentRigid && childRigid) {
                            targetMinY = parentMinY + delta;
                        } else {
                            if (surfaceY == Integer.MIN_VALUE) {
                                surfaceY = ground(at);
                            }
                            targetMinY = surfaceY - theirY;
                        }
                        int dy = targetMinY - childBox.minY;
                        StructureBoundingBox moved = new StructureBoundingBox(childBox);
                        moved.offset(0, dy, 0);
                        BlockPos childPos = offset.add(0, dy, 0);
                        if (expandTo > 0) {
                            int newSize = Math.max(expandTo + 1, moved.maxY - moved.minY);
                            moved.maxY = Math.max(moved.maxY, moved.minY + newSize);
                        }
                        if (free.fits(moved)) {
                            free.taken.add(new StructureBoundingBox(moved));
                            int parentGround = parent.groundLevelDelta();
                            int childGround = childRigid ? parentGround - delta : candidate.groundLevelDelta();
                            P child = this.factory.create(candidate, childPos, childGround, r, moved);
                            int sourceGroundY;
                            if (parentRigid) {
                                sourceGroundY = parentMinY + connectorY;
                            } else if (childRigid) {
                                sourceGroundY = targetMinY + theirY;
                            } else {
                                if (surfaceY == Integer.MIN_VALUE) {
                                    surfaceY = ground(at);
                                }
                                sourceGroundY = surfaceY + delta / 2;
                            }
                            parent.addJunction(target.getX(), sourceGroundY - connectorY + parentGround, target.getZ());
                            child.addJunction(at.getX(), sourceGroundY - theirY + childGround, at.getZ());
                            pieces.add(child);
                            if (depth + 1 <= this.maxDepth) {
                                placing.add(new State<P>(child, free, depth + 1), placementPriority);
                            }
                            continue connectorLoop;
                        }
                    }
                }
            }
        }
    }

    private int ground(BlockPos at) {
        return this.surface == null ? at.getY() : this.surface.applyAsInt(at.getX(), at.getZ());
    }

    public static <T> List<T> shuffled(List<T> in, Random random) {
        List<T> out = new ArrayList<T>(in);
        Collections.shuffle(out, random);
        return out;
    }

    static String full(String name) {
        return name.indexOf(':') < 0 ? "minecraft:" + name : name;
    }

    // ---- pool aliases

    public static final class PoolAliases {
        public static final PoolAliases NONE = new PoolAliases(Collections.<Binding>emptyList());

        private final List<Binding> bindings;

        private PoolAliases(List<Binding> bindings) {
            this.bindings = bindings;
        }

        public static PoolAliases read(@Nullable JsonArray array) {
            if (array == null || array.size() == 0) {
                return NONE;
            }
            List<Binding> out = new ArrayList<Binding>();
            for (JsonElement e : array) {
                out.add(Binding.read(e.getAsJsonObject()));
            }
            return new PoolAliases(Collections.unmodifiableList(out));
        }

        public boolean isEmpty() {
            return this.bindings.isEmpty();
        }

        public int size() {
            return this.bindings.size();
        }

        public Map<String, String> resolve(long seed, BlockPos origin) {
            Map<String, String> out = new HashMap<String, String>();
            if (this.bindings.isEmpty()) {
                return out;
            }
            long positional = new Random(seed).nextLong();
            Random random = new Random(positionSeed(origin.getX(), origin.getY(), origin.getZ()) ^ positional);
            for (Binding b : this.bindings) {
                b.resolve(random, out);
            }
            return out;
        }

        static long positionSeed(int x, int y, int z) {
            long l = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
            l = l * l * 42317861L + l * 11L;
            return l >> 16;
        }
    }

    static final class Binding {
        final String type;
        @Nullable
        final String alias;
        final List<String> targets;
        final List<Integer> weights;
        final List<List<Binding>> groups;

        private Binding(String type, @Nullable String alias, List<String> targets, List<Integer> weights, List<List<Binding>> groups) {
            this.type = type;
            this.alias = alias;
            this.targets = targets;
            this.weights = weights;
            this.groups = groups;
        }

        static Binding read(JsonObject o) {
            String type = full(o.get("type").getAsString());
            List<String> targets = new ArrayList<String>();
            List<Integer> weights = new ArrayList<Integer>();
            List<List<Binding>> groups = new ArrayList<List<Binding>>();
            String alias = o.has("alias") ? o.get("alias").getAsString() : null;
            switch (type) {
                case "minecraft:direct":
                    targets.add(o.get("target").getAsString());
                    break;
                case "minecraft:random":
                    for (JsonElement e : o.getAsJsonArray("targets")) {
                        targets.add(e.getAsJsonObject().get("data").getAsString());
                        weights.add(e.getAsJsonObject().get("weight").getAsInt());
                    }
                    break;
                case "minecraft:random_group":
                    for (JsonElement e : o.getAsJsonArray("groups")) {
                        List<Binding> group = new ArrayList<Binding>();
                        for (JsonElement b : e.getAsJsonObject().getAsJsonArray("data")) {
                            group.add(read(b.getAsJsonObject()));
                        }
                        groups.add(group);
                        weights.add(e.getAsJsonObject().get("weight").getAsInt());
                    }
                    break;
                default:
                    throw new IllegalStateException("Unknown pool alias type " + type);
            }
            return new Binding(type, alias, targets, weights, groups);
        }

        void resolve(Random random, Map<String, String> out) {
            switch (this.type) {
                case "minecraft:direct":
                    put(out, this.alias, this.targets.get(0));
                    break;
                case "minecraft:random":
                    put(out, this.alias, this.targets.get(pick(this.weights, random)));
                    break;
                default:
                    for (Binding b : this.groups.get(pick(this.weights, random))) {
                        b.resolve(random, out);
                    }
            }
        }

        private static void put(Map<String, String> out, String alias, String target) {
            if (out.put(full(alias), full(target)) != null) {
                throw new IllegalStateException("Pool alias " + alias + " is bound twice");
            }
        }

        private static int pick(List<Integer> weights, Random random) {
            int total = 0;
            for (int w : weights) {
                total += w;
            }
            int r = random.nextInt(total);
            for (int i = 0; i < weights.size(); i++) {
                r -= weights.get(i);
                if (r < 0) {
                    return i;
                }
            }
            return weights.size() - 1;
        }
    }
}
