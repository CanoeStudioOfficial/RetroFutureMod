package com.canoestudio.retrofuturecore.simulation;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import com.google.common.collect.AbstractIterator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerChunkMap;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.List;

public final class SimulationDistance {

    public static final String PROPERTY = "simulation-distance";
    public static final int DEFAULT_SERVER = 10;

    private static volatile int distance;
    private static volatile int fromClient;
    private static boolean dedicated;

    public static volatile int skippedEntities;
    public static volatile int skippedTiles;
    public static volatile int deferredTicks;
    public static volatile int skippedChunks;
    public static volatile int deniedSpawns;

    private static Method despawn;
    private static boolean despawnBroken;

    private SimulationDistance() {
    }

    public static int distance() {
        return distance;
    }

    public static void set(int chunks) {
        distance = Math.max(0, chunks);
    }

    public static void fromClient(int chunks) {
        fromClient = chunks;
        if (!dedicated) {
            MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
            int want = chunks <= 0 ? 0 : Math.max(2, chunks);
            if (server != null && server.isSinglePlayer() && want != distance) {
                RetroFutureCore.LOGGER.info("Changing simulation distance to {}", want);
                distance = want;
            }
        }
    }

    public static void serverAboutToStart(MinecraftServer server) {
        dedicated = server.isDedicatedServer();
        if (dedicated) {
            // Core's simulation.forceOnServers: the distance without a 1.18+ backport (off by default).
            boolean on = Presentation.newest().isAtLeast("1.18") || com.canoestudio.retrofuturecore.CoreConfig.simulation.forceOnServers;
            int d = on ? Math.max(2, DedicatedProperties.simulationDistance(server)) : 0;
            String test = selfTest();
            if (d > 0 && test != null) {
                // A backport's headless self-test server has no players, so only spawn chunks would tick.
                RetroFutureCore.LOGGER.info("Simulation distance off for the self-test ({} is set)", test);
                d = 0;
            }
            distance = d;
            if (d > 0) {
                RetroFutureCore.LOGGER.info("Simulation distance {} ({} in server.properties{})", d, PROPERTY,
                        Presentation.newest().isAtLeast("1.18") ? "" : ", simulation.forceOnServers");
            }
        } else {
            distance = fromClient <= 0 ? 0 : Math.max(2, fromClient);
        }
    }

    @javax.annotation.Nullable
    private static String selfTest() {
        for (net.minecraftforge.fml.common.ModContainer mod : net.minecraftforge.fml.common.Loader.instance().getActiveModList()) {
            String key = mod.getModId() + ".selftest";
            if (System.getProperty(key) != null) {
                return key;
            }
        }
        return null;
    }

    // ---- The rule --------------------------------------------------------------------------------------------------

    static boolean near(World world, int cx, int cz, int reach) {
        List<EntityPlayer> players = world.playerEntities;
        for (int i = 0, n = players.size(); i < n; i++) {
            EntityPlayer p = players.get(i);
            if (Math.abs(p.chunkCoordX - cx) <= reach && Math.abs(p.chunkCoordZ - cz) <= reach) {
                return true;
            }
        }
        if (world.provider.getDimensionType().shouldLoadSpawn() && world.isSpawnChunk(cx, cz)) {
            return true;
        }
        com.google.common.collect.ImmutableSetMultimap<ChunkPos, ?> forced = persistentChunks(world);
        return !forced.isEmpty() && forced.containsKey(new ChunkPos(cx, cz));
    }

    private static final class Forced {
        final java.lang.ref.WeakReference<World> world;
        final long time;
        final com.google.common.collect.ImmutableSetMultimap<ChunkPos, ?> chunks;

        Forced(World world, long time, com.google.common.collect.ImmutableSetMultimap<ChunkPos, ?> chunks) {
            this.world = new java.lang.ref.WeakReference<World>(world);
            this.time = time;
            this.chunks = chunks;
        }
    }

    private static volatile Forced forced;

    private static com.google.common.collect.ImmutableSetMultimap<ChunkPos, ?> persistentChunks(World world) {
        long time = world.getTotalWorldTime();
        Forced f = forced;
        if (f == null || f.time != time || f.world.get() != world) {
            f = new Forced(world, time, world.getPersistentChunks());
            forced = f;
        }
        return f.chunks;
    }

    private static boolean applies(World world) {
        return distance > 0 && !world.isRemote;
    }

    public static boolean entityTicking(World world, BlockPos pos) {
        return !applies(world) || near(world, pos.getX() >> 4, pos.getZ() >> 4, distance);
    }

    public static boolean blockTicking(World world, int cx, int cz) {
        return !applies(world) || near(world, cx, cz, distance + 1);
    }

    // ---- P46's hooks -----------------------------------------------------------------------------------------------

    public static boolean entityArea(boolean loaded, World world, Entity entity) {
        if (!loaded || !applies(world)) {
            return loaded;
        }
        int cx = net.minecraft.util.math.MathHelper.floor(entity.posX) >> 4;
        int cz = net.minecraft.util.math.MathHelper.floor(entity.posZ) >> 4;
        if (near(world, cx, cz, distance) || entity.isBeingRidden() && hasPlayerPassenger(entity)) {
            return true;
        }
        skippedEntities++;
        if (entity instanceof EntityLiving && !entity.isDead) {
            checkDespawn((EntityLiving) entity);
        }
        return false;
    }

    private static boolean hasPlayerPassenger(Entity entity) {
        for (Entity e : entity.getRecursivePassengers()) {
            if (e instanceof EntityPlayer) {
                return true;
            }
        }
        return false;
    }

