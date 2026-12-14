package com.canoestudio.retrofuturelushcave.terrain;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.terrain.core.Journal;
import com.canoestudio.retrofuturelushcave.terrain.core.Pipeline;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.RegionFile;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

final class HeldStore implements Pipeline.Store {

    private static final byte[] FORGOTTEN = {0};

    private final WorldServer world;
    private final File dir;
    private final Map<Long, RegionFile> regions = new HashMap<>();
    private final java.util.Set<Long> noFile = new java.util.HashSet<>();
    private volatile boolean closed;
    private final Map<Long, byte[]> pending = new HashMap<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Caves & Cliffs held chunks");
        t.setDaemon(true);
        return t;
    });
    private boolean failed;

    final Journal journal;
    private List<byte[]> pendingRecords;
    private final File chunkRegions;
    private final TreeMap<Integer, List<long[]>> released = new TreeMap<>();
    private int oldest;
    private volatile int checkpointWritten = -1;
    private long savedLsn;
    private final Map<Long, int[]> headers = new HashMap<>();

    HeldStore(WorldServer world, File worldDir) {
        this.world = world;
        this.dir = new File(worldDir, RetroFutureLushCave.MOD_ID + "_terrain");
        this.journal = new Journal(new File(dir, "journal"), e -> RetroFutureLushCave.LOGGER.error("Could not "
                + "write the terrain journal: a crash from now on can cut features at the edge of the explored area.",
                e));
        String folder = world.provider.getSaveFolder();
        this.chunkRegions = new File(folder == null ? worldDir : new File(worldDir, folder), "region");
    }

    void open(Pipeline pipeline) {
        try {
            pendingRecords = journal.read();
        } catch (IOException e) {
            RetroFutureLushCave.LOGGER.error("Could not read the terrain journal in {}.", dir, e);
            pendingRecords = new ArrayList<>();
        }
        // Every segment on disk is replayed, then deleted, by recover().
        oldest = journal.segment();
        pipeline.setLog(journal, Math.max(savedLsn, Journal.last(pendingRecords)));
        if (pendingRecords.isEmpty()) {
            pendingRecords = null;
            journal.deleteBelow(oldest);
        }
    }

    void recover(Pipeline pipeline) {
        List<byte[]> records = pendingRecords;
        if (records == null) {
            return;
        }
        pendingRecords = null;
        long t = System.nanoTime();
        int applied = pipeline.replay(records);
        headers.clear();
        int dropped = pipeline.dropSettled(this::durable);
        int saved = pipeline.saveHeld();
        flush();
        saveState(pipeline.lsn());
        journal.deleteBelow(oldest);
        RetroFutureLushCave.LOGGER.info("1.18 terrain of {}: the last session did not stop cleanly; {} of {} "
                + "decoration journal records replayed onto the chunks held ahead of the explored area ({} written, {} "
                + "settled) in {} ms.", world.getWorldInfo().getWorldName(), applied, records.size(), saved, dropped,
                (System.nanoTime() - t) / 1000000L);
    }

    void beforeChunkSave() {
        journal.await(journal.submitted());
    }

    void checkpoint() {
        final int closed = journal.rotate();
        writer.execute(() -> checkpointWritten = closed);
        prune(closed);
    }

    private void prune(int closed) {
        headers.clear();
        int done = checkpointWritten;
        while (oldest <= done) {
            List<long[]> list = released.get(oldest);
            if (list != null) {
                boolean all = true;
                for (long[] e : list) {
                    if (!durable((int) (e[0] >> 32), (int) e[0])) {
                        all = false;
                        break;
                    }
                }
                if (!all && closed - oldest < 8) {
                    return;
                }
                if (!all) {
                    RetroFutureLushCave.LOGGER.warn("1.18 terrain: chunks that settled {} world saves ago are still "
                            + "not on disk; their journal segment is deleted anyway.", closed - oldest);
                }
                for (long[] e : list) {
                    if (e[1] != 0) {
                        forget((int) (e[0] >> 32), (int) e[0]);
                    }
                }
                released.remove(oldest);
            }
            oldest++;
            journal.deleteBelow(oldest);
        }
    }

    boolean durable(int cx, int cz) {
        long k = key(cx >> 5, cz >> 5);
        int[] offsets = headers.get(k);
        if (!headers.containsKey(k)) {
            File f = new File(chunkRegions, "r." + (cx >> 5) + "." + (cz >> 5) + ".mca");
            offsets = null;
            if (f.isFile()) {
                try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
                    if (r.length() >= 4096) {
                        offsets = new int[1024];
                        byte[] b = new byte[4096];
                        r.readFully(b);
                        for (int i = 0; i < 1024; i++) {
                            offsets[i] = (b[i * 4] & 255) << 24 | (b[i * 4 + 1] & 255) << 16 | (b[i * 4 + 2] & 255) << 8
                                    | b[i * 4 + 3] & 255;
                        }
                    }
                } catch (IOException e) {
                    offsets = null;
                }
            }
            headers.put(k, offsets);
        }
        return offsets != null && offsets[(cx & 31) + (cz & 31) * 32] != 0;
    }

    private static long key(int cx, int cz) {
        return (long) cx << 32 | (cz & 0xFFFFFFFFL);
    }

    private RegionFile region(int cx, int cz, boolean create) {
        long k = key(cx >> 5, cz >> 5);
        synchronized (regions) {
            if (closed) {
                return null;
            }
            RegionFile r = regions.get(k);
            if (r == null) {
                if (!create && noFile.contains(k)) {
                    return null;
                }
                File f = new File(dir, "r." + (cx >> 5) + "." + (cz >> 5) + ".mca");
                if (!create && !f.isFile()) {
                    noFile.add(k);
                    return null;
                }
                noFile.remove(k);
                dir.mkdirs();
                r = new RegionFile(f);
                regions.put(k, r);
            }
            return r;
        }
    }

    @Override
    public byte[] load(int cx, int cz) {
        byte[] waiting;
        synchronized (pending) {
            waiting = pending.get(key(cx, cz));
        }
        if (waiting != null) {
            return waiting.length > 1 ? waiting : null;
        }
        if (closed) {
            return readClosed(cx, cz);
        }
        RegionFile r = region(cx, cz, false);
        if (r == null || !r.isChunkSaved(cx & 31, cz & 31)) {
            return null;
        }
        try (DataInputStream in = r.getChunkDataInputStream(cx & 31, cz & 31)) {
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream(256 * 1024);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            byte[] data = out.toByteArray();
            return data.length > 1 ? data : null;
        } catch (IOException e) {
            RetroFutureLushCave.LOGGER.error("Could not read held chunk {}, {}; it is generated again.", cx, cz, e);
            return null;
        }
    }

    @Override
    public void save(int cx, int cz, byte[] data) {
        put(cx, cz, data);
    }

    @Override
    public void released(int cx, int cz, boolean hasEntry, boolean unsaved) {
        if (hasEntry || unsaved) {
            released.computeIfAbsent(journal.segment(), s -> new ArrayList<>()).add(new long[]{key(cx, cz),
                hasEntry ? 1 : 0});
        }
    }

    private void forget(int cx, int cz) {
        put(cx, cz, FORGOTTEN);
    }

    private void put(final int cx, final int cz, final byte[] data) {
        final long k = key(cx, cz);
        // The entry carries the number of the journal record that last changed it: that record goes first.
        final long after = journal.submitted();
        if (writer.isShutdown()) {
            // A chunk saved after close: written here, its region file opened for it and closed again.
            File f = new File(dir, "r." + (cx >> 5) + "." + (cz >> 5) + ".mca");
            dir.mkdirs();
            RegionFile r = new RegionFile(f);
            try (DataOutputStream out = r.getChunkDataOutputStream(cx & 31, cz & 31)) {
                out.write(data);
            } catch (IOException | RuntimeException e) {
                RetroFutureLushCave.LOGGER.error("Could not save held chunk {}, {} after the world closed.", cx, cz, e);
            } finally {
                try {
                    r.close();
                } catch (IOException ignored) {
                    // Written above.
                }
            }
            return;
        }
        synchronized (pending) {
            pending.put(k, data);
        }
        writer.execute(() -> {
            journal.await(after);
            try {
                RegionFile r = region(cx, cz, true);
                try (DataOutputStream out = r.getChunkDataOutputStream(cx & 31, cz & 31)) {
                    out.write(data);
                }
            } catch (IOException | RuntimeException e) {
                if (!failed) {
                    failed = true;
                    RetroFutureLushCave.LOGGER.error("Could not save held chunk {}, {}: after a restart, features "
                            + "crossing into it from the explored area may be cut.", cx, cz, e);
                }
            } finally {
                synchronized (pending) {
                    if (pending.get(k) == data) {
                        pending.remove(k);
                    }
                }
            }
        });
    }

    java.util.function.BiPredicate<Integer, Integer> upgrading;

    @Override
    public boolean finished(int cx, int cz) {
        return world.getChunkProvider().isChunkGeneratedAt(cx, cz) && (upgrading == null || !upgrading.test(cx, cz));
    }

    void flush() {
        try {
            Future<?> f = writer.submit(() -> { });
            f.get(10, TimeUnit.MINUTES);
        } catch (Exception e) {
            RetroFutureLushCave.LOGGER.error("Held chunks were not all written.", e);
        }
    }

    void close() {
        flush();
        // Forge posts WorldEvent.Unload before the world flushes its chunk writes: wait for them here, so the chunks
        // count as on disk and the journal is deleted.
        try {
            net.minecraft.world.storage.ThreadedFileIOBase.getThreadedIOInstance().waitForFinish();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        prune(journal.segment());
        journal.close();
        writer.shutdown();
        try {
            writer.awaitTermination(10, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        synchronized (regions) {
            closed = true;
            for (RegionFile r : regions.values()) {
                try {
                    r.close();
                } catch (IOException ignored) {
                    // Nothing more to write.
                }
            }
            regions.clear();
        }
    }

    private byte[] readClosed(int cx, int cz) {
        File f = new File(dir, "r." + (cx >> 5) + "." + (cz >> 5) + ".mca");
        if (!f.isFile()) {
            return null;
        }
        RegionFile r = new RegionFile(f);
        try (DataInputStream in = r.isChunkSaved(cx & 31, cz & 31) ? r.getChunkDataInputStream(cx & 31, cz & 31) : null) {
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream(256 * 1024);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            byte[] data = out.toByteArray();
            return data.length > 1 ? data : null;
        } catch (IOException e) {
            return null;
        } finally {
            try {
                r.close();
            } catch (IOException ignored) {
                // Read only.
            }
        }
    }

    // ---- decoration state

    void saveState(long lsn) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setIntArray("LichenOrder", Pipeline.lichenOrder());
        tag.setLong("Journal", lsn);
        dir.mkdirs();
        File file = new File(dir, "state.dat");
        try (FileOutputStream out = new FileOutputStream(file)) {
            CompressedStreamTools.writeCompressed(tag, out);
        } catch (IOException e) {
            RetroFutureLushCave.LOGGER.error("Could not save {}.", file, e);
        }
    }

    void loadState() {
        File file = new File(dir, "state.dat");
        if (!file.isFile()) {
            return;
        }
        try (FileInputStream in = new FileInputStream(file)) {
            NBTTagCompound tag = CompressedStreamTools.readCompressed(in);
            Pipeline.setLichenOrder(tag.getIntArray("LichenOrder"));
            savedLsn = tag.getLong("Journal");
        } catch (IOException e) {
            RetroFutureLushCave.LOGGER.error("Could not read {}.", file, e);
        }
    }
}
