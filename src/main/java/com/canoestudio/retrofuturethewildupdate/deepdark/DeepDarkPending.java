package com.canoestudio.retrofuturethewildupdate.deepdark;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DeepDarkPending extends WorldSavedData {

    static final String NAME = "retrofuturethewildupdate_deepdark_pending";
    static final int REACH_BEFORE = 1, REACH_AFTER = 2;
    private static final int LOOK = 3;

    private final Map<Long, Entry> entries = new LinkedHashMap<Long, Entry>();
    private boolean running;

    static final class Entry {
        boolean features;
        final List<BlockPos> patches = new ArrayList<BlockPos>();
    }

    interface Decorator {
        void decorate(World world, int chunkX, int chunkZ, Entry entry);
    }

    public DeepDarkPending(String name) {
        super(name);
    }

    public static DeepDarkPending of(World world) {
        MapStorage storage = world.getPerWorldStorage();
        DeepDarkPending d = (DeepDarkPending) storage.getOrLoadData(DeepDarkPending.class, NAME);
        if (d == null) {
            d = new DeepDarkPending(NAME);
            storage.setData(NAME, d);
        }
        return d;
    }

    static ChunkPos populateChunk(BlockPos p) {
        return new ChunkPos((p.getX() - 8) >> 4, (p.getZ() - 8) >> 4);
    }

    public void cityPatch(BlockPos pos) {
        ChunkPos c = populateChunk(pos);
        entry(c.x, c.z).patches.add(pos.toImmutable());
        markDirty();
    }

    void features(int chunkX, int chunkZ) {
        entry(chunkX, chunkZ).features = true;
        markDirty();
    }

    public boolean isWaiting(int chunkX, int chunkZ) {
        return this.entries.containsKey(ChunkPos.asLong(chunkX, chunkZ));
    }

    public int waiting() {
        return this.entries.size();
    }

    private Entry entry(int x, int z) {
        long k = ChunkPos.asLong(x, z);
        Entry e = this.entries.get(k);
        if (e == null) {
            e = new Entry();
            this.entries.put(k, e);
        }
        return e;
    }

    void runReady(World world, int chunkX, int chunkZ, Decorator decorator) {
        if (this.running) {
            // A chunk loaded by a decoration populated a neighbor; the loop below looks again.
            return;
        }
        this.running = true;
        try {
            boolean again = true;
            while (again) {
                again = false;
                for (int x = chunkX - LOOK; x <= chunkX + LOOK; x++) {
                    for (int z = chunkZ - LOOK; z <= chunkZ + LOOK; z++) {
                        long k = ChunkPos.asLong(x, z);
                        Entry e = this.entries.get(k);
                        if (e != null && ready(world, x, z)) {
                            this.entries.remove(k);
                            markDirty();
                            decorator.decorate(world, x, z, e);
                            again = true;
                        }
                    }
                }
            }
        } finally {
            this.running = false;
        }
    }

    static final int TICK_INTERVAL = 20;

    void tick(World world, Decorator decorator) {
        if (this.running || this.entries.isEmpty() || world.getTotalWorldTime() % TICK_INTERVAL != 0) {
            return;
        }
        this.running = true;
        try {
            for (Long k : new ArrayList<Long>(this.entries.keySet())) {
                int x = (int) (long) k;
                int z = (int) (k >> 32);
                Entry e = this.entries.get(k);
                if (e != null && ready(world, x, z)) {
                    this.entries.remove(k);
                    markDirty();
                    decorator.decorate(world, x, z, e);
                }
            }
        } finally {
            this.running = false;
        }
    }

    static boolean ready(World world, int chunkX, int chunkZ) {
        IChunkProvider provider = world.getChunkProvider();
        for (int x = chunkX - REACH_BEFORE; x <= chunkX + REACH_AFTER; x++) {
            for (int z = chunkZ - REACH_BEFORE; z <= chunkZ + REACH_AFTER; z++) {
                if (provider.getLoadedChunk(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        this.entries.clear();
        NBTTagList list = tag.getTagList("chunks", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            Entry e = entry(c.getInteger("x"), c.getInteger("z"));
            e.features = c.getBoolean("features");
            NBTTagList patches = c.getTagList("patches", 4);
            for (int j = 0; j < patches.tagCount(); j++) {
                e.patches.add(BlockPos.fromLong(((net.minecraft.nbt.NBTTagLong) patches.get(j)).getLong()));
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<Long, Entry> m : this.entries.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            long k = m.getKey();
            c.setInteger("x", (int) k);
            c.setInteger("z", (int) (k >> 32));
            c.setBoolean("features", m.getValue().features);
            NBTTagList patches = new NBTTagList();
            for (BlockPos p : m.getValue().patches) {
                patches.appendTag(new net.minecraft.nbt.NBTTagLong(p.toLong()));
            }
            c.setTag("patches", patches);
            list.appendTag(c);
        }
        tag.setTag("chunks", list);
        return tag;
    }
}