    private static void checkDespawn(EntityLiving entity) {
        if (despawnBroken) {
            return;
        }
        try {
            if (despawn == null) {
                despawn = ReflectionHelper.findMethod(EntityLiving.class, "despawnEntity", "func_70623_bb");
            }
            despawn.invoke(entity);
        } catch (Exception e) {
            despawnBroken = true;
            RetroFutureCore.LOGGER.warn("Simulation distance: no despawn check for entities outside it ({})", e.toString());
        }
    }

    public static boolean tileLoaded(World world, BlockPos pos, boolean allowEmpty) {
        if (!world.isBlockLoaded(pos, allowEmpty)) {
            return false;
        }
        if (blockTicking(world, pos.getX() >> 4, pos.getZ() >> 4)) {
            return true;
        }
        skippedTiles++;
        return false;
    }

    public static boolean scheduledTickLoaded(World world, BlockPos from, BlockPos to) {
        // The distance first: a few comparisons per player, where isAreaLoaded walks the chunk map. Both refusals
        // wait the same way, and outside the distance is most of what waits (thousands of water and lava ticks a tick
        // over new terrain or a melting frozen ocean: isAreaLoaded was 27% of a 108 ms client tick, Spark 2026-11-28).
        if (!entityTicking(world, from)) {
            deferredTicks++;
            return false;
        }
        return world.isAreaLoaded(from, to);
    }

    public static Iterator<Chunk> randomTickChunks(World world, Iterator<Chunk> chunks) {
        if (!applies(world)) {
            return world.getPersistentChunkIterable(chunks);
        }
        Iterator<Chunk> all = world.getPersistentChunkIterable(simulatedChunks(world, chunks));
        return new AbstractIterator<Chunk>() {
            @Override
            protected Chunk computeNext() {
                while (all.hasNext()) {
                    Chunk c = all.next();
                    if (blockTicking(world, c.x, c.z)) {
                        return c;
                    }
                    skippedChunks++;
                    c.enqueueRelightChecks();
                    c.onTick(false);
                }
                return endOfData();
            }
        };
    }

    public static final String LIGHTNING_HOOKED = "retrofuturecore.p46.lightning";

    private static java.lang.reflect.Field entries;
    private static boolean entriesBroken;
    public static volatile int fartherChunks;

    @SuppressWarnings("unchecked")
    private static Iterator<Chunk> simulatedChunks(final World world, Iterator<Chunk> vanilla) {
        if (entriesBroken || !(world instanceof WorldServer) || System.getProperty(LIGHTNING_HOOKED) == null) {
            return vanilla;
        }
        PlayerChunkMap map = ((WorldServer) world).getPlayerChunkMap();
        List<PlayerChunkMapEntry> list;
        try {
            if (entries == null) {
                entries = ReflectionHelper.findField(PlayerChunkMap.class, "entries", "field_111193_e");
            }
            list = (List<PlayerChunkMapEntry>) entries.get(map);
        } catch (Exception e) {
            entriesBroken = true;
            RetroFutureCore.LOGGER.warn("Simulation distance: random ticks stay within 128 blocks of a player ({})", e.toString());
            return vanilla;
        }
        final Iterator<PlayerChunkMapEntry> it = list.iterator();
        return new AbstractIterator<Chunk>() {
            @Override
            protected Chunk computeNext() {
                while (it.hasNext()) {
                    PlayerChunkMapEntry entry = it.next();
                    Chunk chunk = entry.getChunk();
                    if (chunk == null) {
                        continue;
                    }
                    if (!chunk.isLightPopulated() && chunk.isTerrainPopulated() || !chunk.wasTicked()) {
                        return chunk;
                    }
                    if (blockTicking(world, chunk.x, chunk.z)) {
                        if (!entry.hasPlayerMatchingInRange(128.0D, NOT_SPECTATOR)) {
                            fartherChunks++;
                        }
                        return chunk;
                    }
                }
                return endOfData();
            }
        };
    }

    private static final com.google.common.base.Predicate<EntityPlayerMP> NOT_SPECTATOR = new com.google.common.base.Predicate<EntityPlayerMP>() {
        @Override
        public boolean apply(@javax.annotation.Nullable EntityPlayerMP player) {
            return player != null && !player.isSpectator();
        }
    };

    public static boolean lightning(WorldProvider provider, Chunk chunk) {
        if (!provider.canDoLightning(chunk)) {
            return false;
        }
        World world = chunk.getWorld();
        // updateBlocks strikes only while it thunders (its own flag1, read before the loop), so without thunder the
        // answer is never used: skip the player search, asked for every chunk every tick (0.25% of the server thread
        // flying into new chunks, 2026-12-01 Spark profile). Weather only changes in updateWeather, before the loop.
        if (!world.isThundering()) {
            return false;
        }
        if (!applies(world) || !(world instanceof WorldServer)) {
            return true;
        }
        PlayerChunkMapEntry entry = ((WorldServer) world).getPlayerChunkMap().getEntry(chunk.x, chunk.z);
        if (entry != null && entry.hasPlayerMatchingInRange(128.0D, NOT_SPECTATOR)) {
            return true;
        }
        com.google.common.collect.ImmutableSetMultimap<ChunkPos, ?> forced = persistentChunks(world);
        return !forced.isEmpty() && forced.containsKey(chunk.getPos());
    }

    // ---- Natural spawning ------------------------------------------------------------------------------------------

    public static final class Events {
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onPotentialSpawns(WorldEvent.PotentialSpawns event) {
            World world = event.getWorld();
            if (world instanceof WorldServer && applies(world) && !event.isCanceled() && !entityTicking(world, event.getPos())) {
                deniedSpawns++;
                event.setCanceled(true);
            }
        }
    }
}
