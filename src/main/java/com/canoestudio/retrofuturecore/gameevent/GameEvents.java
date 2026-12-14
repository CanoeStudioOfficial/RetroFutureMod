package com.canoestudio.retrofuturecore.gameevent;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

public final class GameEvents {

    private static final Map<World, Dispatcher> WORLDS = new WeakHashMap<World, Dispatcher>();
    private static final List<Requirement> REQUIRED = new ArrayList<Requirement>();

    private GameEvents() {
    }

    // --- who wants game events ----------------------------------------------------------------

    private static final class Requirement {
        final int[] version;
        final String text;
        final BooleanSupplier enabled;

        Requirement(String version, BooleanSupplier enabled) {
            this.text = version;
            this.version = parse(version);
            this.enabled = enabled;
        }
    }

    public static synchronized void require(String version, BooleanSupplier enabled) {
        REQUIRED.add(new Requirement(version, enabled));
    }

    public static boolean active() {
        for (Requirement r : REQUIRED) {
            if (r.enabled.getAsBoolean()) {
                return true;
            }
        }
        return false;
    }

    public static boolean isAtLeast(String version) {
        int[] want = parse(version);
        for (Requirement r : REQUIRED) {
            if (compare(r.version, want) >= 0 && r.enabled.getAsBoolean()) {
                return true;
            }
        }
        return false;
    }

    public static String newest() {
        Requirement best = null;
        for (Requirement r : REQUIRED) {
            if (r.enabled.getAsBoolean() && (best == null || compare(r.version, best.version) > 0)) {
                best = r;
            }
        }
        return best == null ? null : best.text;
    }

