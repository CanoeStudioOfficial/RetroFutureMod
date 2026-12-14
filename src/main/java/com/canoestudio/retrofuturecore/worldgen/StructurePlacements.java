package com.canoestudio.retrofuturecore.worldgen;

import com.canoestudio.retrofuturecore.presentation.GameVersion;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;
import com.canoestudio.retrofuturecore.terrain.RtgBiomes;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public final class StructurePlacements {

    static final Logger LOG = LogManager.getLogger("RetroFutureCore");

    public static final String DESERT_PYRAMID = "desert_pyramid";
    public static final String JUNGLE_PYRAMID = "jungle_pyramid";
    public static final String SWAMP_HUT = "swamp_hut";
    public static final String IGLOO = "igloo";
    public static final String OCEAN_MONUMENT = "ocean_monument";
    public static final String MANSION = "mansion";

    public enum BiomePoint {
        LEGACY,
        BLOCK_9_9,
        QUART_CENTER;

        public int blockOffset() {
            switch (this) {
                case QUART_CENTER:
                    return 10;
                case BLOCK_9_9:
                    return 9;
                default:
                    return 8;
            }
        }

        @Nullable
        public Biome read(BiomeProvider provider, int chunkX, int chunkZ) {
            switch (this) {
                case QUART_CENTER: {
                    Biome[] cell = provider.getBiomesForGeneration(null, (chunkX << 2) + 2, (chunkZ << 2) + 2, 1, 1);
                    return cell == null || cell.length == 0 ? null : cell[0];
                }
                case BLOCK_9_9:
                    return provider.getBiome(new BlockPos((chunkX << 4) + 9, 0, (chunkZ << 4) + 9));
                default:
                    return provider.getBiome(new BlockPos((chunkX << 4) + 8, 0, (chunkZ << 4) + 8));
            }
        }
    }

    public static final class Grid {
        public final String kind;
        public final GameVersion version;
        public final ScatteredPlacement placement;

        Grid(String kind, GameVersion version, ScatteredPlacement placement) {
            this.kind = kind;
            this.version = version;
            this.placement = placement;
        }

        @Override
        public String toString() {
            return this.kind + " " + this.placement.spacing() + "/" + this.placement.separation() + " salt "
                    + this.placement.salt() + " (" + this.version + ")";
        }
    }

    public static final class Version {
        private final GameVersion version;

        Version(GameVersion version) {
            this.version = version;
        }

        public GameVersion version() {
            return this.version;
        }

        public Version biomePoint(BiomePoint point) {
            synchronized (StructurePlacements.class) {
                POINTS.put(this.version, point);
            }
            return this;
        }

        public Version grid(String kind, int spacing, int separation, int salt) {
            return grid(kind, spacing, separation, salt, false);
        }

        public Version grid(String kind, int spacing, int separation, int salt, boolean triangular) {
            Grid g = new Grid(kind, this.version, new ScatteredPlacement(spacing, separation, salt, triangular));
            synchronized (StructurePlacements.class) {
                TreeMap<GameVersion, Grid> byVersion = GRIDS.get(kind);
                if (byVersion == null) {
                    byVersion = new TreeMap<GameVersion, Grid>();
                    GRIDS.put(kind, byVersion);
                }
                byVersion.put(this.version, g);
            }
            return this;
        }

        public Version strongholdBiome(String biome, boolean allowed) {
            synchronized (StructurePlacements.class) {
                TreeMap<GameVersion, Boolean> byVersion = STRONGHOLD.get(biome);
                if (byVersion == null) {
                    byVersion = new TreeMap<GameVersion, Boolean>();
                    STRONGHOLD.put(biome, byVersion);
                }
                byVersion.put(this.version, allowed);
            }
            return this;
        }

        public Version structureBiome(String kind, String biome) {
            synchronized (StructurePlacements.class) {
                Map<String, GameVersion> names = EXTRA_BIOMES.get(kind);
                if (names == null) {
                    names = new HashMap<String, GameVersion>();
                    EXTRA_BIOMES.put(kind, names);
                }
                GameVersion old = names.get(biome);
                if (old == null || this.version.compareTo(old) < 0) {
                    names.put(biome, this.version);
                }
            }
            return this;
        }
    }

    private static final TreeSet<GameVersion> VERSIONS = new TreeSet<GameVersion>();
    private static final TreeMap<GameVersion, BiomePoint> POINTS = new TreeMap<GameVersion, BiomePoint>();
    private static final Map<String, TreeMap<GameVersion, Grid>> GRIDS = new HashMap<String, TreeMap<GameVersion, Grid>>();
    private static final Map<String, TreeMap<GameVersion, Boolean>> STRONGHOLD = new HashMap<String, TreeMap<GameVersion, Boolean>>();
    private static final Map<String, Map<String, GameVersion>> EXTRA_BIOMES = new HashMap<String, Map<String, GameVersion>>();

    private StructurePlacements() {
    }

    public static synchronized Version version(String version) {
        GameVersion v = GameVersion.parse(version);
        if (!v.isAtLeast("1.13")) {
            throw new IllegalArgumentException("a backport brings 1.13 or later, not " + version);
        }
        if (VERSIONS.add(v)) {
            ModContainer mod = Loader.instance().activeModContainer();
            LOG.info("Structure placement: {} registered by {}", v, mod == null ? "unknown" : mod.getModId());
        }
        return new Version(v);
    }

    public static GameVersion newest() {
        GameVersion p = Presentation.installedNewest();
        synchronized (StructurePlacements.class) {
            if (!VERSIONS.isEmpty() && VERSIONS.last().compareTo(p) > 0) {
                return VERSIONS.last();
            }
        }
        return p;
    }

    public static boolean isAtLeast(String version) {
        return newest().isAtLeast(version);
    }

    @Nullable
    public static synchronized Grid grid(String kind) {
        TreeMap<GameVersion, Grid> byVersion = GRIDS.get(kind);
        return byVersion == null || byVersion.isEmpty() ? null : byVersion.lastEntry().getValue();
    }

    public static ScatteredPlacement placement(String kind, ScatteredPlacement fallback) {
        Grid g = grid(kind);
        return g == null ? fallback : g.placement;
    }

    public static BiomePoint biomePoint() {
        GameVersion newest = newest();
        synchronized (StructurePlacements.class) {
            if (!POINTS.isEmpty() && POINTS.lastKey().compareTo(newest) >= 0) {
                return POINTS.lastEntry().getValue();
            }
        }
        return newest.isAtLeast("1.16") ? BiomePoint.QUART_CENTER : newest.isAtLeast("1.13") ? BiomePoint.BLOCK_9_9 : BiomePoint.LEGACY;
    }

    @Nullable
    public static Biome biomeAt(BiomeProvider provider, int chunkX, int chunkZ) {
        return biomePoint().read(provider, chunkX, chunkZ);
    }

    @Nullable
    public static Biome biomeAt(World world, int chunkX, int chunkZ) {
        BiomePoint point = biomePoint();
        if (RtgBiomes.handles(world)) {
            int offset = point.blockOffset();
            Biome biome = RtgBiomes.biomeAt(world, (chunkX << 4) + offset, (chunkZ << 4) + offset);
            if (biome != null) {
                return biome;
            }
        }
        return point.read(world.getBiomeProvider(), chunkX, chunkZ);
    }

    @Nullable
    public static synchronized Boolean strongholdBiome(Biome biome) {
        ResourceLocation name = biome.getRegistryName();
        if (name == null) {
            return null;
        }
        TreeMap<GameVersion, Boolean> exact = STRONGHOLD.get(name.toString());
        if (exact != null && !exact.isEmpty()) {
            return exact.lastEntry().getValue();
        }
        TreeMap<GameVersion, Boolean> path = STRONGHOLD.get(name.getPath());
        return path == null || path.isEmpty() ? null : path.lastEntry().getValue();
    }

    public static synchronized boolean isExtraBiome(String kind, @Nullable Biome biome) {
        ResourceLocation name = biome == null ? null : biome.getRegistryName();
        Map<String, GameVersion> names = EXTRA_BIOMES.get(kind);
        if (name == null || names == null) {
            return false;
        }
        return names.containsKey(name.toString()) || names.containsKey(name.getPath());
    }

    public static synchronized String describe() {
        StringBuilder s = new StringBuilder("newest ").append(newest()).append(", biome point ").append(biomePoint());
        for (String kind : new TreeSet<String>(GRIDS.keySet())) {
            s.append("; ").append(grid(kind));
        }
        return s.toString();
    }
}
