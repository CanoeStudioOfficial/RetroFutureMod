package com.canoestudio.retrofuturelushcave.terrain.core;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class Pipeline {
    public static final int MIN_Y = OverworldNoise.MIN_Y;
    public static final int HEIGHT = OverworldNoise.HEIGHT;
    public static final int VOLUME = 16 * 16 * HEIGHT;
    public static final int QUARTS = 16 * BiomeSource.QUARTS_Y;

    public static final class Proto {
        public final int cx;
        public final int cz;
        public char[] blocks;
        Packed packed;
        long lastUse;
        public final int[] worldgen;
        public final int[] heights;
        public final byte[] surfaceBiomes;
        public final byte[] quarts;
        final Marks marks = new Marks();
        public int[] updates = new int[0];
        boolean decorated;
        boolean finished;
        boolean lateCarved;
        char[] preCarve;
        int changes;
        int saved;
        long lsn;
        Beardifier beard;
        public Upgrade upgrade;
        final Task task;

        Proto(int cx, int cz, Pipeline owner) {
            this.cx = cx;
            this.cz = cz;
            this.blocks = new char[VOLUME];
            this.worldgen = new int[512];
            this.heights = new int[Region.HEIGHTMAPS * 256];
            this.surfaceBiomes = new byte[256];
            this.quarts = new byte[QUARTS];
            this.task = new Task(this, owner);
        }

        public int get(int x, int y, int z) {
            int i = (x * 16 + z) * HEIGHT + y - MIN_Y;
            char[] b = blocks;
            return b != null ? b[i] : packed.get(i);
        }
    }

    static final class Packed {
        static final int SECTIONS = HEIGHT / 16;
        final char[][] palettes = new char[SECTIONS][];
        final long[][] data = new long[SECTIONS][];
        final byte[] bits = new byte[SECTIONS];

        int get(int i) {
            int col = i / HEIGHT;
            int y = i - col * HEIGHT;
            int s = y >> 4;
            char[] palette = palettes[s];
            long[] d = data[s];
            if (d == null) {
                return palette[0];
            }
            int b = bits[s];
            int per = 64 / b;
            int e = col * 16 + (y & 15);
            return palette[(int) (d[e / per] >>> (e % per * b) & ((1L << b) - 1))];
        }

        static Packed pack(char[] blocks, int[] slots, char[] scratch) {
            Packed p = new Packed();
            for (int s = 0; s < SECTIONS; s++) {
                int base = s * 16;
                int n = 0;
                for (int col = 0, at = base; col < 256; col++, at += HEIGHT) {
                    for (int y = 0; y < 16; y++) {
                        char v = blocks[at + y];
                        if (slots[v] == 0) {
                            scratch[n++] = v;
                            slots[v] = n;
                        }
                    }
                }
                p.palettes[s] = java.util.Arrays.copyOf(scratch, n);
                if (n > 1) {
                    int b = 32 - Integer.numberOfLeadingZeros(n - 1);
                    int per = 64 / b;
                    long[] d = new long[(4096 + per - 1) / per];
                    int e = 0;
                    for (int col = 0, at = base; col < 256; col++, at += HEIGHT) {
                        for (int y = 0; y < 16; y++, e++) {
                            d[e / per] |= (long) (slots[blocks[at + y]] - 1) << (e % per * b);
                        }
                    }
                    p.data[s] = d;
                    p.bits[s] = (byte) b;
                }
                for (int i = 0; i < n; i++) {
                    slots[scratch[i]] = 0;
                }
            }
            return p;
        }

        char[] unpack() {
            char[] blocks = new char[VOLUME];
            for (int s = 0; s < SECTIONS; s++) {
                int base = s * 16;
                char[] palette = palettes[s];
                long[] d = data[s];
                if (d == null) {
                    char v = palette[0];
                    if (v != 0) {
                        for (int at = base; at < VOLUME; at += HEIGHT) {
                            java.util.Arrays.fill(blocks, at, at + 16, v);
                        }
                    }
                    continue;
                }
                int b = bits[s];
                int per = 64 / b;
                long mask = (1L << b) - 1;
                int at = base;
                int y = 0;
                for (int w = 0, e = 0; e < 4096; w++) {
                    long word = d[w];
                    for (int k = 0; k < per && e < 4096; k++, e++) {
                        blocks[at + y] = palette[(int) (word & mask)];
                        word >>>= b;
                        if (++y == 16) {
                            y = 0;
                            at += HEIGHT;
                        }
                    }
                }
            }
            return blocks;
        }
    }

    public interface BeardSource {
        Beardifier forChunk(int cx, int cz);
    }

    public interface Store {
        byte[] load(int cx, int cz);

        void save(int cx, int cz, byte[] data);

        void released(int cx, int cz, boolean hasEntry, boolean unsaved);

        boolean finished(int cx, int cz);
    }

    public interface Log {
        void append(int[] record, int size);
    }

    public interface Upgrades {
        Upgrade forChunk(int cx, int cz, boolean blocks);
    }

    static final class Task implements Runnable, Comparable<Task> {
        static final int QUEUED = 0;
        static final int RUNNING = 1;
        static final int DONE = 2;
        final Proto proto;
        final Pipeline owner;
        final AtomicInteger state = new AtomicInteger(QUEUED);
        volatile long priority;
        volatile Throwable failure;

        Task(Proto proto, Pipeline owner) {
            this.proto = proto;
            this.owner = owner;
        }

        @Override
        public void run() {
            if (state.compareAndSet(QUEUED, RUNNING)) {
                execute(owner.kits.get());
            }
        }

        void execute(Kit kit) {
            try {
                kit.produce(proto);
            } catch (Throwable t) {
                failure = t;
            } finally {
                synchronized (this) {
                    state.set(DONE);
                    notifyAll();
                }
            }
        }

        @Override
        public int compareTo(Task o) {
            return Long.compare(priority, o.priority);
        }
    }

    final class Kit {
        final ColumnCache columns = new ColumnCache(noise);
        final BiomeSource biomes = new BiomeSource(noise, columns, climate);
        final ChunkFiller filler = new ChunkFiller(noise, columns);
        final SurfaceBuilder surface = new SurfaceBuilder(noise, columns, biomes);
        final Carvers carvers = new Carvers(noise, columns, surface);
        final BiomeZoom zoom = new BiomeZoom(noise, biomes);

        Kit() {
            biomes.overrides = biomeOverrides;
        }

        void produce(Proto p) {
            if (p.upgrade != null) {
                produceUpgrade(p, p.upgrade);
                return;
            }
            long t = System.nanoTime();
            filler.fill(p.cx, p.cz, p.blocks, p.beard);
            p.beard = null;
            // The surface's fluids are marked here; the noise's and carvers' aquifer fluids when the chunk is finished.
            surface.marks = p.marks;
            try {
                surface.build(p.cx, p.cz, p.blocks);
                carvers.carve(p.cx, p.cz, p.blocks);
            } finally {
                surface.marks = null;
            }
            heights(p);
            biomes.fillChunk(p.cx, p.cz, p.quarts);
            if (this != own && workerCarvers != null && !p.lateCarved) {
                workerCarve(p);
            }
            fillNanos.addAndGet(System.nanoTime() - t);
            filled.incrementAndGet();
        }

        private LateCarver workerCarver;
        private boolean noWorkerCarver;

        private void workerCarve(Proto p) {
            if (workerCarver == null) {
                if (noWorkerCarver) {
                    return;
                }
                workerCarver = workerCarvers.forWorker();
                if (workerCarver == null) {
                    noWorkerCarver = true;
                    return;
                }
            }
            long w = System.nanoTime();
            char[] before = p.blocks.clone();
            try {
                if (workerCarver.carve(p.cx, p.cz, p.blocks)) {
                    heights(p);
                }
            } catch (RuntimeException e) {
                System.arraycopy(before, 0, p.blocks, 0, before.length);
                heights(p);
                workerCarveFailures.incrementAndGet();
                return;
            }
            if (verifyWorkerCarvers) {
                p.preCarve = before;
            }
            p.lateCarved = true;
            workerCarved.incrementAndGet();
            workerCarveNanos.addAndGet(System.nanoTime() - w);
        }

        void heights(Proto p) {
            Region.worldgenHeights(p.blocks, p.worldgen);
            Region.primeHeightmaps(p.blocks, p.heights);
            int bx = p.cx << 4;
            int bz = p.cz << 4;
            for (int c = 0; c < 256; c++) {
                int top = p.worldgen[256 + c] - 1;
                p.surfaceBiomes[c] = (byte) zoom.biome(bx + (c >> 4), Math.max(top, MIN_Y), bz + (c & 15));
            }
        }

        void produceUpgrade(Proto p, Upgrade up) {
            long t = System.nanoTime();
            if (up.upgrading || up.old != null) {
                // An old chunk: the world has its blocks from y 0 up already; no late carver cuts into them.
                p.lateCarved = true;
            }
            columns.setBlender(up.blender);
            try {
                biomes.fillChunk(p.cx, p.cz, p.quarts);
                up.applyBiomes(p.cx, p.cz, p.quarts);
                java.util.Map<Long, byte[]> overrides = biomeOverrides;
                if (overrides != null) {
                    overrides.put(key(p.cx, p.cz), p.quarts);
                }
                filler.fill(p.cx, p.cz, p.blocks, p.beard, up.blender);
                p.beard = null;
                if (up.upgrading) {
                    up.overlay(p.blocks);
                    Upgrade.replaceOldBedrock(p.blocks);
                    up.applyBedrockMask(p.blocks);
                }
                surface.marks = p.marks;
                try {
                    surface.build(p.cx, p.cz, p.blocks);
                    if (up.upgrading) {
                        // The surface rules write below y 0 only (BelowZeroRetrogen's height accessor).
                        up.overlay(p.blocks);
                        Upgrade.replaceOldBedrock(p.blocks);
                    }
                    carvers.carve(p.cx, p.cz, p.blocks, up.upgrading, up.carveMask);
                } finally {
                    surface.marks = null;
                }
                if (!up.upgrading) {
                    // An old chunk done already, read by its neighbors: from y 0 up, its blocks as the world holds them.
                    up.overlay(p.blocks);
                }
                Region.worldgenHeights(p.blocks, p.worldgen);
                Region.primeHeightmaps(p.blocks, p.heights);
                int bx = p.cx << 4;
                int bz = p.cz << 4;
                for (int c = 0; c < 256; c++) {
                    int top = p.worldgen[256 + c] - 1;
                    p.surfaceBiomes[c] = (byte) zoom.biome(bx + (c >> 4), Math.max(top, MIN_Y), bz + (c & 15));
                }
            } finally {
                columns.setBlender(null);
                up.old = null;
            }
            fillNanos.addAndGet(System.nanoTime() - t);
            filled.incrementAndGet();
        }
    }

    private Upgrades upgrades;
    private volatile java.util.Map<Long, byte[]> biomeOverrides;
    private final BiomeSource decoratorBiomes;

    public synchronized void setUpgrades(Upgrades upgrades) {
        this.upgrades = upgrades;
        java.util.Map<Long, byte[]> map = new java.util.concurrent.ConcurrentHashMap<>();
        this.biomeOverrides = map;
        this.own.biomes.overrides = map;
        this.decoratorBiomes.overrides = map;
    }

    public synchronized boolean upgraded() {
        return upgrades != null;
    }

    private void forget(long k) {
        java.util.Map<Long, byte[]> overrides = biomeOverrides;
        if (overrides != null) {
            overrides.remove(k);
        }
    }

    final OverworldNoise noise;
    final Climate climate;
    private final ThreadLocal<Kit> kits;
    private final ThreadPoolExecutor pool;
    private final Kit own;
    private final Decorator decorator;
    private final Region region = new Region();
    private final char[][] b25 = new char[Region.CHUNKS][];
    private final int[][] w25 = new int[Region.CHUNKS][];
    private final int[][] h25 = new int[Region.CHUNKS][];
    private final Marks[] m25 = new Marks[Region.CHUNKS];
    private final FluidMarks fluidMarks;
    private final LinkedHashMap<Long, Proto> held = new LinkedHashMap<>(1024, 0.75F, true);
    private final int cap;
    static final long IDLE_MIN = 64;
    static final long IDLE_MAX = 1 << 14;
    private long idle = IDLE_MIN;
    private long nextNarrow = 128;
    private static final long PACK_EVERY = 16;
    private long nextPack = PACK_EVERY;
    private final int[] packSlots = new int[65536];
    private final char[] packScratch = new char[4096];
    public long packs;
    public long unpacks;
    public long packNanos;
    private final LongSet gone = new LongSet();
    private long sequence;
    private BeardSource beards;
    private Store store;
    private Log log;
    private long lsn;
    private int[] record = new int[4096];
    private int recordSize;
    private int recordDecorations;
    private final List<Proto> touched = new ArrayList<>();

    public final AtomicLong fillNanos = new AtomicLong();
    public final AtomicLong filled = new AtomicLong();
    public long decorateNanos;
    public long decorated;
    public long waitNanos;
    public long stolen;
    public long beardNanos;
    public long restored;
    public long stored;
    public long journalNanos;
    public long journaled;

    public Pipeline(long seed, int threads, int cap) {
        this(new OverworldNoise(seed), new Climate(), threads, cap);
    }

    public void rules(int version) {
        decorator.rules(version);
    }

    public void structures(Decorator.StructureStep structures) {
        decorator.structures(structures);
    }

    public void treeGate(Decorator.TreeGate gate) {
        decorator.treeGate(gate);
    }

    public List<String> modernTrees(Map<String, Decorator.ModernTrees> selectors) {
        return decorator.modernTrees(selectors);
    }

    public Pipeline(OverworldNoise noise, Climate climate, int threads, int cap) {
        this.noise = noise;
        this.climate = climate;
        this.kits = new ThreadLocal<Kit>() {
            @Override
            protected Kit initialValue() {
                return new Kit();
            }
        };
        this.own = new Kit();
        this.decoratorBiomes = new BiomeSource(noise, new ColumnCache(noise), climate);
        this.decorator = new Decorator(noise, this.decoratorBiomes);
        this.fluidMarks = new FluidMarks(noise);
        this.cap = Math.max(cap, 7 * 7 + 64);
        if (threads > 0) {
            final AtomicInteger n = new AtomicInteger();
            ThreadFactory factory = r -> {
                Thread t = new Thread(r, "Caves & Cliffs terrain " + n.incrementAndGet());
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY - 1);
                return t;
            };
            pool = new ThreadPoolExecutor(threads, threads, 30, TimeUnit.SECONDS,
                new PriorityBlockingQueue<Runnable>(), factory);
            pool.allowCoreThreadTimeOut(true);
        } else {
            pool = null;
        }
    }

    public OverworldNoise noise() {
        return noise;
    }

    public Climate climate() {
        return climate;
    }

    public synchronized void setBeards(BeardSource beards) {
        this.beards = beards;
    }

    public interface LateCarver {
        boolean carve(int cx, int cz, char[] blocks);
    }

    private LateCarver lateCarver;
    public long lateCarveNanos;

    public interface WorkerCarvers {
        LateCarver forWorker();
    }

    private volatile WorkerCarvers workerCarvers;
    private volatile boolean verifyWorkerCarvers;
    public final AtomicLong workerCarved = new AtomicLong();
    public final AtomicLong workerCarveNanos = new AtomicLong();
    public final AtomicLong workerCarveFailures = new AtomicLong();
    public long verifiedCarves;
    public long carveMismatches;

    public synchronized void setWorkerCarvers(WorkerCarvers carvers, boolean verify) {
        this.verifyWorkerCarvers = verify;
        this.workerCarvers = carvers;
    }

    public static volatile java.util.function.Consumer<String> carveReport = System.out::println;

    public int workerThreads() {
        return pool == null ? 0 : pool.getMaximumPoolSize();
    }

    public synchronized void setLateCarver(LateCarver carver) {
        this.lateCarver = carver;
    }

    public synchronized void setStore(Store store) {
        this.store = store;
    }

    public synchronized void setLog(Log log, long last) {
        this.log = log;
        this.lsn = Math.max(this.lsn, last);
    }

    public synchronized long lsn() {
        return lsn;
    }

    public void shutdown() {
        if (pool != null) {
            pool.shutdownNow();
        }
        synchronized (this) {
            held.clear();
            if (biomeOverrides != null) {
                biomeOverrides.clear();
            }
        }
    }

    private static long key(int cx, int cz) {
        return (long) cx << 32 | (cz & 0xFFFFFFFFL);
    }

    private Proto proto(int cx, int cz, long priority) {
        long k = key(cx, cz);
        Proto p = held.get(k);
        if (p == null) {
            gone.remove(k);
            if (store != null) {
                byte[] data = store.load(cx, cz);
                if (data != null) {
                    p = decode(data);
                    if (p != null && p.cx == cx && p.cz == cz) {
                        if (upgrades != null) {
                            p.upgrade = upgrades.forChunk(cx, cz, false);
                            if (p.upgrade != null) {
                                p.upgrade.old = null;
                                biomeOverrides.put(k, p.quarts);
                            }
                        }
                        restored++;
                        p.lastUse = sequence;
                        held.put(k, p);
                        return p;
                    }
                }
            }
            p = new Proto(cx, cz, this);
            if (upgrades != null) {
                p.upgrade = upgrades.forChunk(cx, cz, true);
            }
            if (beards != null) {
                long t = System.nanoTime();
                p.beard = beards.forChunk(cx, cz);
                beardNanos += System.nanoTime() - t;
            }
            p.lastUse = sequence;
            held.put(k, p);
            p.task.priority = priority;
            if (pool != null) {
                pool.execute(p.task);
            }
        }
        return p;
    }

    private Proto filled(Proto p) {
        Task t = p.task;
        if (t.state.get() != Task.DONE) {
            if (t.state.compareAndSet(Task.QUEUED, Task.RUNNING)) {
                stolen++;
                t.execute(own);
                if (pool != null) {
                    pool.remove(t);
                }
            } else {
                long w = System.nanoTime();
                synchronized (t) {
                    while (t.state.get() != Task.DONE) {
                        try {
                            t.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException("interrupted while terrain was generated", e);
                        }
                    }
                }
                waitNanos += System.nanoTime() - w;
            }
        }
        if (t.failure != null) {
            held.remove(key(p.cx, p.cz));
            forget(key(p.cx, p.cz));
            throw new IllegalStateException("terrain for chunk " + p.cx + "," + p.cz + " failed", t.failure);
        }
        use(p);
        if (p.preCarve != null) {
            verifyCarve(p);
        }
        if (!p.lateCarved) {
            p.lateCarved = true;
            LateCarver carver = lateCarver;
            if (carver != null) {
                long w = System.nanoTime();
                if (carver.carve(p.cx, p.cz, p.blocks)) {
                    own.heights(p);
                }
                lateCarveNanos += System.nanoTime() - w;
            }
        }
        return p;
    }

    private void verifyCarve(Proto p) {
        char[] mine = p.preCarve;
        p.preCarve = null;
        LateCarver carver = lateCarver;
        if (carver == null) {
            return;
        }
        carver.carve(p.cx, p.cz, mine);
        verifiedCarves++;
        if (!java.util.Arrays.equals(mine, p.blocks)) {
            carveMismatches++;
            int first = 0;
            int n = 0;
            for (int i = 0; i < mine.length; i++) {
                if (mine[i] != p.blocks[i]) {
                    if (n++ == 0) {
                        first = i;
                    }
                }
            }
            carveReport.accept("Worker carve MISMATCH in chunk " + p.cx + ", " + p.cz + ": " + n + " blocks differ (first at index "
                    + first + "); the server thread's carve is kept");
            System.arraycopy(mine, 0, p.blocks, 0, mine.length);
            own.heights(p);
        }
        if (Long.bitCount(verifiedCarves) == 1 || verifiedCarves % 256 == 0) {
            carveReport.accept("Worker carves checked: " + verifiedCarves + ", mismatches " + carveMismatches);
        }
    }

    private Proto use(Proto p) {
        long gap = sequence - p.lastUse;
        p.lastUse = sequence;
        if (p.blocks == null) {
            if (gap < idle * 8) {
                idle = Math.min(IDLE_MAX, Math.max(idle, gap + gap / 4));
            }
            long t = System.nanoTime();
            p.blocks = p.packed.unpack();
            p.packed = null;
            unpacks++;
            packNanos += System.nanoTime() - t;
        }
        return p;
    }

    static final int QUIET_TICKS = 100;
    private long tickSequence = -1;
    private int quietTicks;

    public synchronized void tick() {
        if (sequence != tickSequence) {
            tickSequence = sequence;
            quietTicks = 0;
            return;
        }
        if (++quietTicks % QUIET_TICKS == 0) {
            pack(sequence + 1);
        }
    }

    private void packIdle() {
        if (sequence < nextPack) {
            return;
        }
        nextPack = sequence + PACK_EVERY;
        while (sequence >= nextNarrow) {
            nextNarrow += 128;
            idle = Math.max(IDLE_MIN, idle - idle / 8);
        }
        pack(sequence - idle);
    }

    private void pack(long before) {
        long t = System.nanoTime();
        for (Proto p : held.values()) {
            if (p.blocks != null && p.lastUse < before && p.task.state.get() == Task.DONE && p.task.failure == null) {
                p.packed = Packed.pack(p.blocks, packSlots, packScratch);
                p.blocks = null;
                packs++;
            }
        }
        packNanos += System.nanoTime() - t;
    }

    public synchronized void prefetch(int cx, int cz, int radius) {
        if (pool == null) {
            return;
        }
        long base = (1L << 62) - ((++sequence) << 16);
        for (int r = 0; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r && !settledAway(cx + dx, cz + dz)) {
                        proto(cx + dx, cz + dz, base + r);
                    }
                }
            }
        }
        trim();
    }

    public synchronized Proto finish(int cx, int cz) {
        long base = (++sequence) << 16;
        recordSize = Journal.HEADER;
        recordDecorations = 0;
        touched.clear();
        // Ask for the whole 7x7 first, nearest first, so the pool works on it while this thread decorates.
        for (int r = 0; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        if (r > 0 && settledAway(cx + dx, cz + dz)) {
                            continue;
                        }
                        Proto p = proto(cx + dx, cz + dz, base + r);
                        if (p.task.priority > base + r && p.task.state.get() == Task.QUEUED && pool != null) {
                            // A prefetched fill still queued: move it up.
                            if (pool.remove(p.task)) {
                                p.task.priority = base + r;
                                pool.execute(p.task);
                            }
                        }
                    }
                }
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                decorate(cx + dx, cz + dz, base);
            }
        }
        Proto c = held.get(key(cx, cz));
        if (c == null) {
            // Asked again for a chunk that settled (a world that lost the chunk it had): fill it as it would be.
            c = filled(proto(cx, cz, base));
        }
        use(c);
        boolean newly = !c.finished;
        if (newly) {
            c.finished = true;
            c.changes++;
            touched.add(c);
        }
        if (log != null && (newly || recordDecorations > 0)) {
            journal(c, newly);
        }
        c.updates = updates(c);
        release(cx, cz);
        trim();
        return c;
    }

    public FluidMarks fluidMarks() {
        return fluidMarks;
    }

    private int[] updates(Proto c) {
        return fluidMarks.finish(c.blocks, blocksOf(c.cx, c.cz - 1), blocksOf(c.cx, c.cz + 1), blocksOf(c.cx - 1, c.cz),
                blocksOf(c.cx + 1, c.cz), c.cx, c.cz, c.marks);
    }

    private char[] blocksOf(int cx, int cz) {
        Proto p = held.get(key(cx, cz));
        return p != null && p.task.state.get() == Task.DONE && p.task.failure == null ? use(p).blocks : null;
    }

    private boolean settledAway(int cx, int cz) {
        long k = key(cx, cz);
        if (held.containsKey(k)) {
            return false;
        }
        if (gone.contains(k)) {
            return true;
        }
        if (store != null && store.finished(cx, cz)) {
            gone.add(k);
            return true;
        }
        return false;
    }

    private void decorate(int cx, int cz, long base) {
        if (settledAway(cx, cz)) {
            return;
        }
        Proto center = filled(proto(cx, cz, base));
        if (center.decorated) {
            return;
        }
        int r = Region.READ;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                Proto p = filled(proto(cx + dx, cz + dz, base + 3));
                int i = (dx + r) * Region.SIDE + dz + r;
                b25[i] = p.blocks;
                w25[i] = p.worldgen;
                h25[i] = p.heights;
                m25[i] = p.marks;
                if (dx >= -1 && dx <= 1 && dz >= -1 && dz <= 1) {
                    p.changes++;
                }
            }
        }
        long t = System.nanoTime();
        region.set(cx, cz, b25, w25, h25, m25);
        region.recording = log != null;
        region.opCount = 0;
        // An old chunk being upgraded writes only below y 0 (WorldGenRegion.ensureCanWrite).
        region.writeTop = center.upgrade != null && center.upgrade.upgrading && !center.upgrade.decorateAll
                ? 0 : Integer.MAX_VALUE;
        try {
            decorator.decorate(region);
        } finally {
            region.writeTop = Integer.MAX_VALUE;
        }
        decorateNanos += System.nanoTime() - t;
        decorated++;
        center.decorated = true;
        if (log != null) {
            region.recording = false;
            int n = region.opCount;
            ensureRecord(3 + n);
            record[recordSize++] = cx;
            record[recordSize++] = cz;
            record[recordSize++] = n;
            System.arraycopy(region.ops, 0, record, recordSize, n);
            recordSize += n;
            recordDecorations++;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    touched.add(held.get(key(cx + dx, cz + dz)));
                }
            }
        }
    }

    private void ensureRecord(int more) {
        if (recordSize + more > record.length) {
            record = java.util.Arrays.copyOf(record, Math.max(recordSize + more, record.length * 2));
        }
    }

    private void journal(Proto c, boolean newly) {
        long t = System.nanoTime();
        long n = ++lsn;
        int[] order = lichenOrder();
        int lichen = 0;
        for (int i = 0; i < 6; i++) {
            lichen |= order[i] << (3 * i);
        }
        record[0] = (int) (n >>> 32);
        record[1] = (int) n;
        record[2] = c.cx;
        record[3] = c.cz;
        record[4] = newly ? 1 : 0;
        record[5] = lichen;
        record[6] = recordDecorations;
        log.append(record, recordSize);
        for (Proto p : touched) {
            p.lsn = n;
        }
        touched.clear();
        journalNanos += System.nanoTime() - t;
        journaled++;
    }

    public synchronized int replay(List<byte[]> records) {
        int applied = 0;
        int ahead = 0;
        java.util.ArrayDeque<int[]> unpacked = new java.util.ArrayDeque<>();
        for (int r = 0; r < records.size(); r++) {
            // Queue the fills of the next records' chunks, so the workers make them while this thread applies.
            for (; ahead < records.size() && ahead < r + 16; ahead++) {
                int[] q = Journal.unpack(records.get(ahead));
                unpacked.add(q);
                int at = 7;
                for (int d = q[6]; d > 0; d--) {
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            proto(q[at] + dx, q[at + 1] + dz, (++sequence) << 16);
                        }
                    }
                    at += 3 + q[at + 2];
                }
            }
            int[] q = unpacked.poll();
            long n = (long) q[0] << 32 | (q[1] & 0xFFFFFFFFL);
            long base = (++sequence) << 16;
            touched.clear();
            int at = 7;
            for (int d = q[6]; d > 0; d--) {
                int cx = q[at];
                int cz = q[at + 1];
                int ops = q[at + 2];
                at += 3;
                Proto[] chunks = new Proto[Region.CHUNKS];
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        chunks[(dx + Region.READ) * Region.SIDE + dz + Region.READ] = replayed(cx + dx, cz + dz, n, base);
                    }
                }
                for (int i = 0; i < ops; i += 2) {
                    int op = q[at + i];
                    int k = Region.opChunk(op);
                    Proto p = chunks[k];
                    if (p == null) {
                        // Only the 3x3 is written; should a write land further out, it goes where it went.
                        p = chunks[k] = replayed(cx + k / Region.SIDE - Region.READ, cz + k % Region.SIDE - Region.READ,
                                n, base);
                    }
                    if (p.lsn < n) {
                        Region.apply(op, q[at + i + 1], p.blocks, p.heights, p.marks);
                    }
                }
                at += ops;
                Proto center = chunks[Region.READ * Region.SIDE + Region.READ];
                if (center.lsn < n) {
                    center.decorated = true;
                }
            }
            if (q[4] != 0) {
                Proto c = replayed(q[2], q[3], n, base);
                if (c.lsn < n) {
                    c.finished = true;
                }
            }
            if (!touched.isEmpty()) {
                applied++;
            }
            for (Proto p : touched) {
                p.lsn = n;
            }
            touched.clear();
            lsn = Math.max(lsn, n);
            int lichen = q[5];
            int[] order = new int[6];
            for (int i = 0; i < 6; i++) {
                order[i] = lichen >> (3 * i) & 7;
            }
            setLichenOrder(order);
            trim();
        }
        return applied;
    }

    private Proto replayed(int cx, int cz, long n, long base) {
        Proto p = filled(proto(cx, cz, base));
        if (p.lsn < n && !touched.contains(p)) {
            p.changes++;
            touched.add(p);
        }
        return p;
    }

    public synchronized int dropSettled(java.util.function.BiPredicate<Integer, Integer> durable) {
        List<Proto> drop = new ArrayList<>();
        // A copy: settled() reads the held map, which is in access order.
        for (Proto p : new ArrayList<>(held.values())) {
            if (p.finished && p.task.state.get() == Task.DONE && settled(p.cx, p.cz) && durable.test(p.cx, p.cz)) {
                drop.add(p);
            }
        }
        for (Proto p : drop) {
            held.remove(key(p.cx, p.cz));
            forget(key(p.cx, p.cz));
            gone.add(key(p.cx, p.cz));
            if (store != null) {
                store.released(p.cx, p.cz, p.saved != 0, false);
            }
        }
        return drop.size();
    }

    private void release(int cx, int cz) {
        int r = Region.READ + 1;
        List<Long> drop = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                Proto p = held.get(key(cx + dx, cz + dz));
                if (p != null && p.finished && settled(p.cx, p.cz)) {
                    drop.add(key(p.cx, p.cz));
                }
            }
        }
        for (Long k : drop) {
            Proto p = held.remove(k);
            forget(k);
            gone.add(k);
            if (store != null) {
                store.released(p.cx, p.cz, p.saved != 0, p.changes != p.saved);
            }
        }
    }

    private boolean settled(int cx, int cz) {
        int r = Region.READ;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                long k = key(cx + dx, cz + dz);
                Proto p = held.get(k);
                if (p == null ? !settledAway(cx + dx, cz + dz) : !p.decorated) {
                    return false;
                }
            }
        }
        return true;
    }

    private void trim() {
        packIdle();
        if (held.size() <= cap) {
            return;
        }
        Iterator<Map.Entry<Long, Proto>> it = held.entrySet().iterator();
        while (held.size() > cap * 7 / 8 && it.hasNext()) {
            Proto p = it.next().getValue();
            int s = p.task.state.get();
            if (s == Task.RUNNING) {
                continue;
            }
            if (s == Task.QUEUED && pool != null) {
                pool.remove(p.task);
            }
            if (s == Task.DONE && store != null && p.changes != p.saved && p.task.failure == null) {
                store.save(p.cx, p.cz, encode(p));
                stored++;
            }
            it.remove();
            forget(key(p.cx, p.cz));
        }
    }

    public synchronized int saveHeld() {
        if (store == null) {
            return 0;
        }
        int n = 0;
        for (Proto p : held.values()) {
            if (p.changes != p.saved && p.task.state.get() == Task.DONE && p.task.failure == null) {
                store.save(p.cx, p.cz, encode(p));
                p.saved = p.changes;
                n++;
            }
        }
        stored += n;
        return n;
    }

    public synchronized int held() {
        return held.size();
    }

    // ---------------------------------------------------------------------------------------------
    // Saved chunks

    private static final int FORMAT = 3;
    private static final int FIXED = 4 * 4 + 1 + VOLUME * 2 + (512 + Region.HEIGHTMAPS * 256) * 4 + 256 + QUARTS;

    public static byte[] encode(Proto p) {
        ByteBuffer b = ByteBuffer.allocate(FIXED + 8 + 4 + p.marks.size() * 4);
        b.putInt(FORMAT).putInt(p.cx).putInt(p.cz).putInt(Math.max(1, p.changes));
        b.put((byte) ((p.decorated ? 1 : 0) | (p.finished ? 2 : 0)));
        b.putLong(p.lsn);
        b.asCharBuffer().put(p.blocks != null ? p.blocks : p.packed.unpack());
        b.position(b.position() + VOLUME * 2);
        b.asIntBuffer().put(p.worldgen).put(p.heights);
        b.position(b.position() + (512 + Region.HEIGHTMAPS * 256) * 4);
        b.put(p.surfaceBiomes).put(p.quarts);
        b.putInt(p.marks.size());
        for (int i = 0; i < p.marks.size(); i++) {
            b.putInt(p.marks.get(i));
        }
        return b.array();
    }

    public Proto decode(byte[] data) {
        ByteBuffer b = ByteBuffer.wrap(data);
        if (data.length < FIXED) {
            return null;
        }
        int format = b.getInt();
        int extra = format == 3 ? 8 : 0;
        if (!(format == 1 && data.length == FIXED || (format == 2 || format == 3) && data.length >= FIXED + extra + 4)) {
            return null;
        }
        Proto p = new Proto(b.getInt(), b.getInt(), this);
        p.changes = b.getInt();
        p.saved = p.changes;
        int flags = b.get();
        p.decorated = (flags & 1) != 0;
        p.finished = (flags & 2) != 0;
        if (format == 3) {
            p.lsn = b.getLong();
        }
        b.asCharBuffer().get(p.blocks);
        b.position(b.position() + VOLUME * 2);
        b.asIntBuffer().get(p.worldgen).get(p.heights);
        b.position(b.position() + (512 + Region.HEIGHTMAPS * 256) * 4);
        b.get(p.surfaceBiomes).get(p.quarts);
        if (format >= 2) {
            int n = b.getInt();
            if (n < 0 || data.length != FIXED + extra + 4 + n * 4) {
                return null;
            }
            for (int i = 0; i < n; i++) {
                p.marks.add(b.getInt());
            }
        }
        p.task.state.set(Task.DONE);
        p.lateCarved = true;
        return p;
    }

    public static int[] lichenOrder() {
        synchronized (LushCaves.DIRECTIONS) {
            return LushCaves.DIRECTIONS.clone();
        }
    }

    public static void setLichenOrder(int[] order) {
        if (order == null || order.length != 6) {
            return;
        }
        int seen = 0;
        for (int d : order) {
            if (d < 0 || d > 5) {
                return;
            }
            seen |= 1 << d;
        }
        if (seen != 63) {
            return;
        }
        synchronized (LushCaves.DIRECTIONS) {
            System.arraycopy(order, 0, LushCaves.DIRECTIONS, 0, 6);
        }
    }
}
