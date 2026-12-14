package com.canoestudio.retrofuturecore.light;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.asm.LightTakeover;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturecore.waterlog.builtin.WaterHooks;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.IdentityHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.Map;

public final class LightEngine {

    private static final int Y_BITS = 12;
    private static final int Z_BITS = 26;
    private static final int X_SHIFT = Y_BITS + Z_BITS;
    private static final long Y_MASK = (1L << Y_BITS) - 1;
    private static final long Z_MASK = (1L << Z_BITS) - 1;
    private static final int MAX_WAITING = 1 << 20;
    private static final boolean VERIFY = Boolean.getBoolean("retrofuturecore.lightVerify");
    private final it.unimi.dsi.fastutil.longs.LongArrayList touched = new it.unimi.dsi.fastutil.longs.LongArrayList();
    long verifyBad;
    private static final LongOpenHashSet TRACED = traceKeys(System.getProperty("retrofuturecore.lightTrace"));
    private static final long TRACE = TRACED.isEmpty() ? Long.MIN_VALUE : 0;
    private static final boolean TRACING = !TRACED.isEmpty();

    private static LongOpenHashSet traceKeys(String s) {
        LongOpenHashSet set = new LongOpenHashSet();
        if (s != null) {
            for (String one : s.split(";")) {
                String[] a = one.split(",");
                set.add(pack(Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim())));
            }
        }
        return set;
    }

    private static void trace(String what, long p, Object... more) {
        if (!TRACED.isEmpty() && TRACED.contains(p)) {
            RetroFutureCore.LOGGER.info("Light trace {},{},{} {} {}", unpackX(p), unpackY(p), unpackZ(p), what,
                    java.util.Arrays.toString(more));
        }
    }

    private static final int[] DX = {0, 0, 0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0, 0, 0};
    private static final int[] DZ = {0, 0, -1, 1, 0, 0};

    private static final Map<World, LightEngine> ENGINES = new IdentityHashMap<World, LightEngine>();
    private static boolean active;
    private static String off = "not set up";
    private static int queuedTotal;

    private static volatile ExecutorService executor;
    private static LightEngine client;
    private static World clientWorld;
    private static Thread clientThread;
    private static final Chunk[] RELIGHTING = new Chunk[2];
    private static final Chunk[] MAP_CHUNK = new Chunk[2];
    private static final LightEngine[] MAP_ENGINE = new LightEngine[2];
    private static final int[][] MAP_BEFORE = new int[2][];
    private static final byte[][][] MAP_KEPT = new byte[2][][];

    public static void clientWorld(World world) {
        clientThread = Thread.currentThread();
        clientWorld = world;
    }

    private static int side() {
        return Thread.currentThread() == clientThread ? 1 : 0;
    }

    private void added() {
        if (!this.remote && executor == null) {
            queuedTotal++;
        }
    }

    private final World world;
    private final boolean remote;
    private final Thread thread;
    private final boolean sky;
    private final int minY;
    private final int maxY;
    private final int[] slots;
    private final LongLinkedOpenHashSet[] queued = {new LongLinkedOpenHashSet(), new LongLinkedOpenHashSet()};
    @SuppressWarnings("unchecked")
    private final Long2ObjectOpenHashMap<LongOpenHashSet>[] waiting = new Long2ObjectOpenHashMap[] {
            new Long2ObjectOpenHashMap<LongOpenHashSet>(), new Long2ObjectOpenHashMap<LongOpenHashSet>()};
    private int waitingCount;
    private boolean warnedFull;
    private final LongOpenHashSet relight = new LongOpenHashSet();
    long relit;
    private boolean working;

    private final Long2ObjectOpenHashMap<Chunk> chunks = new Long2ObjectOpenHashMap<Chunk>();

    // Mode B (light thread). The server thread adds checks to incoming while a batch runs on the thread; the thread
    // owns queued, waiting, chunks and the light it writes until the batch is joined.
    private final LongLinkedOpenHashSet[] incoming = {new LongLinkedOpenHashSet(), new LongLinkedOpenHashSet()};
    private final LongOpenHashSet incomingChunks = new LongOpenHashSet();
    @SuppressWarnings("unchecked")
    private final Long2ObjectOpenHashMap<LongArrayList>[] incomingBy = new Long2ObjectOpenHashMap[] {
            new Long2ObjectOpenHashMap<LongArrayList>(), new Long2ObjectOpenHashMap<LongArrayList>()};
    private final long[] lastByKey = new long[2];
    private final LongArrayList[] lastByList = new LongArrayList[2];
    private final LongLinkedOpenHashSet[] deferred = {new LongLinkedOpenHashSet(), new LongLinkedOpenHashSet()};
    private final it.unimi.dsi.fastutil.longs.LongArrayList lit = new it.unimi.dsi.fastutil.longs.LongArrayList();
    private final it.unimi.dsi.fastutil.longs.LongArrayList loadedLater = new it.unimi.dsi.fastutil.longs.LongArrayList();
    private final LongOpenHashSet known = new LongOpenHashSet();
    private final LongOpenHashSet waterChunks = new LongOpenHashSet();
    private final long[][] batchTodo = new long[2][];
    private Future<?> pending;
    long handovers;
    long waitNanos;
    long deferredCount;
    long failures;
    private final LongArrayFIFOQueue[] darker = new LongArrayFIFOQueue[16];
    private final LongArrayFIFOQueue[] brighter = new LongArrayFIFOQueue[16];
    private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();

    long checks;
    long changes;
    long nanos;
    long batches;

    private LightEngine(World world) {
        this.world = world;
        this.remote = world.isRemote;
        this.thread = Thread.currentThread();
        this.sky = world.provider.hasSkyLight();
        this.minY = WorldHeights.minY(world);
        this.maxY = WorldHeights.maxYExclusive(world);
        this.slots = new int[(this.maxY - this.minY + 15) >> 4];
        for (int i = 0; i < this.slots.length; i++) {
            this.slots[i] = WorldHeights.storageIndex(world, this.minY + (i << 4));
        }
        for (int i = 0; i < 16; i++) {
            this.darker[i] = new LongArrayFIFOQueue();
            this.brighter[i] = new LongArrayFIFOQueue();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Setup
    // ---------------------------------------------------------------------------------------------

    public static void init() {
        String other = otherEngine();
        if (!CoreConfig.lighting.engine) {
            off = "lighting.engine is off";
        } else if (Loader.isModLoaded("cubicchunks")) {
            off = "Cubic Chunks lights its own worlds";
        } else if (other != null) {
            // P127 could not switch its mixins off (they were read first, or this mixin version has no way to).
            off = other + " lights the world (its mixins were already loaded)";
            RetroFutureCore.LOGGER.warn("Light engine off: {}'s lighting mixins could not be switched off, so {} lights"
                    + " the world as before.", other, other);
        } else {
            off = null;
            active = true;
        }
        RetroFutureCore.LOGGER.info(active ? "Light engine on." : "Light engine off: " + off + ".");
        java.util.List<String> taken = new java.util.ArrayList<String>();
        if (Loader.isModLoaded("alfheim") && LightTakeover.OFF.contains("mixins.alfheim.json")) {
            taken.add("Alfheim");
        }
        if (Loader.isModLoaded("phosphor-lighting") && LightTakeover.OFF.contains("mixins.phosphor.json")) {
            taken.add(Loader.instance().getIndexedModList().get("phosphor-lighting").getName().contains("Hesperus")
                    ? "Hesperus" : "Phosphor");
        }
        if (active && !taken.isEmpty()) {
            RetroFutureCore.LOGGER.warn("RetroFutureCore's light engine replaces {}: its lighting changes are switched off."
                    + " {} can be removed.", String.join(" and ", taken), taken.size() == 1 ? "It" : "They");
        }
    }

    private static String otherEngine() {
        for (Class<?> i : World.class.getInterfaces()) {
            String n = i.getName();
            if (n.startsWith("dev.redstudio.alfheim.")) {
                return "Alfheim";
            }
            if (n.startsWith("me.jellysquid.mods.phosphor.")) {
                return Loader.isModLoaded("phosphor-lighting")
                        && Loader.instance().getIndexedModList().get("phosphor-lighting").getName().contains("Hesperus")
                        ? "Hesperus" : "Phosphor";
            }
        }
        return null;
    }

    public static boolean active() {
        return active;
    }

    private static LightEngine of(World world) {
        if (!active) {
            return null;
        }
        if (world.isRemote) {
            // The client's own world only (not the fake worlds some mods render with), on the client thread.
            LightEngine c = client;
            if (c != null && c.world == world) {
                return Thread.currentThread() == clientThread ? c : null;
            }
            if (world != clientWorld || Thread.currentThread() != clientThread || !CoreConfig.lighting.client) {
                return null;
            }
            client = new LightEngine(world);
            return client;
        }
        if (!(world instanceof WorldServer)) {
            return null;
        }
        LightEngine e = ENGINES.get(world);
        if (e == null) {
            if (world.getMinecraftServer() == null || !world.getMinecraftServer().isCallingFromMinecraftThread()) {
                return null;
            }
            e = new LightEngine(world);
            ENGINES.put(world, e);
        }
        return e;
    }

    // ---------------------------------------------------------------------------------------------
    // Hooks (P123)
    // ---------------------------------------------------------------------------------------------

    public static boolean check(World world, EnumSkyBlock type, BlockPos pos) {
        LightEngine e = of(world);
        if (e == null || Thread.currentThread() != e.thread) {
            // Another thread (1.12 runs RCON commands on their own): vanilla's check, as before.
            return false;
        }
        if (type == EnumSkyBlock.SKY && !e.sky) {
            return true;
        }
        int y = pos.getY();
        if (y < e.minY || y >= e.maxY) {
            return true;
        }
        if (TRACING) {
            trace("check " + type, pack(pos.getX(), y, pos.getZ()));
        }
        if (e.remote) {
            // The client: a block change's light is worked before the change is drawn, as vanilla's is. Celeritas
            // meshes a changed section in this frame's render pass; a check still queued behind a backlog (chunks
            // streaming in) would draw the torch with the old light, then again with the new: a flicker. So the
            // newest checks go first, and the first few of each frame are worked at once.
            if (e.queued[type.ordinal()].addAndMoveToFirst(pack(pos.getX(), y, pos.getZ())) && !e.working
                    && e.immediate < CLIENT_IMMEDIATE) {
                e.immediate++;
                e.work(CLIENT_IMMEDIATE);
            }
            return true;
        }
        e.enqueue(type.ordinal(), pack(pos.getX(), y, pos.getZ()));
        return true;
    }

    private static final int CLIENT_IMMEDIATE = 64;
    private int immediate;

    public static void relightStart(Chunk chunk, int x, int y, int z) {
        RELIGHTING[side()] = chunk;
        LightEngine e = !active ? null : of(chunk.getWorld());
        if (e != null && e.sky && Thread.currentThread() == e.thread) {
            e.keepSections(chunk, x, y, z);
        }
    }

    public static void relightSky(ExtendedBlockStorage storage, int x, int y, int z, int value) {
        Chunk chunk = RELIGHTING[side()];
        LightEngine e = chunk == null || !active ? null : of(chunk.getWorld());
        if (e == null || Thread.currentThread() != e.thread) {
            storage.setSkyLight(x, y, z, value);
            return;
        }
        int wy = storage.getYLocation() + y;
        if (TRACING) {
            trace("relightSky", pack((chunk.x << 4) + x, wy, (chunk.z << 4) + z), value);
        }
        if (wy >= e.minY && wy < e.maxY) {
            e.enqueue(0, pack((chunk.x << 4) + x, wy, (chunk.z << 4) + z));
        }
    }

    public static void skyMapBefore(Chunk chunk) {
        int side = side();
        MAP_CHUNK[side] = null;
        LightEngine e = !active ? null : of(chunk.getWorld());
        if (e == null || Thread.currentThread() != e.thread || !e.sky) {
            return;
        }
        // It keeps and puts back the sky light of whole sections: the light thread must not be writing them.
        e.join();
        int[] before = chunk.getHeightMap().clone();
        ExtendedBlockStorage[] array = chunk.getBlockStorageArray();
        byte[][] kept = new byte[array.length][];
        for (int i = 0; i < array.length; i++) {
            ExtendedBlockStorage s = array[i];
            NibbleArray sky = s == Chunk.NULL_BLOCK_STORAGE ? null : s.getSkyLight();
            if (sky == null) {
                continue;
            }
            byte[] data = sky.getData();
            boolean fresh = true;
            for (byte b : data) {
                if (b != 0) {
                    fresh = false;
                    break;
                }
            }
            // A section with no sky light at all is the new one (or one never lit): vanilla's values stay for it.
            kept[i] = fresh ? null : data.clone();
        }
        MAP_CHUNK[side] = chunk;
        MAP_ENGINE[side] = e;
        MAP_BEFORE[side] = before;
        MAP_KEPT[side] = kept;
    }

    public static void skyMapAfter(Chunk chunk) {
        int side = side();
        if (MAP_CHUNK[side] != chunk) {
            return;
        }
        MAP_CHUNK[side] = null;
        LightEngine e = MAP_ENGINE[side];
        int[] before = MAP_BEFORE[side];
        byte[][] kept = MAP_KEPT[side];
        MAP_ENGINE[side] = null;
        MAP_BEFORE[side] = null;
        MAP_KEPT[side] = null;
        ExtendedBlockStorage[] array = chunk.getBlockStorageArray();
        int bx = chunk.x << 4;
        int bz = chunk.z << 4;
        for (int i = 0; i < array.length; i++) {
            ExtendedBlockStorage s = array[i];
            if (s == Chunk.NULL_BLOCK_STORAGE || s.getSkyLight() == null) {
                continue;
            }
            byte[] data = s.getSkyLight().getData();
            if (kept[i] != null) {
                System.arraycopy(kept[i], 0, data, 0, data.length);
                continue;
            }
            // The new section: the light it read while absent (15 from each column's old height up). The columns whose
            // height changed are checked below.
            java.util.Arrays.fill(data, (byte) 0);
            int base = s.getYLocation();
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    for (int ly = Math.max(0, before[lz << 4 | lx] - base); ly < 16; ly++) {
                        s.getSkyLight().set(lx, ly, lz, 15);
                    }
                }
            }
        }
        int[] after = chunk.getHeightMap();
        for (int col = 0; col < 256; col++) {
            if (before[col] != after[col]) {
                int lx = col & 15;
                int lz = col >> 4;
                // Absent sections the height moved across: give them the light they read before.
                for (int sy = (Math.min(before[col], after[col]) - 1) >> 4; sy <= Math.max(before[col], after[col]) >> 4; sy++) {
                    int si = ((sy << 4) - e.minY) >> 4;
                    int slot = si < 0 || si >= e.slots.length ? -1 : e.slots[si];
                    if (slot >= 0 && slot < array.length && array[slot] == Chunk.NULL_BLOCK_STORAGE) {
                        e.create(chunk, array, slot, sy << 4, before);
                    }
                }
                for (int y = Math.min(before[col], after[col]) - 1; y <= Math.max(before[col], after[col]); y++) {
                    e.queueSky(bx + lx, y, bz + lz);
                }
            }
        }
    }

    public static void newSection(Chunk chunk, ExtendedBlockStorage s) {
        if (!active || s == null || s.getSkyLight() == null) {
            return;
        }
        World w = chunk.getWorld();
        if (w == null || !w.provider.hasSkyLight()) {
            return;
        }
        NibbleArray sky = s.getSkyLight();
        int base = s.getYLocation();
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                for (int ly = Math.max(0, chunk.getHeightValue(lx, lz) - base); ly < 16; ly++) {
                    sky.set(lx, ly, lz, 15);
                }
            }
        }
    }

    private void darkAboveGround(Chunk c) {
        ExtendedBlockStorage[] array = c.getBlockStorageArray();
        int bx = c.x << 4;
        int bz = c.z << 4;
        int found = 0;
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int from = c.getHeightValue(lx, lz);
                // Above the highest block of any kind in the column.
                int top = Integer.MIN_VALUE;
                for (int i = array.length - 1; i >= 0 && top == Integer.MIN_VALUE; i--) {
                    ExtendedBlockStorage s = array[i];
                    if (s == Chunk.NULL_BLOCK_STORAGE || s.isEmpty()) {
                        continue;
                    }
                    for (int ly = 15; ly >= 0; ly--) {
                        if (s.get(lx, ly, lz).getMaterial() != net.minecraft.block.material.Material.AIR) {
                            top = s.getYLocation() + ly;
                            break;
                        }
                    }
                }
                if (top != Integer.MIN_VALUE) {
                    from = Math.max(from, top + 1);
                }
                for (ExtendedBlockStorage s : array) {
                    if (s == Chunk.NULL_BLOCK_STORAGE || s.getSkyLight() == null) {
                        continue;
                    }
                    int base = s.getYLocation();
                    NibbleArray sky = s.getSkyLight();
                    for (int ly = Math.max(0, from - base); ly < 16; ly++) {
                        if (sky.get(lx, ly, lz) != 15) {
                            this.queueSky(bx + lx, base + ly, bz + lz);
                            found++;
                        }
                    }
                }
            }
        }
        if (found != 0) {
            this.darkRepaired += found;
            this.darkChunks++;
        }
    }

    long darkRepaired;
    long darkChunks;

    private void queueSky(int x, int y, int z) {
        if (y >= this.minY && y < this.maxY) {
            this.enqueue(0, pack(x, y, z));
        }
    }

    private void enqueue(int type, long p) {
        if (executor != null && !this.remote) {
            if (this.incoming[type].add(p)) {
                long key = ChunkPos.asLong(unpackX(p) >> 4, unpackZ(p) >> 4);
                if (key != this.lastIncoming) {
                    this.lastIncoming = key;
                    this.incomingChunks.add(key);
                }
                LongArrayList list = this.lastByList[type];
                if (list == null || key != this.lastByKey[type]) {
                    list = this.incomingBy[type].get(key);
                    if (list == null) {
                        list = new LongArrayList();
                        this.incomingBy[type].put(key, list);
                    }
                    this.lastByKey[type] = key;
                    this.lastByList[type] = list;
                }
                list.add(p);
            }
        } else if (this.queued[type].add(p)) {
            this.added();
        }
    }

    public static boolean chunkLight(Chunk chunk) {
        World w = chunk.getWorld();
        if (w == null || w.isRemote) {
            return false;
        }
        LightEngine e = of(w);
        if (e == null || Thread.currentThread() != e.thread) {
            return false;
        }
        chunk.setTerrainPopulated(true);
        boolean around = !w.provider.hasSkyLight() || w.isAreaLoaded(new BlockPos((chunk.x << 4) - 1, 0, (chunk.z << 4) - 1),
                new BlockPos((chunk.x << 4) + 16, w.getSeaLevel(), (chunk.z << 4) + 16));
        boolean first = e.lightQueued.add(chunk);
        if (around) {
            chunk.setLightPopulated(true);
            e.lightQueued.remove(chunk);
        }
        if (!first) {
            // Queued on an earlier tick: it only waited for the chunks around it.
            return true;
        }
        long t = System.nanoTime();
        if (e.sky) {
            e.skyGaps(chunk);
        }
        e.sources(chunk, true);
        e.genNanos += System.nanoTime() - t;
        e.lightPopulations++;
        return true;
    }

    long lightPopulations;
    private final java.util.Set<Chunk> lightQueued = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<Chunk, Boolean>());

    public static void read(Chunk chunk) {
        // Mode B: reads see the light as it is (at most a tick and a batch behind); queuedTotal stays 0.
        if (queuedTotal != 0) {
            drain(chunk.getWorld());
        }
    }

    public static boolean holdSend(net.minecraft.server.management.PlayerChunkMapEntry entry) {
        if (executor == null || entry.isSentToPlayers()) {
            return false;
        }
        Chunk chunk = entry.getChunk();
        if (chunk == null || !chunk.isPopulated()) {
            return false;
        }
        LightEngine e = ENGINES.get(chunk.getWorld());
        if (e == null || Thread.currentThread() != e.thread || e.working) {
            return false;
        }
        long key = ChunkPos.asLong(chunk.x, chunk.z);
        boolean pendingNear;
        if (e.pending != null && !e.pending.isDone()) {
            // The thread is still on the last batch: its chunks may be these.
            pendingNear = true;
        } else {
            e.join();
            pendingNear = !e.deferred[0].isEmpty() || !e.deferred[1].isEmpty() || e.incomingNear(chunk.x, chunk.z);
        }
        if (!pendingNear) {
            e.held.remove(key);
            return false;
        }
        int n = e.held.get(key);
        if (n >= HOLD_TICKS) {
            e.held.remove(key);
            e.sendsHeldOut++;
            return false;
        }
        if (n == 0 && e.held.size() >= 4096) {
            // Entries of chunks that unloaded before their send.
            e.held.clear();
            e.held.trim(TABLE);
        }
        e.held.put(key, n + 1);
        e.sendsHeld++;
        return true;
    }

    static final int HOLD_TICKS = 3;
    private final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap held = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
    long sendsHeld;
    long sendsHeldOut;

    public static void send(Chunk chunk) {
        if (executor != null) {
            LightEngine e = ENGINES.get(chunk.getWorld());
            if (e != null && Thread.currentThread() == e.thread && !e.working) {
                // Light reaches 15 blocks: checks two chunks away or more can't change this one. The batch on the
                // light thread is taken first; checks it gave back (rare) may be anywhere, so they mean a full sync.
                e.join();
                if (e.deferred[0].isEmpty() && e.deferred[1].isEmpty() && !e.incomingNear(chunk.x, chunk.z)) {
                    e.sendsSkipped++;
                    return;
                }
                if (!e.working) {
                    // Only the checks in the chunk and the eight around it; the rest go to the light thread at the
                    // tick's end (a full sync here worked the whole tick's checks on the server thread).
                    e.syncAround(chunk.x - 1, chunk.z - 1, chunk.x + 1, chunk.z + 1);
                    return;
                }
            }
            sync(chunk.getWorld());
        } else if (queuedTotal != 0) {
            drain(chunk.getWorld());
        }
    }

    private boolean incomingNear(int cx, int cz) {
        if (this.incomingChunks.isEmpty()) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (this.incomingChunks.contains(ChunkPos.asLong(cx + dx, cz + dz))) {
                    return true;
                }
            }
        }
        return false;
    }

    private void incomingTaken() {
        for (int t = 0; t < 2; t++) {
            this.incoming[t].clear();
            this.incoming[t].trim(QUEUE_TABLE);
        }
        this.incomingChunks.clear();
        this.incomingChunks.trim(TABLE);
        this.lastIncoming = Long.MIN_VALUE;
        for (int t = 0; t < 2; t++) {
            this.incomingBy[t].clear();
            this.incomingBy[t].trim(TABLE);
            this.lastByList[t] = null;
        }
    }

    public static void save(World world) {
        if (executor != null) {
            sync(world);
        } else if (queuedTotal != 0) {
            drain(world);
        }
    }

    public static void populate(Chunk chunk) {
        if (executor != null) {
            sync(chunk.getWorld());
        }
    }

    private void syncAround(int x0, int z0, int x1, int z1) {
        boolean deferredAny = !this.deferred[0].isEmpty() || !this.deferred[1].isEmpty();
        if (!deferredAny && this.allIncomingWithin(x0, z0, x1, z1)) {
            // Every incoming check is in the square: a full sync, no scan.
            sync(this.world);
            return;
        }
        int taken = 0;
        for (int t = 0; t < 2; t++) {
            for (int cx = x0; cx <= x1; cx++) {
                for (int cz = z0; cz <= z1; cz++) {
                    LongArrayList list = this.incomingBy[t].remove(ChunkPos.asLong(cx, cz));
                    if (list == null) {
                        continue;
                    }
                    for (int i = 0; i < list.size(); i++) {
                        long p = list.getLong(i);
                        this.partialScanned++;
                        if (this.incoming[t].remove(p)) {
                            this.queued[t].add(p);
                            taken++;
                        }
                    }
                }
            }
            this.lastByList[t] = null;
            if (deferredAny) {
                taken += this.take(this.deferred[t], this.queued[t], x0, z0, x1, z1);
            }
        }
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                this.incomingChunks.remove(ChunkPos.asLong(cx, cz));
            }
        }
        // The last chunk added to may be one just removed: the next check there must add it again.
        this.lastIncoming = Long.MIN_VALUE;
        this.partialSyncs++;
        this.partialChecks += taken;
        if (!this.queued[0].isEmpty() || !this.queued[1].isEmpty()) {
            this.work(Integer.MAX_VALUE);
        }
    }

    private boolean allIncomingWithin(int x0, int z0, int x1, int z1) {
        for (LongIterator it = this.incomingChunks.iterator(); it.hasNext(); ) {
            long key = it.nextLong();
            int cx = (int) key;
            int cz = (int) (key >> 32);
            if (cx < x0 || cx > x1 || cz < z0 || cz > z1) {
                return false;
            }
        }
        return true;
    }

    private int take(LongLinkedOpenHashSet from, LongLinkedOpenHashSet to, int x0, int z0, int x1, int z1) {
        int n = 0;
        for (LongIterator it = from.iterator(); it.hasNext(); ) {
            long p = it.nextLong();
            this.partialScanned++;
            int cx = unpackX(p) >> 4;
            int cz = unpackZ(p) >> 4;
            if (cx >= x0 && cx <= x1 && cz >= z0 && cz <= z1) {
                to.add(p);
                it.remove();
                n++;
            }
        }
        return n;
    }

    long partialSyncs;
    long partialChecks;
    long partialScanned;

    public static void direct(Chunk chunk) {
        if (executor != null && chunk.getWorld() != null && !chunk.getWorld().isRemote) {
            LightEngine e = ENGINES.get(chunk.getWorld());
            if (e != null && Thread.currentThread() == e.thread) {
                e.join();
            }
        }
    }

    public static void useThread(ExecutorService thread) {
        executor = thread;
        RetroFutureCore.LOGGER.info(thread == null ? "Light engine: batches on the server thread."
                : "Light engine: batches on Multi-Core's light thread; light reads do not wait.");
    }

    public static void sync(World world) {
        if (world == null || world.isRemote) {
            return;
        }
        LightEngine e = ENGINES.get(world);
        if (e == null || Thread.currentThread() != e.thread) {
            return;
        }
        e.join();
        if (e.working) {
            // Already working here (a hook reached from inside the batch).
            return;
        }
        for (int t = 0; t < 2; t++) {
            if (!e.deferred[t].isEmpty()) {
                e.queued[t].addAll(e.deferred[t]);
                e.deferred[t].clear();
                e.deferred[t].trim(TABLE);
            }
            e.queued[t].addAll(e.incoming[t]);
        }
        e.incomingTaken();
        if (!e.queued[0].isEmpty() || !e.queued[1].isEmpty()) {
            e.work(Integer.MAX_VALUE);
        }
    }

    private void join() {
        if (this.pending == null) {
            return;
        }
        long t = System.nanoTime();
        try {
            this.pending.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted waiting for the light thread", ex);
        } catch (java.util.concurrent.ExecutionException ex) {
            // The task catches everything itself (thread()).
            RetroFutureCore.LOGGER.error("Light engine: light thread task failed", ex);
        }
        this.waitNanos += System.nanoTime() - t;
        this.pending = null;
        for (int i = 0; i < this.lit.size(); i++) {
            long p = this.lit.getLong(i);
            this.world.notifyLightSet(new BlockPos(unpackX(p), unpackY(p), unpackZ(p)));
        }
        this.lit.clear();
        this.lit.trim(TABLE);
        for (int i = 0; i < this.loadedLater.size(); i++) {
            long key = this.loadedLater.getLong(i);
            this.loaded((int) key, (int) (key >> 32));
        }
        this.loadedLater.clear();
    }

    private void joinAndDefer() {
        this.join();
        if (!this.deferred[0].isEmpty() || !this.deferred[1].isEmpty()) {
            for (int t = 0; t < 2; t++) {
                this.deferredCount += this.deferred[t].size();
                this.queued[t].addAll(this.deferred[t]);
                this.deferred[t].clear();
                this.deferred[t].trim(TABLE);
            }
            this.work(Integer.MAX_VALUE);
        }
    }

    private void submit() {
        if (this.pending != null) {
            return;
        }
        for (int t = 0; t < 2; t++) {
            this.queued[t].addAll(this.incoming[t]);
        }
        this.incomingTaken();
        if (this.queued[0].isEmpty() && this.queued[1].isEmpty()) {
            return;
        }
        // The chunks within two of each queued check's chunk: the fill stays within one chunk of a check (light
        // reaches 15 blocks), and reads one block past. Anything past them is deferred to the server thread.
        this.known.clear();
        this.waterChunks.clear();
        this.chunks.clear();
        this.forget();
        boolean water = com.canoestudio.retrofuturecore.waterlog.builtin.BuiltinWater.active();
        LongOpenHashSet centers = new LongOpenHashSet();
        long last = Long.MIN_VALUE;
        for (int t = 0; t < 2; t++) {
            for (LongIterator it = this.queued[t].iterator(); it.hasNext(); ) {
                long p = it.nextLong();
                long key = ChunkPos.asLong(unpackX(p) >> 4, unpackZ(p) >> 4);
                if (key == last || !centers.add(key)) {
                    last = key;
                    continue;
                }
                last = key;
                int cx = (int) key;
                int cz = (int) (key >> 32);
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        long k = ChunkPos.asLong(cx + dx, cz + dz);
                        if (!this.known.add(k)) {
                            continue;
                        }
                        Chunk c = this.world.getChunkProvider().getLoadedChunk(cx + dx, cz + dz);
                        if (c != null) {
                            this.chunks.put(k, c);
                            if (water) {
                                com.canoestudio.retrofuturecore.waterlog.builtin.ChunkWater w =
                                        com.canoestudio.retrofuturecore.waterlog.builtin.WaterStore.of(c);
                                if (w != null && w.size() > 0) {
                                    this.waterChunks.add(k);
                                }
                            }
                        }
                    }
                }
            }
        }
        this.handovers++;
        this.pending = executor.submit(this::thread);
    }

    private void thread() {
        try {
            this.work(Integer.MAX_VALUE);
        } catch (Throwable t) {
            this.failures++;
            if (this.failures <= 3) {
                RetroFutureCore.LOGGER.error("Light engine: a batch failed on the light thread; its checks are redone on"
                        + " the server thread.", t);
            }
            for (int i = 0; i < 2; i++) {
                if (this.batchTodo[i] != null) {
                    this.deferred[i].addAll(it.unimi.dsi.fastutil.longs.LongArrayList.wrap(this.batchTodo[i]));
                }
                this.deferred[i].addAll(this.queued[i]);
                this.queued[i].clear();
            }
            for (int i = 0; i < 16; i++) {
                this.darker[i].clear();
                this.brighter[i].clear();
            }
            this.working = false;
        } finally {
            this.batchTodo[0] = null;
            this.batchTodo[1] = null;
        }
    }

    private boolean worker() {
        return Thread.currentThread() != this.thread;
    }

    private void defer(int type, long p) {
        this.deferred[type].add(p);
    }

    private static final ClassValue<Boolean> READS_WORLD = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("getLightOpacity", IBlockState.class, IBlockAccess.class, BlockPos.class)
                        .getDeclaringClass() != Block.class
                        || type.getMethod("getLightValue", IBlockState.class, IBlockAccess.class, BlockPos.class)
                        .getDeclaringClass() != Block.class;
            } catch (NoSuchMethodException | LinkageError e) {
                // LinkageError: a mod block with a client-only type in a method signature, on a dedicated server
                // (NoClassDefFoundError: ITooltipFlag). Reflection can't tell, so the server thread does its checks.
                return true;
            }
        }
    };

    private boolean readsWorld(Chunk c, IBlockState state) {
        return READS_WORLD.get(state.getBlock().getClass())
                || state.getBlock() != Blocks.AIR && this.waterChunks.contains(ChunkPos.asLong(c.x, c.z));
    }

    public static void drain(World world) {
        if (world == null || world.isRemote || executor != null) {
            // Mode B: light changes reach the listeners when the thread's batch is joined.
            return;
        }
        LightEngine e = ENGINES.get(world);
        if (e != null && !e.working && Thread.currentThread() == e.thread
                && (!e.queued[0].isEmpty() || !e.queued[1].isEmpty())) {
            e.work(Integer.MAX_VALUE);
        }
    }

    public static void clientFrame(long budgetNanos) {
        LightEngine e = client;
        if (e == null || e.working || Thread.currentThread() != clientThread || e.world != clientWorld) {
            return;
        }
        e.immediate = 0;
        long start = System.nanoTime();
        while (!e.queued[0].isEmpty() || !e.queued[1].isEmpty()) {
            e.work(CLIENT_BATCH);
            if (System.nanoTime() - start >= budgetNanos) {
                break;
            }
        }
    }

    private static final int CLIENT_BATCH = 2048;

    private static final int TABLE = 1024;
    private static final int QUEUE_TABLE = 1 << 15;
    private long lastIncoming = Long.MIN_VALUE;
    long sendsSkipped;
    long slowBatches;
    long longestBatch;
    private long lastKey;
    private Chunk lastChunk;
    private long readyKey;
    private boolean readyValid;

    public static int clientQueued() {
        LightEngine e = client;
        return e == null ? -1 : e.queued[0].size() + e.queued[1].size();
    }

    // ---------------------------------------------------------------------------------------------
    // The batch
    // ---------------------------------------------------------------------------------------------

    private void work(int limit) {
        this.working = true;
        long start = System.nanoTime();
        try {
            for (EnumSkyBlock type : EnumSkyBlock.values()) {
                LongLinkedOpenHashSet set = this.queued[type.ordinal()];
                if (!set.isEmpty()) {
                    // Taken one by one: fastutil's clear() wipes the whole table, which stays as big as the largest
                    // burst (worldgen queues hundreds of thousands), so clearing a few checks cost milliseconds.
                    long[] todo = new long[Math.min(limit, set.size())];
                    for (int i = 0; i < todo.length; i++) {
                        todo[i] = set.removeFirstLong();
                    }
                    if (set.isEmpty()) {
                        set.trim(QUEUE_TABLE);
                    }
                    if (!this.remote && executor == null) {
                        queuedTotal -= todo.length;
                    }
                    this.batchTodo[type.ordinal()] = todo;
                    this.run(type, todo);
                }
            }
        } finally {
            this.chunks.clear();
            this.chunks.trim(TABLE);
            this.forget();
            this.working = false;
            this.batches++;
            long took = System.nanoTime() - start;
            this.nanos += took;
            if (took > 20_000_000L) {
                this.slowBatches++;
            }
            this.longestBatch = Math.max(this.longestBatch, took);
        }
    }

    private void run(EnumSkyBlock type, long[] todo) {
        boolean isSky = type == EnumSkyBlock.SKY;
        for (long p : todo) {
            int x = unpackX(p);
            int y = unpackY(p);
            int z = unpackZ(p);
            if (!this.ready(x >> 4, z >> 4)) {
                this.wait(type, p, x >> 4, z >> 4);
                continue;
            }
            this.checks++;
            Chunk c = this.chunk(x >> 4, z >> 4);
            int cur = this.get(c, isSky, x, y, z);
            int raw = this.raw(c, isSky, x, y, z);
            if (raw < 0) {
                this.defer(type.ordinal(), p);
                continue;
            }
            if (TRACING) {
                trace("run " + type, p, cur, raw, c.getHeightValue(x & 15, z & 15));
            }
            if (raw > cur) {
                if (this.set(c, isSky, x, y, z, raw)) {
                    this.brighter[raw].enqueue(p);
                } else {
                    this.defer(type.ordinal(), p);
                }
            } else if (raw < cur) {
                int own = this.own(c, isSky, x, y, z);
                if (own < 0 || !this.set(c, isSky, x, y, z, own)) {
                    this.defer(type.ordinal(), p);
                    continue;
                }
                this.darker[cur].enqueue(p);
                if (own > 0) {
                    this.brighter[own].enqueue(p);
                }
            }
        }
        this.darken(type);
        this.brighten(type);
        if (VERIFY) {
            this.verify(isSky);
        }
    }

    private void verify(boolean isSky) {
        int logged = 0;
        for (int i = 0; i < this.touched.size(); i++) {
            long p = this.touched.getLong(i);
            int x = unpackX(p);
            int y = unpackY(p);
            int z = unpackZ(p);
            Chunk c = this.chunk(x >> 4, z >> 4);
            if (c == null || !this.ready(x >> 4, z >> 4)) {
                continue;
            }
            int cur = this.get(c, isSky, x, y, z);
            int raw = this.raw(c, isSky, x, y, z);
            if (raw >= 0 && cur != raw) {
                this.verifyBad++;
                if (logged++ < 3 && this.verifyBad < 200) {
                    StringBuilder n = new StringBuilder();
                    for (int d = 0; d < 6; d++) {
                        Chunk nc = this.chunk((x + DX[d]) >> 4, (z + DZ[d]) >> 4);
                        n.append(' ').append(nc == null ? -1 : this.get(nc, isSky, x + DX[d], y + DY[d], z + DZ[d]));
                    }
                    RetroFutureCore.LOGGER.warn("Light verify {} {},{},{}: {} should be {} (neighbors d u n s w e:{}; own {} opacity {} height {})",
                            isSky ? "SKY" : "BLOCK", x, y, z, cur, raw, n, this.own(c, isSky, x, y, z),
                            this.opacity(c, isSky, x, y, z), c.getHeightValue(x & 15, z & 15));
                }
            }
        }
        this.touched.clear();
    }

    private void darken(EnumSkyBlock type) {
        boolean isSky = type == EnumSkyBlock.SKY;
        for (int level = 15; level > 0; level--) {
            LongArrayFIFOQueue q = this.darker[level];
            while (!q.isEmpty()) {
                long p = q.dequeueLong();
                int x = unpackX(p);
                int y = unpackY(p);
                int z = unpackZ(p);
                for (int d = 0; d < 6; d++) {
                    int nx = x + DX[d];
                    int ny = y + DY[d];
                    int nz = z + DZ[d];
                    if (ny < this.minY || ny >= this.maxY) {
                        continue;
                    }
                    Chunk c = this.chunk(nx >> 4, nz >> 4);
                    if (c == null) {
                        this.wait(type, pack(nx, ny, nz), nx >> 4, nz >> 4);
                        continue;
                    }
                    int ln = this.get(c, isSky, nx, ny, nz);
                    if (ln == 0) {
                        continue;
                    }
                    int own = this.own(c, isSky, nx, ny, nz);
                    int opacity = this.opacity(c, isSky, nx, ny, nz);
                    long np = pack(nx, ny, nz);
                    if (own < 0 || opacity < 0) {
                        // Checked on the server thread once this batch is done (it sees the light removed here).
                        this.defer(type.ordinal(), np);
                        continue;
                    }
                    if (TRACING) {
                        trace("darken from " + x + "," + y + "," + z + " at " + level, np, ln, own, opacity);
                    }
                    if (ln > own && (opacity >= 15 || ln <= level - opacity)) {
                        // Could have come from the removed light: remove it too.
                        if (!this.set(c, isSky, nx, ny, nz, own)) {
                            this.defer(type.ordinal(), np);
                            continue;
                        }
                        this.darker[ln].enqueue(np);
                        if (own > 0) {
                            this.brighter[own].enqueue(np);
                        }
                    } else {
                        // Lit from elsewhere: spreads back in (at least at its own light, for a source never lit).
                        if (own > ln) {
                            if (!this.set(c, isSky, nx, ny, nz, own)) {
                                this.defer(type.ordinal(), np);
                                continue;
                            }
                            ln = own;
                        }
                        this.brighter[ln].enqueue(np);
                    }
                }
            }
        }
    }

    private void brighten(EnumSkyBlock type) {
        boolean isSky = type == EnumSkyBlock.SKY;
        // Highest level first. A never-lit source raised to its own light can land in a higher bucket than the one
        // being worked: the loop goes back up to it.
        int level = 15;
        while (level > 1) {
            LongArrayFIFOQueue q = this.brighter[level];
            if (q.isEmpty()) {
                level--;
                continue;
            }
            int top = level;
            {
                long p = q.dequeueLong();
                int x = unpackX(p);
                int y = unpackY(p);
                int z = unpackZ(p);
                Chunk here = this.chunk(x >> 4, z >> 4);
                if (here == null || this.get(here, isSky, x, y, z) != level) {
                    continue;
                }
                for (int d = 0; d < 6; d++) {
                    int nx = x + DX[d];
                    int ny = y + DY[d];
                    int nz = z + DZ[d];
                    if (ny < this.minY || ny >= this.maxY) {
                        continue;
                    }
                    Chunk c = this.chunk(nx >> 4, nz >> 4);
                    if (c == null) {
                        this.wait(type, pack(nx, ny, nz), nx >> 4, nz >> 4);
                        continue;
                    }
                    int opacity = this.opacity(c, isSky, nx, ny, nz);
                    if (opacity < 0) {
                        this.defer(type.ordinal(), pack(nx, ny, nz));
                        continue;
                    }
                    if (opacity >= 15) {
                        continue;
                    }
                    int v = level - opacity;
                    int cur = this.get(c, isSky, nx, ny, nz);
                    if (v > cur && !isSky) {
                        // A source never lit (worldgen's lava): at least its own light.
                        v = Math.max(v, this.own(c, false, nx, ny, nz));
                    }
                    if (v > cur) {
                        if (!this.set(c, isSky, nx, ny, nz, v)) {
                            this.defer(type.ordinal(), pack(nx, ny, nz));
                            continue;
                        }
                        if (v > 1) {
                            this.brighter[v].enqueue(pack(nx, ny, nz));
                            top = Math.max(top, v);
                        }
                    }
                }
            }
            level = top;
        }
        this.brighter[1].clear();
        this.brighter[0].clear();
    }

    // ---------------------------------------------------------------------------------------------
    // Vanilla's rule (World.getRawLight)
    // ---------------------------------------------------------------------------------------------

    private int raw(Chunk c, boolean isSky, int x, int y, int z) {
        int own = this.own(c, isSky, x, y, z);
        if (isSky && own == 15) {
            return 15;
        }
        int opacity = this.opacity(c, isSky, x, y, z);
        if (own < 0 || opacity < 0) {
            return -1;
        }
        if (opacity >= 15) {
            return 0;
        }
        if (own >= 14) {
            return own;
        }
        int best = own;
        for (int d = 0; d < 6; d++) {
            int nx = x + DX[d];
            int ny = y + DY[d];
            int nz = z + DZ[d];
            int ln;
            if (ny >= this.maxY) {
                ln = isSky ? 15 : 0;
            } else if (ny < this.minY) {
                continue;
            } else {
                Chunk n = (nx >> 4) == c.x && (nz >> 4) == c.z ? c : this.chunk(nx >> 4, nz >> 4);
                if (n == null) {
                    continue;
                }
                ln = this.get(n, isSky, nx, ny, nz);
            }
            int v = ln - opacity;
            if (v > best) {
                best = v;
                if (best >= 14) {
                    break;
                }
            }
        }
        return best;
    }

    private int own(Chunk c, boolean isSky, int x, int y, int z) {
        if (isSky) {
            return y >= this.maxY || y >= c.getHeightValue(x & 15, z & 15) ? 15 : 0;
        }
        IBlockState state = this.state(c, x, y, z);
        int emit;
        if (this.worker()) {
            if (this.readsWorld(c, state)) {
                return -1;
            }
            emit = state.getLightValue();
        } else {
            emit = state.getLightValue(this.world, this.at.setPos(x, y, z));
        }
        return emit <= 0 ? 0 : Math.min(15, emit);
    }

    private int opacity(Chunk c, boolean isSky, int x, int y, int z) {
        IBlockState state = this.state(c, x, y, z);
        if (this.worker()) {
            // The light thread: the plain state values (the same for every block that does not read the world).
            if (this.readsWorld(c, state)) {
                return -1;
            }
            int plain = state.getLightOpacity();
            if (plain >= 15 && !isSky && state.getLightValue() > 0) {
                return 1;
            }
            return Math.max(1, plain);
        }
        this.at.setPos(x, y, z);
        int opacity = WaterHooks.lightOpacity(state, this.world, this.at);
        if (opacity >= 15 && !isSky && state.getLightValue(this.world, this.at) > 0) {
            return 1;
        }
        return Math.max(1, opacity);
    }

    // ---------------------------------------------------------------------------------------------
    // Chunks and sections
    // ---------------------------------------------------------------------------------------------

    private void forget() {
        this.lastChunk = null;
        this.readyValid = false;
    }

    private Chunk chunk(int cx, int cz) {
        long key = ChunkPos.asLong(cx, cz);
        if (this.lastChunk != null && key == this.lastKey) {
            return this.lastChunk;
        }
        Chunk c = this.chunks.get(key);
        if (c == null && !this.worker()) {
            // (The light thread has only the chunks it was given.)
            c = this.world.getChunkProvider().getLoadedChunk(cx, cz);
            if (c != null) {
                this.chunks.put(key, c);
            }
        }
        if (c != null) {
            this.lastKey = key;
            this.lastChunk = c;
        }
        return c;
    }

    private boolean ready(int cx, int cz) {
        long key = ChunkPos.asLong(cx, cz);
        if (this.readyValid && key == this.readyKey) {
            // Chunks don't unload during a batch, and the map only grows in one.
            return true;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (this.chunk(cx + dx, cz + dz) == null) {
                    return false;
                }
            }
        }
        this.readyKey = key;
        this.readyValid = true;
        return true;
    }

    private ExtendedBlockStorage section(Chunk c, int y) {
        if (y < this.minY || y >= this.maxY) {
            return Chunk.NULL_BLOCK_STORAGE;
        }
        int slot = this.slots[(y - this.minY) >> 4];
        ExtendedBlockStorage[] array = c.getBlockStorageArray();
        return slot < 0 || slot >= array.length ? null : array[slot];
    }

    private IBlockState state(Chunk c, int x, int y, int z) {
        ExtendedBlockStorage s = this.section(c, y);
        return s == Chunk.NULL_BLOCK_STORAGE ? Blocks.AIR.getDefaultState() : s.get(x & 15, y & 15, z & 15);
    }

    private int get(Chunk c, boolean isSky, int x, int y, int z) {
        if (y >= this.maxY) {
            return isSky ? 15 : 0;
        }
        if (y < this.minY) {
            return 0;
        }
        ExtendedBlockStorage s = this.section(c, y);
        if (s == Chunk.NULL_BLOCK_STORAGE) {
            return isSky && y >= c.getHeightValue(x & 15, z & 15) ? 15 : 0;
        }
        NibbleArray a = isSky ? s.getSkyLight() : s.getBlockLight();
        return a == null ? 0 : a.get(x & 15, y & 15, z & 15);
    }

    private ExtendedBlockStorage create(Chunk c, ExtendedBlockStorage[] array, int slot, int y) {
        return this.create(c, array, slot, y, c.getHeightMap());
    }

    private ExtendedBlockStorage create(Chunk c, ExtendedBlockStorage[] array, int slot, int y, int[] heights) {
        ExtendedBlockStorage s = new ExtendedBlockStorage(y >> 4 << 4, this.sky);
        if (this.sky) {
            NibbleArray skyLight = s.getSkyLight();
            int base = y >> 4 << 4;
            for (int lx = 0; lx < 16; lx++) {
                for (int lz = 0; lz < 16; lz++) {
                    int h = heights[lz << 4 | lx];
                    for (int ly = Math.max(0, h - base); ly < 16; ly++) {
                        skyLight.set(lx, ly, lz, 15);
                    }
                }
            }
        }
        array[slot] = s;
        return s;
    }

    private void keepSections(Chunk c, int lx, int y, int lz) {
        int old = c.getHeightValue(lx, lz);
        int top = Math.max(old, y);
        int bottom = top;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bx = c.x << 4;
        int bz = c.z << 4;
        while (bottom > this.minY) {
            pos.setPos(bx + lx, bottom - 1, bz + lz);
            if (WaterHooks.lightOpacity(this.state(c, bx + lx, bottom - 1, bz + lz), this.world, pos) != 0) {
                break;
            }
            bottom--;
        }
        int low = Math.max(this.minY, Math.min(old, bottom) - 1);
        int high = Math.min(this.maxY - 1, Math.max(old, top));
        ExtendedBlockStorage[] array = c.getBlockStorageArray();
        for (int sy = low >> 4; sy <= high >> 4; sy++) {
            int slot = this.slots[((sy << 4) - this.minY) >> 4];
            if (slot >= 0 && slot < array.length && array[slot] == Chunk.NULL_BLOCK_STORAGE) {
                this.create(c, array, slot, sy << 4);
            }
        }
    }

    private boolean set(Chunk c, boolean isSky, int x, int y, int z, int value) {
        if (y < this.minY || y >= this.maxY) {
            return true;
        }
        int slot = this.slots[(y - this.minY) >> 4];
        ExtendedBlockStorage[] array = c.getBlockStorageArray();
        if (slot < 0 || slot >= array.length) {
            return true;
        }
        ExtendedBlockStorage s = array[slot];
        if (s == Chunk.NULL_BLOCK_STORAGE) {
            if (value == this.get(c, isSky, x, y, z)) {
                return true;
            }
            if (this.worker()) {
                return false;
            }
            s = this.create(c, array, slot, y);
        }
        NibbleArray a = isSky ? s.getSkyLight() : s.getBlockLight();
        if (a == null || a.get(x & 15, y & 15, z & 15) == value) {
            return true;
        }
        if (TRACE != Long.MIN_VALUE && !this.worker()) {
            Chunk live = this.world.getChunkProvider().getLoadedChunk(x >> 4, z >> 4);
            if (TRACING) {
                trace("set " + (isSky ? "SKY" : "BLOCK"), pack(x, y, z), a.get(x & 15, y & 15, z & 15), value,
                        live == c, live == null ? null : live.getBlockStorageArray()[slot] == s, slot);
            }
        }
        a.set(x & 15, y & 15, z & 15, value);
        if (VERIFY && this.touched.size() < 1_000_000) {
            this.touched.add(pack(x, y, z));
        }
        c.markDirty();
        this.changes++;
        if (this.worker()) {
            this.lit.add(pack(x, y, z));
        } else {
            this.world.notifyLightSet(new BlockPos(x, y, z));
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------
    // Waiting for chunks
    // ---------------------------------------------------------------------------------------------

    private void wait(EnumSkyBlock type, long p, int cx, int cz) {
        if (this.worker() && !this.known.contains(ChunkPos.asLong(cx, cz))) {
            // A chunk the light thread was not given (it may be loaded): the server thread does it.
            this.defer(type.ordinal(), p);
            return;
        }
        if (this.waitingCount >= MAX_WAITING) {
            if (!this.warnedFull) {
                this.warnedFull = true;
                RetroFutureCore.LOGGER.warn("Light engine: {} light checks are waiting for chunks in {}; more are kept as"
                        + " chunks to relight.", this.waitingCount, this.world.provider.getDimensionType().getName());
            }
            if (!this.remote) {
                this.relight.add(ChunkPos.asLong(cx, cz));
            }
            return;
        }
        long key = ChunkPos.asLong(cx, cz);
        Long2ObjectOpenHashMap<LongOpenHashSet> map = this.waiting[type.ordinal()];
        LongOpenHashSet set = map.get(key);
        if (set == null) {
            set = new LongOpenHashSet();
            map.put(key, set);
        }
        if (set.add(p)) {
            this.waitingCount++;
        }
    }

    private void loaded(int cx, int cz) {
        if (this.pending != null) {
            // The light thread owns the waiting checks until its batch is joined.
            this.loadedLater.add(ChunkPos.asLong(cx, cz));
            return;
        }
        for (int t = 0; t < 2 && this.waitingCount != 0; t++) {
            Long2ObjectOpenHashMap<LongOpenHashSet> map = this.waiting[t];
            if (map.isEmpty()) {
                continue;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    long key = ChunkPos.asLong(cx + dx, cz + dz);
                    if (!map.containsKey(key)) {
                        continue;
                    }
                    if (!this.loadedAround(cx + dx, cz + dz, cx, cz)) {
                        this.waitsKept++;
                        continue;
                    }
                    LongOpenHashSet set = map.remove(key);
                    this.waitingCount -= set.size();
                    for (LongIterator it = set.iterator(); it.hasNext(); ) {
                        this.enqueue(t, it.nextLong());
                    }
                }
            }
        }
        this.relightAround(cx, cz);
    }

    private void relightAround(int cx, int cz) {
        if (this.relight.isEmpty()) {
            return;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long key = ChunkPos.asLong(cx + dx, cz + dz);
                if (!this.relight.contains(key) || !this.loadedAround(cx + dx, cz + dz, cx, cz)) {
                    continue;
                }
                Chunk c = this.world.getChunkProvider().getLoadedChunk(cx + dx, cz + dz);
                if (c == null) {
                    continue;
                }
                this.relight.remove(key);
                this.relit++;
                if (this.sky) {
                    this.skyGaps(c);
                }
                this.sources(c, true);
            }
        }
    }

    private void unloadWaiting(int cx, int cz) {
        long key = ChunkPos.asLong(cx, cz);
        boolean had = false;
        for (int t = 0; t < 2; t++) {
            LongOpenHashSet set = this.waiting[t].remove(key);
            if (set != null) {
                this.waitingCount -= set.size();
                had = true;
            }
        }
        if (had) {
            this.relight.add(key);
            if (this.waitingCount < MAX_WAITING / 2) {
                this.warnedFull = false;
            }
        }
    }

    long waitsKept;

    private boolean loadedAround(int cx, int cz, int justX, int justZ) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if ((x != justX || z != justZ) && this.world.getChunkProvider().getLoadedChunk(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    long genNanos;
    long genChecks;

    private void dropWaiting(int cx, int cz) {
        for (int t = 0; t < 2; t++) {
            LongOpenHashSet set = this.waiting[t].remove(ChunkPos.asLong(cx, cz));
            if (set != null) {
                this.waitingCount -= set.size();
            }
        }
    }

    private void skyGaps(Chunk c) {
        int bx = c.x << 4;
        int bz = c.z << 4;
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int h = c.getHeightValue(lx, lz);
                for (int d = 2; d < 6; d++) {
                    int nlx = lx + DX[d];
                    int nlz = lz + DZ[d];
                    if (nlx >= 0 && nlx < 16 && nlz >= 0 && nlz < 16) {
                        // Inside: each column against its lower neighbors (the pair's other side does the rest).
                        this.gap(c, bx + lx, bz + lz, h, c, bx + nlx, bz + nlz);
                        continue;
                    }
                    Chunk n = this.world.getChunkProvider().getLoadedChunk((bx + nlx) >> 4, (bz + nlz) >> 4);
                    if (n == null) {
                        continue;
                    }
                    int nh = n.getHeightValue(nlx & 15, nlz & 15);
                    // Across a border both ways: the chunk there was lit without this one.
                    this.gap(c, bx + lx, bz + lz, h, n, bx + nlx, bz + nlz);
                    this.gap(n, bx + nlx, bz + nlz, nh, c, bx + lx, bz + lz);
                }
            }
        }
    }

    private int litBottom(Chunk c, int lx, int lz) {
        // Clamped: a height map can hold more than the top (a mod's block at the top of the world).
        int h = Math.min(c.getHeightValue(lx, lz), this.maxY);
        int x = (c.x << 4) + lx;
        int z = (c.z << 4) + lz;
        int y = h - 1;
        while (y >= this.minY && h - y <= 15 && this.get(c, true, x, y, z) > 1) {
            y--;
        }
        return y + 1;
    }

    private void gap(Chunk c, int x, int z, int h, Chunk n, int nx, int nz) {
        int nh = Math.min(n.getHeightValue(nx & 15, nz & 15), this.maxY);
        h = Math.min(h, this.maxY);
        for (int y = Math.max(nh, this.minY); y < h; y++) {
            this.queueSky(x, y, z);
            this.genChecks++;
        }
        int top = Math.min(nh, h);
        for (int y = Math.max(this.litBottom(n, nx & 15, nz & 15), this.minY); y < top; y++) {
            if (this.get(c, true, x, y, z) < this.get(n, true, nx, y, nz) - 1) {
                this.queueSky(x, y, z);
                this.genChecks++;
            }
        }
    }

    private void sources(Chunk c) {
        this.sources(c, false);
    }

    private void sources(Chunk c, boolean all) {
        int bx = c.x << 4;
        int bz = c.z << 4;
        for (ExtendedBlockStorage s : c.getBlockStorageArray()) {
            if (s == Chunk.NULL_BLOCK_STORAGE || s.isEmpty()) {
                continue;
            }
            int by = s.getYLocation();
            NibbleArray light = s.getBlockLight();
            if (!SectionPalettes.mayHave(s, this::mayEmit)) {
                // No state in the section's palette gives light: nothing below would be queued.
                this.sectionsSkipped++;
                if (VERIFY) {
                    this.verifySkipped(s, bx, bz);
                }
                continue;
            }
            this.sectionsScanned++;
            for (int ly = 0; ly < 16; ly++) {
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        if ((all || light.get(lx, ly, lz) == 0) && this.emits(s.get(lx, ly, lz), bx + lx, by + ly, bz + lz)) {
                            int y = by + ly;
                            if (y >= this.minY && y < this.maxY) {
                                this.enqueue(1, pack(bx + lx, y, bz + lz));
                                this.genChecks++;
                            }
                        }
                    }
                }
            }
        }
    }

    long sectionsSkipped;
    long sectionsScanned;
    long skipBad;

    private boolean mayEmit(IBlockState state) {
        return state.getLightValue() > 0
                || state.getBlock() != Blocks.AIR && READS_WORLD.get(state.getBlock().getClass());
    }

    private void verifySkipped(ExtendedBlockStorage s, int bx, int bz) {
        int by = s.getYLocation();
        for (int ly = 0; ly < 16; ly++) {
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    if (this.emits(s.get(lx, ly, lz), bx + lx, by + ly, bz + lz)) {
                        this.skipBad++;
                        return;
                    }
                }
            }
        }
    }

    private boolean emits(IBlockState state, int x, int y, int z) {
        if (state.getLightValue() > 0) {
            return true;
        }
        if (state.getBlock() == Blocks.AIR || !READS_WORLD.get(state.getBlock().getClass())) {
            return false;
        }
        // (Server thread, while the light thread may be using this.at.)
        return state.getLightValue(this.world, new BlockPos(x, y, z)) > 0;
    }

    String stats() {
        return String.format("%s: %d batches, %d checks, %d light changes, %.1f ms, %d waiting for chunks, "
                        + "worldgen: %d checks queued in %.1f ms, batches over 20 ms: %d, longest %.1f ms%s",
                this.world.provider.getDimensionType().getName(), this.batches, this.checks, this.changes,
                this.nanos / 1e6, this.waitingCount, this.genChecks, this.genNanos / 1e6, this.slowBatches,
                this.longestBatch / 1e6, VERIFY ? ", verify mismatches " + this.verifyBad : "")
                + (this.waitsKept == 0 ? "" : ", " + this.waitsKept + " waiting chunks left waiting")
                + (this.relit == 0 && this.relight.isEmpty() ? "" : ", " + this.relit + " chunks relit, "
                        + this.relight.size() + " to relight")
                + (this.lightPopulations == 0 ? "" : ", " + this.lightPopulations + " chunk light populations")
                + (this.sectionsSkipped + this.sectionsScanned == 0 ? "" : ", source scan: " + this.sectionsSkipped
                        + " sections skipped by palette, " + this.sectionsScanned + " scanned"
                        + (VERIFY ? ", skipped with a source " + this.skipBad : ""))
                + (this.darkChunks == 0 ? "" : ", " + this.darkRepaired + " dark blocks in the open rechecked in "
                        + this.darkChunks + " saved chunks")
                + (this.handovers == 0 ? "" : String.format("; light thread: %d batches handed over, %.1f ms waited for,"
                        + " %d checks done on the server thread, %d chunk sends without a sync, %d failures, chunk sends"
                        + " that synced only their 3 x 3: %d (%d checks, %d looked at), sends held for the thread: %d (%d sent"
                        + " after the most holds)", this.handovers,
                        this.waitNanos / 1e6, this.deferredCount, this.sendsSkipped, this.failures, this.partialSyncs,
                        this.partialChecks, this.partialScanned, this.sendsHeld, this.sendsHeldOut));
    }

    // ---------------------------------------------------------------------------------------------
    // Packing
    // ---------------------------------------------------------------------------------------------

    static long pack(int x, int y, int z) {
        return ((long) x & ((1L << 26) - 1)) << X_SHIFT | ((long) y & Y_MASK) << Z_BITS | ((long) z & Z_MASK);
    }

    static int unpackX(long p) {
        return (int) (p >> X_SHIFT);
    }

    static int unpackY(long p) {
        return (int) (p << (64 - X_SHIFT) >> (64 - Y_BITS));
    }

    static int unpackZ(long p) {
        return (int) (p << (64 - Z_BITS) >> (64 - Z_BITS));
    }

    // ---------------------------------------------------------------------------------------------
    // Events
    // ---------------------------------------------------------------------------------------------

    public static final class Events {

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void chunkLoad(ChunkEvent.Load event) {
            World w = event.getWorld();
            if (w == null) {
                return;
            }
            if (w.isRemote) {
                LightEngine c = client;
                if (c != null && c.world == w && Thread.currentThread() == clientThread) {
                    c.loaded(event.getChunk().x, event.getChunk().z);
                }
                return;
            }
            LightEngine e = ENGINES.get(w);
            if (e == null) {
                e = of(w);
            }
            if (e != null) {
                Chunk c = event.getChunk();
                if (!c.isTerrainPopulated() && Thread.currentThread() == e.thread) {
                    // New from the generator (population comes right after the load event).
                    long t = System.nanoTime();
                    if (e.sky && CoreConfig.lighting.worldgenSky) {
                        e.skyGaps(c);
                    }
                    if (CoreConfig.lighting.worldgenSources) {
                        e.sources(c);
                    }
                    e.genNanos += System.nanoTime() - t;
                }
                if (c.isTerrainPopulated() && e.sky && Thread.currentThread() == e.thread) {
                    // Saved light (light-populated or not yet): sections a placed block left dark before newSection.
                    e.darkAboveGround(c);
                }
                e.loaded(c.x, c.z);
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void worldTick(TickEvent.WorldTickEvent event) {
            if (event.phase == TickEvent.Phase.END && !event.world.isRemote) {
                if (executor != null) {
                    LightEngine e = ENGINES.get(event.world);
                    // A batch still running keeps running: this tick's checks wait for the next tick end.
                    if (e != null && Thread.currentThread() == e.thread && (e.pending == null || e.pending.isDone())
                            && !e.working) {
                        e.joinAndDefer();
                    }
                } else {
                    drain(event.world);
                }
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void worldTickSubmit(TickEvent.WorldTickEvent event) {
            if (event.phase == TickEvent.Phase.END && !event.world.isRemote && executor != null) {
                LightEngine e = ENGINES.get(event.world);
                if (e != null && Thread.currentThread() == e.thread && !e.working) {
                    e.submit();
                }
            }
        }

        @SubscribeEvent
        public void chunkUnload(ChunkEvent.Unload event) {
            if (!event.getWorld().isRemote) {
                if (executor != null) {
                    // The chunk leaves the world: its light, and its neighbors', final first (Mode B).
                    sync(event.getWorld());
                }
                LightEngine e = ENGINES.get(event.getWorld());
                if (e != null && Thread.currentThread() == e.thread && e.pending == null && !e.working) {
                    e.unloadWaiting(event.getChunk().x, event.getChunk().z);
                }
                return;
            }
            LightEngine c = client;
            if (c != null && c.world == event.getWorld() && Thread.currentThread() == clientThread) {
                c.dropWaiting(event.getChunk().x, event.getChunk().z);
            }
        }

        @SubscribeEvent
        public void unload(WorldEvent.Unload event) {
            if (event.getWorld().isRemote) {
                LightEngine c = client;
                if (c != null && c.world == event.getWorld()) {
                    client = null;
                    RetroFutureCore.LOGGER.info("Light engine, client {}", c.stats());
                }
                return;
            }
            if (executor != null) {
                sync(event.getWorld());
            }
            LightEngine e = ENGINES.remove(event.getWorld());
            if (e != null) {
                queuedTotal -= e.queued[0].size() + e.queued[1].size();
                RetroFutureCore.LOGGER.info("Light engine, {}", e.stats());
            }
        }
    }

    public static String allStats() {
        StringBuilder b = new StringBuilder();
        for (LightEngine e : ENGINES.values()) {
            b.append(b.length() == 0 ? "" : "; ").append(e.stats());
        }
        LightEngine c = client;
        if (c != null) {
            b.append(b.length() == 0 ? "" : "; ").append("client ").append(c.stats());
        }
        return b.length() == 0 ? (active ? "no worlds" : "off: " + off) : b.toString();
    }
}
