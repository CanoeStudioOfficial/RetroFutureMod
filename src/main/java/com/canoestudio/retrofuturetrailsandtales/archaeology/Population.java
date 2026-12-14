package com.canoestudio.retrofuturetrailsandtales.archaeology;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class Population {

    private static final Map<World, Set<Long>> POPULATING = new IdentityHashMap<World, Set<Long>>();
    private static long marked;

    private Population() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new Population());
        GameRegistry.registerWorldGenerator(new Edge(true), Integer.MIN_VALUE);
        GameRegistry.registerWorldGenerator(new Edge(false), Integer.MAX_VALUE);
    }

    public static synchronized boolean active(World world) {
        if (world.isRemote) {
            return false;
        }
        Set<Long> chunks = POPULATING.get(world);
        return chunks != null && !chunks.isEmpty();
    }

    public static synchronized void begin(World world, int chunkX, int chunkZ) {
        Set<Long> chunks = POPULATING.get(world);
        if (chunks == null) {
            POPULATING.put(world, chunks = new HashSet<Long>());
        }
        if (chunks.add(ChunkPos.asLong(chunkX, chunkZ))) {
            marked++;
        }
    }

    public static synchronized long marked() {
        return marked;
    }

    public static synchronized void end(World world, int chunkX, int chunkZ) {
        Set<Long> chunks = POPULATING.get(world);
        if (chunks != null) {
            chunks.remove(ChunkPos.asLong(chunkX, chunkZ));
            if (chunks.isEmpty()) {
                POPULATING.remove(world);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void pre(PopulateChunkEvent.Pre event) {
        if (!event.getWorld().isRemote) {
            begin(event.getWorld(), event.getChunkX(), event.getChunkZ());
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            synchronized (Population.class) {
                POPULATING.clear();
            }
        }
    }

    static final class Edge implements IWorldGenerator {
        private final boolean first;

        Edge(boolean first) {
            this.first = first;
        }

        @Override
        public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
            if (world.isRemote) {
                return;
            }
            if (this.first) {
                begin(world, chunkX, chunkZ);
            } else {
                end(world, chunkX, chunkZ);
            }
        }
    }
}
