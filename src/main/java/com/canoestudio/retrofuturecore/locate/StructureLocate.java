package com.canoestudio.retrofuturecore.locate;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class StructureLocate {

    public static final int RINGS = 100;

    public interface Placement {
        ScatteredPlacement grid();

        @Nullable
        String startAt(int chunkX, int chunkZ);

        default BlockPos locatePos(int chunkX, int chunkZ) {
            return new BlockPos(chunkX << 4, 0, chunkZ << 4);
        }
    }

    @FunctionalInterface
    public interface PlacementFactory {
        @Nullable
        Placement in(WorldServer world) throws Unavailable;
    }

    @FunctionalInterface
    public interface Finder {
        @Nullable
        BlockPos nearest(WorldServer world, BlockPos from) throws Unavailable;
    }

    @FunctionalInterface
    public interface StartName {
        @Nullable
        String idAt(World world, ScatteredStructure structure, int chunkX, int chunkZ);
    }

    public static final class Unavailable extends Exception {
        private static final long serialVersionUID = 1L;
        private final ITextComponent reason;

        public Unavailable(ITextComponent reason) {
            super(reason.getUnformattedText());
            this.reason = reason;
        }

        public Unavailable(String key, Object... args) {
            this(new TextComponentTranslation(key, args));
        }

        public ITextComponent reason() {
            return this.reason;
        }
    }

    public static final class Grid implements Placement {
        private final ScatteredPlacement grid;
        private final StartRule rule;
        private final int offsetX;
        private final int offsetY;
        private final int offsetZ;

        @FunctionalInterface
        public interface StartRule {
            @Nullable
            String startAt(int chunkX, int chunkZ);
        }

        public Grid(ScatteredPlacement grid, StartRule rule) {
            this(grid, rule, 0, 0, 0);
        }

        public Grid(ScatteredPlacement grid, StartRule rule, int offsetX, int offsetY, int offsetZ) {
            this.grid = grid;
            this.rule = rule;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.offsetZ = offsetZ;
        }

        @Override
        public ScatteredPlacement grid() {
            return this.grid;
        }

        @Nullable
        @Override
        public String startAt(int chunkX, int chunkZ) {
            return this.rule.startAt(chunkX, chunkZ);
        }

        @Override
        public BlockPos locatePos(int chunkX, int chunkZ) {
            return new BlockPos((chunkX << 4) + this.offsetX, this.offsetY, (chunkZ << 4) + this.offsetZ);
        }
    }

    public static final class Found {
        public final BlockPos pos;
        public final String id;
        @Nullable
        public final ChunkPos chunk;

        Found(BlockPos pos, String id) {
            this(pos, id, null);
        }

        Found(BlockPos pos, String id, @Nullable ChunkPos chunk) {
            this.pos = pos;
            this.id = id;
            this.chunk = chunk;
        }

        @Override
        public String toString() {
            return this.id + " at " + this.pos.getX() + ", " + this.pos.getZ();
        }
    }

    private static final class SetEntry {
        final String name;
        final PlacementFactory factory;
        final Set<String> ids;

        SetEntry(String name, PlacementFactory factory, Set<String> ids) {
            this.name = name;
            this.factory = factory;
            this.ids = ids;
        }
    }

    private static final Map<String, SetEntry> SETS = new LinkedHashMap<String, SetEntry>();
    private static final Map<String, SetEntry> SET_OF = new LinkedHashMap<String, SetEntry>();
    private static final Map<String, Finder> FINDERS = new LinkedHashMap<String, Finder>();
    private static final Map<String, Set<String>> TAGS = new LinkedHashMap<String, Set<String>>();

    private StructureLocate() {
    }

    // ---- registering

    public static synchronized void placement(String set, PlacementFactory factory, String... ids) {
        Set<String> names = new LinkedHashSet<String>();
        for (String id : ids) {
            names.add(normalize(id));
        }
        SetEntry old = SETS.remove(set);
        if (old != null) {
            for (String id : old.ids) {
                SET_OF.remove(id);
            }
        }
        SetEntry entry = new SetEntry(set, factory, names);
        SETS.put(set, entry);
        for (String id : names) {
            SET_OF.put(id, entry);
        }
    }

    public static void scattered(String set, String kind, @Nullable StartName name, String... ids) {
        scattered(set, kind, name, 0, 0, 0, ids);
    }

    public static void scattered(String set, final String kind, @Nullable final StartName name,
                                 final int offsetX, final int offsetY, final int offsetZ, String... ids) {
        final String only = normalize(ids[0]);
        placement(set, world -> {
            final ScatteredStructure structure = ScatteredStructure.of(world, kind);
            if (structure == null) {
                return null;
            }
            return new Grid(structure.placement(), (x, z) -> {
                if (!structure.locatableAt(world, x, z)) {
                    return null;
                }
                if (name == null) {
                    return only;
                }
                String id = name.idAt(world, structure, x, z);
                return id == null ? null : normalize(id);
            }, offsetX, offsetY, offsetZ);
        }, ids);
    }

    public static synchronized void finder(String idOrTag, Finder finder) {
        FINDERS.put(normalize(idOrTag), finder);
    }

    public static synchronized void tag(String tag, String... members) {
        String name = normalize(tag.startsWith("#") ? tag.substring(1) : tag);
        Set<String> set = TAGS.get(name);
        if (set == null) {
            set = new LinkedHashSet<String>();
            TAGS.put(name, set);
        }
        for (String member : members) {
            set.add(normalize(member));
        }
    }

    // ---- asking

    public static String normalize(String id) {
        boolean tag = id.startsWith("#");
        String bare = (tag ? id.substring(1) : id).toLowerCase(Locale.ROOT);
        String full = bare.indexOf(':') < 0 ? "minecraft:" + bare : bare;
        return tag ? "#" + full : full;
    }

    public static synchronized List<String> ids() {
        Set<String> all = new TreeSet<String>(SET_OF.keySet());
        for (String key : FINDERS.keySet()) {
            if (!key.startsWith("#")) {
                all.add(key);
            }
        }
        return new ArrayList<String>(all);
    }

    public static synchronized List<String> tags() {
        Set<String> all = new TreeSet<String>();
        for (Map.Entry<String, Set<String>> e : TAGS.entrySet()) {
            if (!e.getValue().isEmpty()) {
                all.add("#" + e.getKey());
            }
        }
        return new ArrayList<String>(all);
    }

    public static synchronized Set<String> members(String tag) {
        Set<String> set = TAGS.get(normalize(tag.startsWith("#") ? tag.substring(1) : tag));
        return set == null ? Collections.<String>emptySet() : new LinkedHashSet<String>(set);
    }

    public static synchronized boolean known(String idOrTag) {
        String key = normalize(idOrTag);
        if (key.startsWith("#")) {
            return !members(key).isEmpty() || FINDERS.containsKey(key);
        }
        return SET_OF.containsKey(key) || FINDERS.containsKey(key);
    }

    @Nullable
    public static Found nearest(WorldServer world, BlockPos from, String idOrTag) throws Unavailable {
        return nearest(world, from, idOrTag, RINGS, false);
    }

    @Nullable
    public static Found nearest(WorldServer world, BlockPos from, String idOrTag, int rings, boolean skipClaimed) throws Unavailable {
        return nearest(world, from, idOrTag, rings, skipClaimed, skipClaimed);
    }

    @Nullable
    public static Found nearest(WorldServer world, BlockPos from, String idOrTag, int rings, boolean skipClaimed, boolean claim) throws Unavailable {
        rings = Math.max(0, Math.min(RINGS, rings));
        String key = normalize(idOrTag);
        Collection<String> wanted = key.startsWith("#") ? members(key) : Collections.singleton(key);
        if (FlatWorlds.isFlat(world)) {
            // A superflat world has only the structures its preset lists: none newer than 1.12.
            if (!FlatWorlds.structureId(world, key)) {
                return null;
            }
            List<String> allowed = new ArrayList<String>();
            for (String id : wanted) {
                if (FlatWorlds.structureId(world, id)) {
                    allowed.add(id);
                }
            }
            wanted = allowed;
        }

        Map<SetEntry, Set<String>> bySet = new LinkedHashMap<SetEntry, Set<String>>();
        List<String> byFinder = new ArrayList<String>();
        synchronized (StructureLocate.class) {
            for (String id : wanted) {
                SetEntry set = SET_OF.get(id);
                if (set != null) {
                    Set<String> ids = bySet.get(set);
                    if (ids == null) {
                        ids = new LinkedHashSet<String>();
                        bySet.put(set, ids);
                    }
                    ids.add(id);
                } else if (FINDERS.containsKey(id)) {
                    byFinder.add(id);
                }
            }
        }

        Unavailable why = null;
        List<Placement> placements = new ArrayList<Placement>();
        List<Set<String>> placementIds = new ArrayList<Set<String>>();
        for (Map.Entry<SetEntry, Set<String>> e : bySet.entrySet()) {
            Placement p = null;
            try {
                p = e.getKey().factory.in(world);
            } catch (Unavailable u) {
                why = why == null ? u : why;
            } catch (RuntimeException ex) {
                RetroFutureCore.LOGGER.error("Locate: the {} placement failed in {}.", e.getKey().name, world.provider.getDimensionType().getName(), ex);
            }
            if (p != null) {
                placements.add(p);
                placementIds.add(e.getValue());
            } else {
                // The world's generator has no grid for these: an id's own finder answers, if it has one.
                for (String id : e.getValue()) {
                    if (finder(id) != null) {
                        byFinder.add(id);
                    }
                }
            }
        }

        Found best = null;
        double bestDistance = Double.MAX_VALUE;
        for (String id : byFinder) {
            BlockPos pos;
            try {
                pos = ask(finder(id), world, from);
            } catch (Unavailable u) {
                why = why == null ? u : why;
                continue;
            }
            if (pos != null) {
                double d = from.distanceSq(pos);
                if (d < bestDistance) {
                    best = new Found(pos, id);
                    bestDistance = d;
                }
            }
        }

        if (!placements.isEmpty()) {
            StructureClaims claims = skipClaimed ? StructureClaims.of(world) : null;
            Found ring = searchGrids(world.getSeed(), from, placements, placementIds, best, bestDistance, rings, claims);
            if (ring != null && claims != null && claim && ring.chunk != null) {
                claims.claim(ring.id, ring.chunk.x, ring.chunk.z);
            }
            if (ring != null) {
                return ring;
            }
        }
        if (best != null) {
            return best;
        }

        // A tag whose members this world cannot search: the tag's own finder (1.12.2's search).
        if (key.startsWith("#") && placements.isEmpty() && byFinder.isEmpty()) {
            Finder tagFinder = finder(key);
            if (tagFinder != null) {
                try {
                    BlockPos pos = ask(tagFinder, world, from);
                    if (pos != null) {
                        return new Found(pos, key);
                    }
                } catch (Unavailable u) {
                    why = why == null ? u : why;
                }
            }
        }
        if (why != null) {
            throw why;
        }
        return null;
    }

    @Nullable
    private static synchronized Finder finder(String key) {
        return FINDERS.get(key);
    }

    @Nullable
    private static BlockPos ask(@Nullable Finder finder, WorldServer world, BlockPos from) throws Unavailable {
        if (finder == null) {
            return null;
        }
        try {
            return finder.nearest(world, from);
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.error("Locate: a structure finder failed.", e);
            return null;
        }
    }

    @Nullable
    static Found searchGrids(long seed, BlockPos from, List<Placement> placements, List<Set<String>> ids,
                             @Nullable Found best, double bestDistance) {
        return searchGrids(seed, from, placements, ids, best, bestDistance, RINGS, null);
    }

    @Nullable
    static Found searchGrids(long seed, BlockPos from, List<Placement> placements, List<Set<String>> ids,
                             @Nullable Found best, double bestDistance, int rings, @Nullable StructureClaims claims) {
        int originX = from.getX() >> 4;
        int originZ = from.getZ() >> 4;
        for (int radius = 0; radius <= rings; radius++) {
            boolean foundSomething = false;
            for (int i = 0; i < placements.size(); i++) {
                Found found = firstInRing(seed, originX, originZ, radius, placements.get(i), ids.get(i), claims);
                if (found != null) {
                    foundSomething = true;
                    double d = from.distanceSq(found.pos);
                    if (d < bestDistance) {
                        bestDistance = d;
                        best = found;
                    }
                }
            }
            if (foundSomething) {
                return best;
            }
        }
        return best;
    }

    @Nullable
    private static Found firstInRing(long seed, int originX, int originZ, int radius, Placement placement, Set<String> ids,
                                     @Nullable StructureClaims claims) {
        ScatteredPlacement grid = placement.grid();
        int spacing = grid.spacing();
        for (int x = -radius; x <= radius; x++) {
            boolean xEdge = x == -radius || x == radius;
            for (int z = -radius; z <= radius; z++) {
                boolean zEdge = z == -radius || z == radius;
                if (!xEdge && !zEdge) {
                    continue;
                }
                ChunkPos target = grid.candidate(seed, originX + spacing * x, originZ + spacing * z);
                String id;
                try {
                    id = placement.startAt(target.x, target.z);
                } catch (RuntimeException e) {
                    RetroFutureCore.LOGGER.error("Locate: a start check failed at chunk {}, {}.", target.x, target.z, e);
                    id = null;
                }
                if (id != null && ids.contains(id) && (claims == null || !claims.claimed(id, target.x, target.z))) {
                    return new Found(placement.locatePos(target.x, target.z), id, target);
                }
            }
        }
        return null;
    }

    static boolean isIdLike(String s) {
        String body = s.startsWith("#") ? s.substring(1) : s;
        if (body.isEmpty()) {
            return false;
        }
        try {
            new ResourceLocation(body);
        } catch (RuntimeException e) {
            return false;
        }
        return body.matches("[a-zA-Z0-9_.\\-]+(:[a-zA-Z0-9_./\\-]+)?");
    }

    static synchronized Map<String, PlacementFactory> factoriesFor(Collection<String> ids) {
        Map<String, PlacementFactory> out = new LinkedHashMap<String, PlacementFactory>();
        for (String id : ids) {
            SetEntry set = SET_OF.get(id);
            if (set != null) {
                out.put(set.name, set.factory);
            }
        }
        return out;
    }

    public static synchronized Map<String, PlacementFactory> placements() {
        Map<String, PlacementFactory> out = new LinkedHashMap<String, PlacementFactory>();
        for (SetEntry set : SETS.values()) {
            out.put(set.name, set.factory);
        }
        return out;
    }

    public static synchronized List<String> sets() {
        return new ArrayList<String>(SETS.keySet());
    }
}
