package com.canoestudio.retrofuturecore.presentation;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SpawnProgress {

    public static final int SPAWN_RADIUS = 12;
    public static final int GRID_RADIUS = 21;
    public static final int PLAYER_RADIUS = 3;
    public static final int PLAYER_VIEW_RADIUS = PLAYER_RADIUS + 2;
    static final int SERVER_WEIGHT = 10;
    private static final long JOIN_WAIT_MS = 120000L;
    private static final long JOINED_WAIT_MS = 40000L;

    private static final String[][] AREA_OWNERS = {
            {"retrofuturetrailsandtales", "com.canoestudio.retrofuturetrailsandtales.mechanics.SpawnChunks"},
            {"retrofuturetrickytrials", "com.canoestudio.retrofuturetrickytrials.tweaks.SpawnChunks"},
    };

    private static final ConcurrentHashMap<Integer, Map<Long, Chunk>> CHUNKS = new ConcurrentHashMap<Integer, Map<Long, Chunk>>();
    private static volatile boolean active;
    private static volatile boolean playerStage;
    private static volatile boolean playerJoined;
    private static volatile int dimension;
    private static volatile long stageEnds;
    @Nullable
    public static volatile Integer testRadius;
    private static volatile boolean worldMade;
    @Nullable
    private static volatile ChunkPos center;
    private static volatile int prepared = SPAWN_RADIUS;
    @Nullable
    private static volatile Snapshot last;

    private SpawnProgress() {
    }

    public static void start() {
        CHUNKS.clear();
        center = null;
        worldMade = false;
        playerStage = false;
        playerJoined = false;
        dimension = 0;
        prepared = SPAWN_RADIUS;
        last = null;
        active = true;
    }

    public static void finish(boolean playerJoins) {
        if (active && playerJoins && prepared < 0) {
            stageEnds = System.currentTimeMillis() + JOIN_WAIT_MS;
            playerStage = true;
            return;
        }
        end();
    }

    public static void release() {
        if (playerStage) {
            end();
        }
    }

    public static void stop() {
        if (active) {
            end();
        }
    }

    private static void end() {
        if (active) {
            last = snapshot(GRID_RADIUS);
        }
        active = false;
        playerStage = false;
        CHUNKS.clear();
    }

    public static boolean isPlayerStage() {
        return active && playerStage;
    }

    public static boolean playerJoined() {
        return active && playerStage && playerJoined;
    }

    public static boolean playerAreaLoaded() {
        if (!isPlayerStage()) {
            return true;
        }
        return playerJoined && fullAround(PLAYER_RADIUS) == (PLAYER_RADIUS * 2 + 1) * (PLAYER_RADIUS * 2 + 1);
    }

    public static void loadBegins() {
        if (!active) {
            last = null;
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean showsGrid() {
        return active ? worldMade || center != null : last != null;
    }

    @Nullable
    public static ChunkPos center() {
        if (!active) {
            Snapshot s = last;
            return s == null ? null : s.center;
        }
        return center;
    }

    public static int preparedRadius() {
        if (!active) {
            Snapshot s = last;
            return s == null ? SPAWN_RADIUS : s.prepared;
        }
        return prepared;
    }

    @Nullable
    public static Snapshot last() {
        return last;
    }

    @Nullable
    public static LoadingStatus status(int dx, int dz) {
        if (!active) {
            Snapshot s = last;
            return s == null ? null : s.at(dx, dz);
        }
        ChunkPos c = center;
        if (c == null) {
            return null;
        }
        if (playerStage && playerJoined && Math.max(Math.abs(dx), Math.abs(dz)) > PLAYER_VIEW_RADIUS) {
            return null;
        }
        return statusAt(c.x + dx, c.z + dz);
    }

    public static int percent() {
        if (!active) {
            Snapshot s = last;
            return s == null ? 0 : s.percent;
        }
        ChunkPos c = center;
        if (c == null) {
            return 0;
        }
        int r = prepared;
        if (r < 0) {
            // LevelLoadProgressTracker: the server's start weighs 10, each of the player's 49 chunks 1.
            int player = (PLAYER_RADIUS * 2 + 1) * (PLAYER_RADIUS * 2 + 1);
            if (!playerStage) {
                return 0;
            }
            int loaded = playerJoined ? fullAround(PLAYER_RADIUS) : 0;
            return Math.min(100, (SERVER_WEIGHT + loaded) * 100 / (SERVER_WEIGHT + player));
        }
        int side = r * 2 + 1;
        return Math.min(100, loadedAround(r) * 100 / (side * side));
    }

    private static int loadedAround(int r) {
        ChunkPos c = center;
        if (c == null) {
            return 0;
        }
        Map<Long, Chunk> chunks = chunks(dimension);
        int loaded = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (chunks.containsKey(ChunkPos.asLong(c.x + dx, c.z + dz))) {
                    loaded++;
                }
            }
        }
        return loaded;
    }

    private static int fullAround(int r) {
        ChunkPos c = center;
        if (c == null) {
            return 0;
        }
        int full = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (statusAt(c.x + dx, c.z + dz) == LoadingStatus.FULL) {
                    full++;
                }
            }
        }
        return full;
    }

    private static Map<Long, Chunk> chunks(int dim) {
        Map<Long, Chunk> chunks = CHUNKS.get(dim);
        if (chunks == null) {
            chunks = new ConcurrentHashMap<Long, Chunk>();
            Map<Long, Chunk> before = CHUNKS.putIfAbsent(dim, chunks);
            if (before != null) {
                chunks = before;
            }
        }
        return chunks;
    }

    public static Snapshot snapshot(int radius) {
        int side = radius * 2 + 1;
        LoadingStatus[] cells = new LoadingStatus[side * side];
        for (int z = 0; z < side; z++) {
            for (int x = 0; x < side; x++) {
                cells[z * side + x] = status(x - radius, z - radius);
            }
        }
        return new Snapshot(radius, cells, percent(), center(), preparedRadius());
    }

    @Nullable
    private static LoadingStatus statusAt(int x, int z) {
        Map<Long, Chunk> chunks = chunks(dimension);
        Chunk chunk = chunks.get(ChunkPos.asLong(x, z));
        if (chunk == null) {
            return null;
        }
        if (!chunk.isTerrainPopulated()) {
            return LoadingStatus.LIQUID_CARVERS;
        }
        boolean allGenerated = true;
        boolean allPopulated = true;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                Chunk n = chunks.get(ChunkPos.asLong(x + dx, z + dz));
                if (n == null) {
                    allGenerated = false;
                    allPopulated = false;
                } else if (!n.isTerrainPopulated()) {
                    allPopulated = false;
                }
            }
        }
        return allPopulated ? LoadingStatus.FULL : allGenerated ? LoadingStatus.LIGHT : LoadingStatus.FEATURES;
    }

    static int areaRadius() {
        Integer test = testRadius;
        if (test != null) {
            return test < 0 ? -1 : test;
        }
        for (String[] owner : AREA_OWNERS) {
            if (!Loader.isModLoaded(owner[0])) {
                continue;
            }
            try {
                Method m = Class.forName(owner[1]).getMethod("prepareBlocks");
                int blocks = ((Number) m.invoke(null)).intValue();
                return blocks < 0 ? -1 : blocks / 16;
            } catch (ReflectiveOperationException | RuntimeException e) {
                RetroFutureCore.LOGGER.debug("Loading screen: no spawn area size from {} ({})", owner[0], e.toString());
            }
        }
        return SPAWN_RADIUS;
    }

    public static final class Events {

        @SubscribeEvent
        public void onChunkLoad(ChunkEvent.Load event) {
            World world = event.getWorld();
            if (active && !world.isRemote) {
                Chunk chunk = event.getChunk();
                chunks(world.provider.getDimension()).put(ChunkPos.asLong(chunk.x, chunk.z), chunk);
            }
        }

        @SubscribeEvent
        public void onChunkUnload(ChunkEvent.Unload event) {
            World world = event.getWorld();
            if (active && !world.isRemote) {
                chunks(world.provider.getDimension()).remove(ChunkPos.asLong(event.getChunk().x, event.getChunk().z));
            }
        }

        @SubscribeEvent
        public void onJoin(EntityJoinWorldEvent event) {
            World world = event.getWorld();
            Entity entity = event.getEntity();
            if (playerStage && !playerJoined && active && !world.isRemote && entity instanceof EntityPlayerMP
                    && !(entity instanceof FakePlayer)) {
                dimension = world.provider.getDimension();
                center = new ChunkPos(MathHelper.floor(entity.posX) >> 4, MathHelper.floor(entity.posZ) >> 4);
                stageEnds = System.currentTimeMillis() + JOINED_WAIT_MS;
                playerJoined = true;
            }
        }

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END && playerStage && System.currentTimeMillis() > stageEnds) {
                release();
            }
        }

        @SubscribeEvent
        public void onWorldMade(AttachCapabilitiesEvent<World> event) {
            World world = event.getObject();
            if (active && world != null && !world.isRemote && world.provider != null && world.provider.getDimension() == 0) {
                worldMade = true;
            }
        }

        @SubscribeEvent
        public void onWorldLoad(WorldEvent.Load event) {
            World world = event.getWorld();
            if (active && !world.isRemote && world.provider.getDimension() == 0) {
                BlockPos spawn = world.getSpawnPoint();
                prepared = areaRadius();
                center = new ChunkPos(spawn.getX() >> 4, spawn.getZ() >> 4);
                worldMade = true;
            }
        }
    }

    public static final class Snapshot {
        public final int radius;
        public final int side;
        public final LoadingStatus[] cells;
        public final int percent;
        @Nullable
        public final ChunkPos center;
        public final int prepared;

        Snapshot(int radius, LoadingStatus[] cells, int percent, @Nullable ChunkPos center, int prepared) {
            this.radius = radius;
            this.side = radius * 2 + 1;
            this.cells = cells;
            this.percent = percent;
            this.center = center;
            this.prepared = prepared;
        }

        @Nullable
        public LoadingStatus at(int dx, int dz) {
            if (Math.abs(dx) > this.radius || Math.abs(dz) > this.radius) {
                return null;
            }
            return this.cells[(dz + this.radius) * this.side + dx + this.radius];
        }
    }
}
