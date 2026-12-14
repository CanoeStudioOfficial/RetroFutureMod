package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.structure.MapGenNetherBridge;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

public final class NetherStructureSlots {

    public enum Slot {
        NONE,
        FORTRESS,
        BASTION
    }

    @FunctionalInterface
    public interface BiomeRule {
        boolean allows(World world, int chunkX, int chunkZ, Slot slot);
    }

    public static final BiomeRule VANILLA_1_16_5 = (world, chunkX, chunkZ, slot) -> {
        if (slot != Slot.BASTION) {
            return true;
        }
        Biome biome = world.getBiomeProvider().getBiome(new BlockPos((chunkX << 4) + 8, 0, (chunkZ << 4) + 8));
        return biome == null || biome.getRegistryName() == null || !"basalt_deltas".equals(biome.getRegistryName().getPath());
    };

    private static final ScatteredPlacement GRID = VanillaPlacements.V1_16_5.NETHER_BRIDGE;
    private static final int FORTRESS_BELOW = 2;
    private static final int ROLL = 5;

    @Nullable
    private static volatile BiomeRule rule;
    private static volatile boolean registered;
    private static volatile boolean fortressRuleActive;
    private static final Map<World, SharedFortress> FORTRESSES = new WeakHashMap<World, SharedFortress>();

    private NetherStructureSlots() {
    }

    public static synchronized void install(BiomeRule biomes) {
        rule = biomes;
        if (!registered) {
            registered = true;
            MinecraftForge.TERRAIN_GEN_BUS.register(new NetherStructureSlots.Events());
        }
    }

    public static boolean installed() {
        return rule != null;
    }

    public static boolean fortressRuleActive() {
        return fortressRuleActive;
    }

    public static Slot roll(long worldSeed, int chunkX, int chunkZ) {
        int spacing = GRID.spacing();
        int range = spacing - GRID.separation();
        int regionX = Math.floorDiv(chunkX, spacing);
        int regionZ = Math.floorDiv(chunkZ, spacing);
        Random random = StructureRandoms.region(worldSeed, regionX, regionZ, GRID.salt());
        int x = regionX * spacing + random.nextInt(range);
        int z = regionZ * spacing + random.nextInt(range);
        if (x != chunkX || z != chunkZ) {
            return Slot.NONE;
        }
        return random.nextInt(ROLL) < FORTRESS_BELOW ? Slot.FORTRESS : Slot.BASTION;
    }

    public static Slot startAt(World world, int chunkX, int chunkZ) {
        Slot slot = roll(world.getSeed(), chunkX, chunkZ);
        if (slot == Slot.NONE) {
            return slot;
        }
        BiomeRule biomes = rule == null ? VANILLA_1_16_5 : rule;
        return biomes.allows(world, chunkX, chunkZ, slot) ? slot : Slot.NONE;
    }

    public static boolean fortressStartsAt(World world, int chunkX, int chunkZ) {
        SharedFortress fortress;
        synchronized (FORTRESSES) {
            fortress = FORTRESSES.get(world);
        }
        return fortress != null && fortress.startsAt(chunkX, chunkZ);
    }

    public static boolean drives(World world) {
        synchronized (FORTRESSES) {
            return FORTRESSES.containsKey(world);
        }
    }

    @Nullable
    public static StructureStart savedFortress(World world, int chunkX, int chunkZ) {
        SharedFortress fortress;
        synchronized (FORTRESSES) {
            fortress = FORTRESSES.get(world);
        }
        return fortress == null ? null : fortress.saved(chunkX, chunkZ);
    }

    public static final class Events {
        Events() {
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onMapGen(InitMapGenEvent event) {
            if (event.getType() != InitMapGenEvent.EventType.NETHER_BRIDGE || rule == null) {
                return;
            }
            if (event.getNewGen() != null && event.getNewGen().getClass() == MapGenNetherBridge.class) {
                event.setNewGen(new SharedFortress());
                fortressRuleActive = true;
            } else if (!(event.getNewGen() instanceof SharedFortress)) {
                RetroFutureCore.LOGGER.warn("Another mod replaced the nether fortress generator ({}), so fortresses keep "
                        + "its placement and do not share slots with bastions.",
                        event.getNewGen() == null ? "none" : event.getNewGen().getClass().getName());
            }
        }
    }

    static final class SharedFortress extends MapGenNetherBridge {

        @Override
        public void generate(World world, int x, int z, @Nullable ChunkPrimer primer) {
            remember(world);
            super.generate(world, x, z, primer);
        }

        @Override
        public synchronized boolean generateStructure(World world, Random random, ChunkPos chunk) {
            remember(world);
            return super.generateStructure(world, random, chunk);
        }

        private void remember(World world) {
            synchronized (FORTRESSES) {
                if (FORTRESSES.get(world) != this) {
                    FORTRESSES.put(world, this);
                }
            }
        }

        @Override
        protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
            return startAt(this.world, chunkX, chunkZ) == Slot.FORTRESS;
        }

        @Override
        protected StructureStart getStructureStart(int chunkX, int chunkZ) {
            return new MapGenNetherBridge.Start(this.world, StructureRandoms.start(this.world.getSeed(), chunkX, chunkZ), chunkX, chunkZ);
        }

        boolean startsAt(int chunkX, int chunkZ) {
            return saved(chunkX, chunkZ) != null || canSpawnStructureAtCoords(chunkX, chunkZ);
        }

        @Nullable
        StructureStart saved(int chunkX, int chunkZ) {
            if (this.world == null) {
                return null;
            }
            initializeStructureData(this.world);
            return this.structureMap.get(ChunkPos.asLong(chunkX, chunkZ));
        }
    }
}
