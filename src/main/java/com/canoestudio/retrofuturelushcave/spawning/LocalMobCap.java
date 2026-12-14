package com.canoestudio.retrofuturelushcave.spawning;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class LocalMobCap {

    public static final double RANGE_SQ = 16384.0D;

    private static final Map<World, State> STATES = new WeakHashMap<World, State>();

    private LocalMobCap() {
    }

    private static final class State {
        final long tick;
        final EnumCreatureType[] types = EnumCreatureType.values();
        final List<EntityPlayer> players = new ArrayList<EntityPlayer>();
        final Map<EntityPlayer, int[]> counts = new IdentityHashMap<EntityPlayer, int[]>();
        final Map<Long, List<EntityPlayer>> near = new HashMap<Long, List<EntityPlayer>>();
        final Map<Long, Boolean>[] decided;

        @SuppressWarnings("unchecked")
        State(WorldServer world) {
            this.tick = world.getTotalWorldTime();
            this.decided = new Map[this.types.length];
            for (int i = 0; i < this.types.length; i++) {
                this.decided[i] = new HashMap<Long, Boolean>();
            }
            for (EntityPlayer p : world.playerEntities) {
                if (!p.isSpectator()) {
                    this.players.add(p);
                }
            }
            for (Entity e : world.loadedEntityList) {
                this.add(e);
            }
        }

        void add(Entity e) {
            if (!(e instanceof EntityLiving) || e.isDead || this.players.isEmpty()) {
                return;
            }
            List<EntityPlayer> close = null;
            for (int i = 0; i < this.types.length; i++) {
                if (!e.isCreatureType(this.types[i], true)) {
                    continue;
                }
                if (close == null) {
                    close = this.near(MathHelper.floor(e.posX) >> 4, MathHelper.floor(e.posZ) >> 4);
                }
                for (EntityPlayer p : close) {
                    int[] c = this.counts.get(p);
                    if (c == null) {
                        c = new int[this.types.length];
                        this.counts.put(p, c);
                    }
                    c[i]++;
                }
            }
        }

        List<EntityPlayer> near(int cx, int cz) {
            Long key = key(cx, cz);
            List<EntityPlayer> out = this.near.get(key);
            if (out == null) {
                double x = (cx << 4) + 8;
                double z = (cz << 4) + 8;
                out = Collections.emptyList();
                for (EntityPlayer p : this.players) {
                    double dx = x - p.posX;
                    double dz = z - p.posZ;
                    if (dx * dx + dz * dz < RANGE_SQ) {
                        if (out.isEmpty()) {
                            out = new ArrayList<EntityPlayer>(2);
                        }
                        out.add(p);
                    }
                }
                this.near.put(key, out);
            }
            return out;
        }

        boolean canSpawn(EnumCreatureType type, int cx, int cz) {
            int i = type.ordinal();
            if (i >= this.types.length) {
                return true;
            }
            Long key = key(cx, cz);
            Boolean known = this.decided[i].get(key);
            if (known == null) {
                known = false;
                for (EntityPlayer p : this.near(cx, cz)) {
                    int[] c = this.counts.get(p);
                    if (c == null || c[i] < type.getMaxNumberOfCreature()) {
                        known = true;
                        break;
                    }
                }
                this.decided[i].put(key, known);
            }
            return known;
        }
    }

    private static Long key(int cx, int cz) {
        return (long) cx & 0xFFFFFFFFL | ((long) cz & 0xFFFFFFFFL) << 32;
    }

    private static State state(WorldServer world) {
        State s = STATES.get(world);
        if (s == null || s.tick != world.getTotalWorldTime()) {
            s = new State(world);
            STATES.put(world, s);
        }
        return s;
    }

    public static boolean canSpawn(WorldServer world, EnumCreatureType type, int chunkX, int chunkZ) {
        return state(world).canSpawn(type, chunkX, chunkZ);
    }

    public static int count(WorldServer world, EntityPlayer player, EnumCreatureType type) {
        int[] c = state(world).counts.get(player);
        return c == null ? 0 : c[type.ordinal()];
    }

    public static void forget(World world) {
        STATES.remove(world);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void potentialSpawns(WorldEvent.PotentialSpawns event) {
        if (!ModConfig.changes.localMobCap || !(event.getWorld() instanceof WorldServer) || event.getList() == null
                || event.getList().isEmpty()) {
            return;
        }
        WorldServer world = (WorldServer) event.getWorld();
        if (!canSpawn(world, event.getType(), event.getPos().getX() >> 4, event.getPos().getZ() >> 4)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void join(EntityJoinWorldEvent event) {
        World world = event.getWorld();
        if (world.isRemote || !(event.getEntity() instanceof EntityLiving)) {
            return;
        }
        State s = STATES.get(world);
        if (s != null && s.tick == world.getTotalWorldTime()) {
            s.add(event.getEntity());
        }
    }
}
