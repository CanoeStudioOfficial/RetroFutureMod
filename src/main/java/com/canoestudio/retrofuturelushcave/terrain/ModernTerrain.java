package com.canoestudio.retrofuturelushcave.terrain;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.height.Heights;
import com.canoestudio.retrofuturelushcave.terrain.core.Biomes;
import com.canoestudio.retrofuturelushcave.terrain.core.Climate;
import com.canoestudio.retrofuturelushcave.terrain.core.ClimateWeights;
import com.canoestudio.retrofuturelushcave.terrain.core.Editions;
import com.canoestudio.retrofuturelushcave.terrain.core.OverworldNoise;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.io.File;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class ModernTerrain {

    final OverworldNoise noise;
    final Climate climate;
    final BiomeMap map;

    private static final Map<World, ModernTerrain> WORLDS = new WeakHashMap<>();

    final int editions;
    final WorldOptions options;

    private ModernTerrain(long seed, int editions, WorldOptions options, boolean floatTerrain) {
        this.editions = editions;
        this.options = options;
        this.noise = new OverworldNoise(seed, editions, options.preset, floatTerrain);
        this.climate = weightedClimate(this.noise, editions);
        this.map = new BiomeMap();
        this.map.modded(ModdedBiomes.create(seed, this.noise, this.climate, options));
    }

    private static Climate weightedClimate(OverworldNoise noise, int editions) {
        double[] w = new double[Biomes.COUNT];
        java.util.Arrays.fill(w, 1.0D);
        for (com.canoestudio.retrofuturecore.worldgen.BiomeWeights.Registered r
                : com.canoestudio.retrofuturecore.worldgen.BiomeWeights.registered()) {
            int id = ClimateWeights.biome(r.biome);
            if (id >= 0 && Biomes.overworld(id) && net.minecraftforge.fml.common.Loader.isModLoaded(r.modid)) {
                w[id] = com.canoestudio.retrofuturecore.worldgen.BiomeWeights.weight(r.modid, r.biome);
            }
        }
        StringBuilder log = new StringBuilder();
        Climate c = ClimateWeights.create(noise, editions, w, log);
        if (log.length() > 0) {
            RetroFutureLushCave.LOGGER.info("Biome weights in the 1.18 terrain: {}", log);
        }
        return c;
    }

    static WorldOptions options(World world) {
        if (!(world.getWorldType() instanceof com.canoestudio.retrofuturelushcave.height.WorldTypeCavesAndCliffs)) {
            return WorldOptions.DEFAULT;
        }
        String raw = world.getWorldInfo().getGeneratorOptions();
        StringBuilder problem = new StringBuilder();
        WorldOptions o = WorldOptions.parse(raw, problem);
        if (problem.length() > 0) {
            RetroFutureLushCave.LOGGER.warn("This world's generator settings '{}' are {}: it gets Normal terrain.", raw, problem);
        }
        if (!o.equals(WorldOptions.DEFAULT)) {
            RetroFutureLushCave.LOGGER.info("1.18 terrain settings: {}", o);
        }
        return o;
    }

    public int preset() {
        return noise.preset;
    }

    @Nullable
    public static synchronized ModernTerrain of(World world) {
        if (world.isRemote || world.provider.getDimension() != 0
                || !(Heights.isTall(world) || com.canoestudio.retrofuturelushcave.cubic.CubicSupport.willBeCubic(world))) {
            return null;
        }
        ModernTerrain t = WORLDS.get(world);
        if (t == null) {
            int editions = decide(world);
            if (editions < 0) {
                return null;
            }
            t = new ModernTerrain(world.getSeed(), editions, options(world), floatTerrain(world.getSaveHandler().getWorldDirectory()));
            WORLDS.put(world, t);
        }
        return t;
    }

    private static final Map<World, ModernGenerator> GENERATORS = new WeakHashMap<>();

    @Nullable
    public static synchronized ModernGenerator generator(World world) {
        ModernGenerator g = GENERATORS.get(world);
        if (g != null) {
            return g;
        }
        ModernTerrain t = of(world);
        if (t == null) {
            return null;
        }
        g = new ModernGenerator(world, t);
        GENERATORS.put(world, g);
        return g;
    }

    @Nullable
    public static ModernGenerator host(World world) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
        IChunkGenerator generator = provider == null ? null : provider.chunkGenerator;
        if (generator instanceof ModernGenerator) {
            return (ModernGenerator) generator;
        }
        com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade up =
                com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade.of(world);
        if (up == null || !up.hybrid() || provider == null) {
            return null;
        }
        synchronized (ModernTerrain.class) {
            ModernGenerator g = GENERATORS.get(world);
            if (g == null) {
                ModernTerrain t = of(world);
                if (t == null) {
                    return null;
                }
                g = new ModernGenerator(world, t, true);
                GENERATORS.put(world, g);
            }
            return g;
        }
    }

    @Nullable
    public static net.minecraft.world.biome.BiomeProvider biomeProvider(World world) {
        ModernTerrain t = of(world);
        return t == null ? null : new ModernBiomeProvider(t.noise, t.climate, t.map);
    }

    public static boolean owns(World world) {
        if (!(world instanceof WorldServer)) {
            return false;
        }
        ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
        IChunkGenerator generator = provider == null ? null : provider.chunkGenerator;
        return generator instanceof ModernGenerator;
    }

    static int threads() {
        int configured = ModConfig.height.terrainThreads;
        if (configured > 0) {
            return configured;
        }
        return Math.max(1, Math.min(6, Runtime.getRuntime().availableProcessors() - 2));
    }

    static int cap() {
        long bytes = Runtime.getRuntime().maxMemory() / 16;
        return (int) Math.max(256, Math.min(2048, bytes / (210L * 1024L)));
    }

    // ---------------------------------------------------------------------------------------------
    // The choice, saved

    private static final String NOISE = "Noise";
    private static final String NOISE_263 = "26.3";

    public static boolean floatTerrain(@Nullable File dir) {
        if (dir == null) {
            return true;
        }
        File file = new File(new File(dir, "data"), DATA_FILE);
        if (!file.isFile()) {
            return true;
        }
        try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
            return NOISE_263.equals(CompressedStreamTools.readCompressed(in).getString(NOISE));
        } catch (java.io.IOException e) {
            RetroFutureLushCave.LOGGER.error("Could not read {}; this world's terrain is computed as 1.18.2's.", file, e);
            return false;
        }
    }

    private static final String DATA_FILE = RetroFutureLushCave.MOD_ID + "_terrain.dat";

    public static void chooseModern(File dir) {
        File file = new File(new File(dir, "data"), DATA_FILE);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Terrain", "1.18");
        tag.setString("Biomes", Editions.name(installedEditions()));
        tag.setString(NOISE, NOISE_263);
        file.getParentFile().mkdirs();
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
            CompressedStreamTools.writeCompressed(tag, out);
        } catch (java.io.IOException e) {
            RetroFutureLushCave.LOGGER.error("Could not write {}.", file, e);
        }
    }

    static int installedEditions() {
        int e = Editions.NONE;
        if (ModConfig.height.newerBiomes) {
            if (blocks("mud", "mangrove_log", "mangrove_leaves", "mangrove_roots", "muddy_mangrove_roots", "mangrove_propagule")) {
                e |= Editions.WILD;
            }
            if (blocks("cherry_log", "cherry_leaves", "pink_petals")) {
                e |= Editions.CHERRY;
            }
            if (net.minecraftforge.fml.common.Loader.isModLoaded("retrofuturetrickytrials")
                    && net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.containsKey(
                    new net.minecraft.util.ResourceLocation("retrofuturetrickytrials", "pale_garden"))) {
                // 1.21.5's placement (Tricky Trials covers up to 1.21.11), or 1.21.4's when the setting asks.
                e |= ModConfig.height.paleGarden1214 ? Editions.PALE : Editions.PALE | Editions.SPRING;
            }
            if (net.minecraftforge.fml.common.Loader.isModLoaded("retrofuturegamedrops")
                    && biome("retrofuturegamedrops", "sulfur_caves") && biome("retrofuturegamedrops", "dappled_forest")) {
                // 26.2's sulfur caves and 26.3's dappled forest.
                e |= Editions.GAME_DROPS;
                if (biome("retrofuturegamedrops", "ice_caves")) {
                    // 26.4's ice caves (Game Drops 1.1.0).
                    e |= Editions.DEEP_FREEZE;
                }
            }
        }
        return e;
    }

    static int installedRules() {
        if (net.minecraftforge.fml.common.Loader.isModLoaded("retrofuturegamedrops")) {
            return com.canoestudio.retrofuturelushcave.terrain.core.Rules.V263;
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("retrofuturetrickytrials")) {
            return com.canoestudio.retrofuturelushcave.terrain.core.Rules.V121;
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("retrofuturetrailsandtales")) {
            return com.canoestudio.retrofuturelushcave.terrain.core.Rules.V120;
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("retrofuturethewildupdate")) {
            return com.canoestudio.retrofuturelushcave.terrain.core.Rules.V119;
        }
        return com.canoestudio.retrofuturelushcave.terrain.core.Rules.V118;
    }

    private static boolean biome(String namespace, String path) {
        return net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.containsKey(
            new net.minecraft.util.ResourceLocation(namespace, path));
    }

    private static boolean blocks(String... names) {
        java.util.Set<String> want = new java.util.HashSet<>(java.util.Arrays.asList(names));
        for (net.minecraft.util.ResourceLocation id : net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getKeys()) {
            want.remove(id.getPath());
        }
        return want.isEmpty();
    }

    private static int decide(World world) {
        File dir = world.getSaveHandler().getWorldDirectory();
        if (dir == null) {
            return installedEditions();
        }
        File file = new File(new File(dir, "data"), DATA_FILE);
        try {
            if (file.isFile()) {
                try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
                    NBTTagCompound tag = CompressedStreamTools.readCompressed(in);
                    if (!"1.18".equals(tag.getString("Terrain"))) {
                        return -1;
                    }
                    // Worlds made before the newer biomes have no Biomes entry: 1.18.2's.
                    int e = tag.hasKey("Biomes") ? Editions.byName(tag.getString("Biomes")) : Editions.NONE;
                    if (e < 0) {
                        RetroFutureLushCave.LOGGER.warn("This world's 1.18 terrain has biomes from a newer version of "
                                + "this mod ({}); it gets 1.18.2's.", tag.getString("Biomes"));
                        e = Editions.NONE;
                    }
                    return e;
                }
            }
            String[] files = new File(dir, "region").list();
            boolean old = false;
            if (files != null) {
                for (String f : files) {
                    old |= f.endsWith(".mca");
                }
            }
            if (old) {
                RetroFutureLushCave.LOGGER.info("This Caves & Cliffs world was made before the 1.18 terrain: it keeps "
                        + "1.12's terrain (with stone below y 0), so no seam runs through it.");
            }
            int editions = old ? -1 : installedEditions();
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("Terrain", old ? "1.12" : "1.18");
            if (!old) {
                tag.setString("Biomes", Editions.name(editions));
                tag.setString(NOISE, NOISE_263);
                if (editions != Editions.NONE) {
                    RetroFutureLushCave.LOGGER.info("1.18 terrain with {}'s biomes (the installed backports have their "
                            + "blocks).", Editions.name(editions));
                }
            }
            file.getParentFile().mkdirs();
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                CompressedStreamTools.writeCompressed(tag, out);
            }
            return editions;
        } catch (java.io.IOException e) {
            RetroFutureLushCave.LOGGER.error("Could not read or save {}; this world gets the 1.18 terrain.", file, e);
            return installedEditions();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Events

    public static int biomeAt(World world, int x, int y, int z) {
        if (world.isRemote) {
            return -1;
        }
        ModernGenerator g = host(world);
        if (g == null || g.hybrid && y >= 0) {
            return -1;
        }
        return g.biome3d(x, y, z);
    }

    @SubscribeEvent
    public static void onWorldTick(net.minecraftforge.fml.common.gameevent.TickEvent.WorldTickEvent event) {
        if (event.phase == net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END && !event.world.isRemote) {
            ModernGenerator g = host(event.world);
            if (g != null) {
                g.tick();
            }
        }
    }

    @SubscribeEvent
    public static void onWorldSave(WorldEvent.Save event) {
        World world = event.getWorld();
        ModernGenerator g = world.isRemote ? null : host(world);
        if (g != null) {
            g.saveHeld();
        }
        com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade upgrade =
                com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade.of(world);
        if (upgrade != null) {
            upgrade.save();
        }
    }

    @SubscribeEvent
    public static void onChunkDataLoad(ChunkDataEvent.Load event) {
        World world = event.getWorld();
        ModernGenerator g = world == null || world.isRemote ? null : host(world);
        if (g != null) {
            g.chunkLoaded(event.getChunk(), event.getData());
        }
    }

    @SubscribeEvent
    public static void onChunkSave(ChunkDataEvent.Save event) {
        World world = event.getWorld();
        ModernGenerator g = world.isRemote ? null : host(world);
        if (g != null) {
            g.beforeChunkSave();
            g.chunkSaving(event.getChunk(), event.getData());
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        World world = event.getWorld();
        ModernGenerator g = world.isRemote ? null : host(world);
        if (g != null) {
            g.biomes3d.remove(event.getChunk().x, event.getChunk().z);
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        World world = event.getWorld();
        ModernGenerator g = world.isRemote ? null : host(world);
        if (g != null) {
            g.hybridChunkMade(event.getChunk());
            g.placeWater(event.getChunk());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onCreateSpawn(WorldEvent.CreateSpawnPosition event) {
        World world = event.getWorld();
        if (world.isRemote || event.isCanceled() || !owns(world)) {
            return;
        }
        BlockPos spawn = ((ModernGenerator) ((WorldServer) world).getChunkProvider().chunkGenerator).findSpawn();
        world.getWorldInfo().setSpawn(spawn);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        World world = event.getWorld();
        com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade upgrade =
                com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade.of(world);
        if (upgrade != null) {
            upgrade.save();
        }
        ModernGenerator g = null;
        if (!world.isRemote) {
            synchronized (ModernTerrain.class) {
                g = owns(world) ? (ModernGenerator) ((WorldServer) world).getChunkProvider().chunkGenerator
                        : GENERATORS.get(world);
                if (g != null && !owns(world) && !g.hybrid) {
                    g = null;
                }
            }
        }
        if (g != null) {
            if (g.oreVeins() != null) {
                g.oreVeins().logPlaced();
            }
            g.shutdown();
        }
        synchronized (ModernTerrain.class) {
            WORLDS.remove(world);
            GENERATORS.remove(world);
        }
    }
}