    static int[] parse(String version) {
        String[] parts = version.split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                out[i] = 0;
            }
        }
        return out;
    }

    static int compare(int[] a, int[] b) {
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) {
                return x < y ? -1 : 1;
            }
        }
        return 0;
    }

    // --- listeners and events -----------------------------------------------------------------

    private static Dispatcher of(World world) {
        Dispatcher d = WORLDS.get(world);
        if (d == null) {
            d = new Dispatcher();
            WORLDS.put(world, d);
        }
        return d;
    }

    public static void add(World world, GameEventListener listener) {
        if (!world.isRemote) {
            of(world).add(world, listener);
        }
    }

    public static void remove(World world, GameEventListener listener) {
        if (!world.isRemote) {
            of(world).remove(listener);
        }
    }

    public static void move(World world, GameEventListener listener) {
        if (!world.isRemote) {
            of(world).move(world, listener);
        }
    }

    public static void emit(World world, GameEvent event, BlockPos pos, GameEventContext context) {
        emit(world, event, new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D), context);
    }

    public static void emit(World world, GameEvent event, Vec3d pos, GameEventContext context) {
        if (world.isRemote || !(world instanceof WorldServer) || !active()) {
            return;
        }
        of(world).emit((WorldServer) world, event, pos, context);
    }

    public static int listenerCount(World world) {
        Dispatcher d = WORLDS.get(world);
        return d == null ? 0 : d.where.size();
    }

    public static void flush(WorldServer world) {
        Dispatcher d = WORLDS.get(world);
        if (d != null) {
            d.flush(world);
        }
    }

    public static final class Events {
        @SubscribeEvent
        public void tick(TickEvent.WorldTickEvent event) {
            if (event.phase == TickEvent.Phase.END && event.world instanceof WorldServer) {
                flush((WorldServer) event.world);
            }
        }

        @SubscribeEvent
        public void unload(WorldEvent.Unload event) {
            WORLDS.remove(event.getWorld());
        }
    }

    private static final class Message implements Comparable<Message> {
        final GameEvent event;
        final Vec3d origin;
        final GameEventContext context;
        final GameEventListener listener;
        final double distanceSq;

        Message(GameEvent event, Vec3d origin, GameEventContext context, GameEventListener listener, double distanceSq) {
            this.event = event;
            this.origin = origin;
            this.context = context;
            this.listener = listener;
            this.distanceSq = distanceSq;
        }

        @Override
        public int compareTo(Message o) {
            return Double.compare(this.distanceSq, o.distanceSq);
        }
    }

    private static double blockDistanceSq(Vec3d a, Vec3d b) {
        double dx = Math.floor(a.x) - Math.floor(b.x);
        double dy = Math.floor(a.y) - Math.floor(b.y);
        double dz = Math.floor(a.z) - Math.floor(b.z);
        return dx * dx + dy * dy + dz * dz;
    }

    private static final class Dispatcher {
        final Map<Long, List<GameEventListener>> byChunk = new HashMap<Long, List<GameEventListener>>();
        final Map<GameEventListener, Long> where = new IdentityHashMap<GameEventListener, Long>();
        List<Message> queue = new ArrayList<Message>();

        private static long key(Vec3d p) {
            return ChunkPos.asLong(((int) Math.floor(p.x)) >> 4, ((int) Math.floor(p.z)) >> 4);
        }

        void add(World world, GameEventListener l) {
            Vec3d p = l.position().position(world);
            if (p == null || this.where.containsKey(l)) {
                return;
            }
            long k = key(p);
            this.where.put(l, k);
            List<GameEventListener> list = this.byChunk.get(k);
            if (list == null) {
                list = new ArrayList<GameEventListener>(2);
                this.byChunk.put(k, list);
            }
            list.add(l);
        }

        void remove(GameEventListener l) {
            Long k = this.where.remove(l);
            if (k != null) {
                List<GameEventListener> list = this.byChunk.get(k);
                if (list != null) {
                    list.remove(l);
                    if (list.isEmpty()) {
                        this.byChunk.remove(k);
                    }
                }
            }
        }

        void move(World world, GameEventListener l) {
            Vec3d p = l.position().position(world);
            Long k = this.where.get(l);
            if (p == null) {
                remove(l);
            } else if (k == null || k != key(p)) {
                remove(l);
                add(world, l);
            }
        }

        void emit(WorldServer world, GameEvent event, Vec3d origin, GameEventContext context) {
            if (this.byChunk.isEmpty()) {
                return;
            }
            int r = event.radius();
            int x0 = ((int) Math.floor(origin.x) - r) >> 4;
            int x1 = ((int) Math.floor(origin.x) + r) >> 4;
            int z0 = ((int) Math.floor(origin.z) - r) >> 4;
            int z1 = ((int) Math.floor(origin.z) + r) >> 4;
            List<Message> now = null;
            List<Message> byDistance = null;
            for (int cx = x0; cx <= x1; cx++) {
                for (int cz = z0; cz <= z1; cz++) {
                    List<GameEventListener> list = this.byChunk.get(ChunkPos.asLong(cx, cz));
                    if (list == null) {
                        continue;
                    }
                    for (GameEventListener l : new ArrayList<GameEventListener>(list)) {
                        if (!l.active()) {
                            continue;
                        }
                        Vec3d p = l.position().position(world);
                        if (p == null) {
                            continue;
                        }
                        boolean modern = l.rules() == GameEventListener.Rules.V1_20;
                        double rangeSq = modern ? blockDistanceSq(p, origin) : p.squareDistanceTo(origin);
                        if (rangeSq > (double) l.radius() * l.radius()) {
                            continue;
                        }
                        Message m = new Message(event, origin, context, l, p.squareDistanceTo(origin));
                        if (l.immediate()) {
                            if (now == null) {
                                now = new ArrayList<Message>();
                            }
                            now.add(m);
                        } else if (modern) {
                            if (byDistance == null) {
                                byDistance = new ArrayList<Message>();
                            }
                            byDistance.add(m);
                        } else {
                            this.queue.add(m);
                        }
                    }
                }
            }
            if (now != null) {
                deliver(world, now);
            }
            if (byDistance != null) {
                deliver(world, byDistance);
            }
        }

        void flush(WorldServer world) {
            if (this.queue.isEmpty()) {
                return;
            }
            List<Message> round = this.queue;
            this.queue = new ArrayList<Message>();
            deliver(world, round);
        }

        private static void deliver(WorldServer world, List<Message> messages) {
            Collections.sort(messages);
            for (Message m : messages) {
                try {
                    m.listener.handle(world, m.event, m.origin, m.context);
                } catch (RuntimeException e) {
                    RetroFutureCore.LOGGER.error("A game event listener failed on {}", m.event, e);
                }
            }
        }
    }
}
