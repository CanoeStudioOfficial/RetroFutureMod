package com.canoestudio.retrofuturelushcave.terrain;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.terrain.core.FluidMarks;
import com.canoestudio.retrofuturelushcave.terrain.core.Marks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class FluidUpdates {

    private static final String KEY = "PendingUpdates";
    private static final String WRITTEN_KEY = "PendingWritten";
    private static final int LAVA_LEVEL = -54;

    private static final class Pending {
        int[] updates;
        IntSet opened;
        IntSet written;

        Pending(int[] updates) {
            this.updates = updates;
        }
    }

    private static final Map<Chunk, Pending> PENDING = Collections.synchronizedMap(new WeakHashMap<Chunk, Pending>());
    private static final Set<Chunk> CHECK = Collections.newSetFromMap(new WeakHashMap<Chunk, Boolean>());

    public static long applied;
    public static long ticked;
    public static long openedTicked;
    public static long modernRuns;
    public static long nanos;
    public static long writeNanos;
    public static long writes;
    public static boolean timing;
    private static Chunk lastChunk;
    private static Pending lastPending;

    private FluidUpdates() {
    }

    static void put(Chunk chunk, int[] updates) {
        synchronized (PENDING) {
            PENDING.put(chunk, new Pending(updates));
            lastChunk = null;
        }
    }

    public static int[] pending(Chunk chunk) {
        synchronized (PENDING) {
            Pending p = PENDING.get(chunk);
            if (p == null) {
                return null;
            }
            int[] all = withOpened(p);
            return all.length == 0 ? null : all;
        }
    }

    public static int[] opened(Chunk chunk) {
        synchronized (PENDING) {
            Pending p = PENDING.get(chunk);
            return p == null || p.opened == null || p.opened.size() == 0 ? null : p.opened.toArray();
        }
    }

    public static int[] own(Chunk chunk) {
        synchronized (PENDING) {
            Pending p = PENDING.get(chunk);
            return p == null ? null : p.updates.clone();
        }
    }

    public static boolean waiting(Chunk chunk) {
        return PENDING.containsKey(chunk);
    }

    @SubscribeEvent
    public static void onDataLoad(ChunkDataEvent.Load event) {
        if (event.getWorld().isRemote) {
            return;
        }
        NBTTagCompound tag = event.getData().getCompoundTag(RetroFutureLushCave.MOD_ID);
        if (tag.hasKey(KEY)) {
            Pending p = new Pending(tag.getIntArray(KEY));
            if (tag.hasKey(WRITTEN_KEY)) {
                int[] written = tag.getIntArray(WRITTEN_KEY);
                if (written.length > 0) {
                    p.written = new IntSet();
                    for (int e : written) {
                        p.written.add(e);
                    }
                }
            }
            synchronized (PENDING) {
                PENDING.put(event.getChunk(), p);
                lastChunk = null;
            }
        }
    }

    @SubscribeEvent
    public static void onDataSave(ChunkDataEvent.Save event) {
        int[] updates;
        int[] written;
        synchronized (PENDING) {
            Pending p = PENDING.get(event.getChunk());
            if (p == null) {
                return;
            }
            updates = withOpened(p);
            written = p.written == null ? null : p.written.toArray();
        }
        NBTTagCompound root = event.getData();
        NBTTagCompound tag = root.getCompoundTag(RetroFutureLushCave.MOD_ID);
        tag.setIntArray(KEY, updates);
        if (written != null && written.length > 0) {
            tag.setIntArray(WRITTEN_KEY, written);
        }
        root.setTag(RetroFutureLushCave.MOD_ID, tag);
    }

    private static int[] withOpened(Pending p) {
        if (p.opened == null || p.opened.size() == 0) {
            return p.updates;
        }
        IntSet have = new IntSet();
        for (int e : p.updates) {
            if (Marks.kind(e) < Marks.REQUEST) {
                have.add(e & 0xFFFFF);
            }
        }
        int[] extra = p.opened.toArray();
        int[] all = java.util.Arrays.copyOf(p.updates, p.updates.length + extra.length);
        int n = p.updates.length;
        for (int e : extra) {
            if (!have.contains(e & 0xFFFFF)) {
                all[n++] = e;
            }
        }
        return n == all.length ? all : java.util.Arrays.copyOf(all, n);
    }

    // ---------------------------------------------------------------------------------------------
    // Population

    public static void populationWrite(ChunkPos populating, Chunk chunk, BlockPos pos, IBlockState state) {
        if (populating == null || PENDING.isEmpty()) {
            return;
        }
        int y = pos.getY();
        if (y < LAVA_LEVEL - 1) {
            return;
        }
        World world = chunk.getWorld();
        if (world.isRemote) {
            return;
        }
        long t = timing ? System.nanoTime() : 0L;
        synchronized (PENDING) {
            Pending p = chunk == lastChunk ? lastPending : PENDING.get(chunk);
            lastChunk = chunk;
            lastPending = p;
            if (p != null && y >= LAVA_LEVEL) {
                int key = Marks.pack(pos.getX(), y, pos.getZ(), 0);
                if (p.written == null) {
                    p.written = new IntSet();
                }
                p.written.add(key);
                if (p.opened != null) {
                    p.opened.remove(key | Marks.POST << 20);
                }
            }
            // A liquid the population places is not taken as an opening: water next to the aquifer's water changes
            // nothing (a monument's water beside the ocean's), and the one case that would (aquifer lava over placed
            // water) is left as 1.12 places it.
            if (!state.getMaterial().blocksMovement() && !state.getMaterial().isLiquid() && world instanceof WorldServer) {
                ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
                if (provider.chunkGenerator instanceof ModernGenerator) {
                    FluidMarks marks = ((ModernGenerator) provider.chunkGenerator).fluidMarks();
                    int x = pos.getX();
                    int z = pos.getZ();
                    // The fluid flows down and to the sides: the source above or beside the opening.
                    opening(world, provider, marks, chunk, x, y + 1, z);
                    opening(world, provider, marks, chunk, x - 1, y, z);
                    opening(world, provider, marks, chunk, x + 1, y, z);
                    opening(world, provider, marks, chunk, x, y, z - 1);
                    opening(world, provider, marks, chunk, x, y, z + 1);
                }
            }
        }
        writes++;
        if (timing) {
            writeNanos += System.nanoTime() - t;
        }
    }

    private static void opening(World world, ChunkProviderServer provider, FluidMarks marks, Chunk from, int x, int y, int z) {
        if (y < LAVA_LEVEL) {
            return;
        }
        int cx = x >> 4;
        int cz = z >> 4;
        // Never loads a chunk: a population only writes next to loaded ones.
        Chunk c = cx == from.x && cz == from.z ? from : provider.getLoadedChunk(cx, cz);
        if (c == null) {
            return;
        }
        Pending p = PENDING.get(c);
        if (p == null) {
            return;
        }
        int key = Marks.pack(x, y, z, 0);
        if (p.written != null && p.written.contains(key)) {
            return;
        }
        BlockPos at = new BlockPos(x, y, z);
        IBlockState state = c.getBlockState(at);
        if (!source(world, at, state) || !marks.flagged(x, y, z)) {
            return;
        }
        if (p.opened == null) {
            p.opened = new IntSet();
        }
        p.opened.add(key | Marks.POST << 20);
    }

    private static boolean source(World world, BlockPos at, IBlockState state) {
        if (state.getBlock() instanceof BlockLiquid) {
            return state.getValue(BlockLiquid.LEVEL) == 0;
        }
        return keptWater(world, at, state);
    }

    private static boolean keptWater(World world, BlockPos at, IBlockState state) {
        return state.getMaterial() != Material.AIR && !state.isOpaqueCube() && Waterlogging.isAvailable()
                && Waterlogging.hasWaterSource(world, at);
    }

    // ---------------------------------------------------------------------------------------------
    // Running the updates

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || PENDING.isEmpty()) {
            return;
        }
        Chunk chunk = event.getChunk();
        ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
        synchronized (CHECK) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Chunk c = dx == 0 && dz == 0 ? chunk : provider.getLoadedChunk(chunk.x + dx, chunk.z + dz);
                    if (c != null && PENDING.containsKey(c)) {
                        CHECK.add(c);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        run((WorldServer) event.world);
    }

    public static void run(WorldServer world) {
        List<Chunk> ready = new ArrayList<Chunk>();
        synchronized (CHECK) {
            if (CHECK.isEmpty()) {
                return;
            }
            for (java.util.Iterator<Chunk> it = CHECK.iterator(); it.hasNext(); ) {
                Chunk c = it.next();
                if (c.getWorld() != world) {
                    continue;
                }
                it.remove();
                if (c.isLoaded() && ready(world, c)) {
                    ready.add(c);
                }
            }
        }
        long t = System.nanoTime();
        for (Chunk c : ready) {
            int[] updates;
            int own;
            synchronized (PENDING) {
                Pending p = PENDING.remove(c);
                lastChunk = null;
                if (p == null) {
                    continue;
                }
                own = p.updates.length;
                updates = withOpened(p);
            }
            if (updates.length > 0) {
                apply(world, c, updates, own);
            }
        }
        nanos += System.nanoTime() - t;
    }

    public static volatile java.util.function.BiFunction<WorldServer, Chunk, Boolean> populated;

    private static boolean populated(WorldServer world, Chunk c) {
        java.util.function.BiFunction<WorldServer, Chunk, Boolean> f = populated;
        Boolean answer = f == null ? null : f.apply(world, c);
        return answer != null ? answer : c.isTerrainPopulated();
    }

    private static boolean ready(WorldServer world, Chunk c) {
        ChunkProviderServer provider = world.getChunkProvider();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Chunk n = provider.getLoadedChunk(c.x + dx, c.z + dz);
                if (n == null || dx <= 0 && dz <= 0 && !populated(world, n)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void apply(World world, Chunk chunk, int[] updates, int own) {
        int bx = chunk.x << 4;
        int bz = chunk.z << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int requests = 0;
        for (int k = 0; k < updates.length; k++) {
            int e = updates[k];
            if (Marks.kind(e) >= Marks.REQUEST) {
                // Another backport's newer feature (ModernFeatures), run after 1.18's own updates.
                requests++;
                continue;
            }
            pos.setPos(bx + Marks.x(e), Marks.y(e), bz + Marks.z(e));
            IBlockState state = world.getBlockState(pos);
            Block block = state.getBlock();
            if (block instanceof BlockLiquid) {
                BlockDynamicLiquid flowing = BlockLiquid.getFlowingBlock(state.getMaterial());
                BlockPos at = pos.toImmutable();
                if (block != flowing) {
                    // As 1.12 wakes a still liquid (BlockStaticLiquid.updateLiquid): the flowing block goes in first,
                    // and its tick is given that state. The tick takes the fluid it spreads from the state it gets
                    // (Fluidlogged API's FluidFlowHandler.updateDynamic: FluidState.of(state)), so a still state
                    // spread still blocks with no tick of their own, and the flow stopped one block out.
                    state = flowing.getDefaultState()
                            .withProperty(BlockLiquid.LEVEL, state.getValue(BlockLiquid.LEVEL));
                    world.setBlockState(at, state, 2);
                }
                // The tick at once (1.18's delay 0); a source spreads and goes back to still (placeStaticBlock).
                flowing.updateTick(world, at, state, world.rand);
                ticked++;
                if (k >= own) {
                    openedTicked++;
                }
                continue;
            }
            if (state.getMaterial() == Material.AIR) {
                // A fluid tick where no fluid is left does nothing.
                continue;
            }
            BlockPos at = pos.toImmutable();
            if (keptWater(world, at, state)) {
                // postProcessGeneration ticks the block's fluid state, then gives the block its shape. Fluidlogged
                // API runs the flowing water's tick on the water kept at the position (FluidState.of(state)).
                Blocks.FLOWING_WATER.updateTick(world, at, Blocks.FLOWING_WATER.getDefaultState(), world.rand);
                ticked++;
                if (k >= own) {
                    openedTicked++;
                }
                state = world.getBlockState(at);
                block = state.getBlock();
            }
            if (Marks.kind(e) != Marks.POST || state.getMaterial() == Material.AIR) {
                continue;
            }
            if (block instanceof BlockBush) {
                if (!((BlockBush) block).canBlockStay(world, at, state)) {
                    world.setBlockState(at, Blocks.AIR.getDefaultState(), 2);
                }
            } else {
                state.neighborChanged(world, at, Blocks.AIR, at);
            }
        }
        if (requests > 0 && world instanceof WorldServer
                && ((WorldServer) world).getChunkProvider().chunkGenerator instanceof ModernGenerator) {
            ModernFeatures modern = ((ModernGenerator) ((WorldServer) world).getChunkProvider().chunkGenerator).modern();
            if (modern != null) {
                int[] list = new int[requests];
                int n = 0;
                for (int e : updates) {
                    if (Marks.kind(e) >= Marks.REQUEST) {
                        list[n++] = e;
                    }
                }
                modern.run(world, chunk, list);
                modernRuns++;
            }
        }
        applied++;
    }

    static final class IntSet {
        private int[] keys = new int[16];
        private boolean[] used = new boolean[16];
        private int size;

        int size() {
            return size;
        }

        private int slot(int key) {
            int h = key * 0x9E3779B9;
            return (h ^ h >>> 16) & (keys.length - 1);
        }

        boolean contains(int key) {
            for (int i = slot(key); used[i]; i = (i + 1) & (keys.length - 1)) {
                if (keys[i] == key) {
                    return true;
                }
            }
            return false;
        }

        void add(int key) {
            int i = slot(key);
            for (; used[i]; i = (i + 1) & (keys.length - 1)) {
                if (keys[i] == key) {
                    return;
                }
            }
            keys[i] = key;
            used[i] = true;
            if (++size * 2 > keys.length) {
                int[] old = keys;
                boolean[] oldUsed = used;
                keys = new int[old.length * 2];
                used = new boolean[old.length * 2];
                size = 0;
                for (int j = 0; j < old.length; j++) {
                    if (oldUsed[j]) {
                        add(old[j]);
                    }
                }
            }
        }

        void remove(int key) {
            int mask = keys.length - 1;
            int i = slot(key);
            for (; used[i]; i = (i + 1) & mask) {
                if (keys[i] == key) {
                    break;
                }
            }
            if (!used[i]) {
                return;
            }
            used[i] = false;
            size--;
            // Re-place the rest of the run so lookups that probed past this slot still find their keys.
            for (int j = (i + 1) & mask; used[j]; j = (j + 1) & mask) {
                int k = keys[j];
                used[j] = false;
                size--;
                add(k);
            }
        }

        int[] toArray() {
            int[] out = new int[size];
            int n = 0;
            for (int i = 0; i < keys.length; i++) {
                if (used[i]) {
                    out[n++] = keys[i];
                }
            }
            return out;
        }
    }
}
