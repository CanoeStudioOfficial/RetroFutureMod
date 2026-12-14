package com.canoestudio.retrofuturevillageandpillage.village.modern;

import com.canoestudio.retrofuturecore.terrain.TerrainHeights;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

final class ModVillagePieces {

    private static final int VANILLA_WEIGHT = 4 + 20 + 20 + 3 + 15 + 3 + 3 + 15 + 8;

    private static final int TRIES = 48;

    private static final int STEP = 3;

    private static final int MAX_SLOPE = 3;

    private static final int MAX_STREET_GAP = 4;

    private static final Set<Class<?>> FAILED = Collections.synchronizedSet(new HashSet<Class<?>>());

    private static volatile boolean listed;

    private ModVillagePieces() {
    }

    static void add(World world, List<StructureComponent> components, final TerrainHeights heights, int chunkX, int chunkZ,
                    int size) {
        if (!ModConfig.villages.modPieces || components.isEmpty()) {
            return;
        }

        Map<Class<?>, VillagerRegistry.IVillageCreationHandler> handlers = handlers();
        if (handlers.isEmpty()) {
            return;
        }
        listOnce(handlers);

        Random random = new Random(world.getSeed() ^ (chunkX * 341873128712L) ^ (chunkZ * 132897987541L) ^ 0x6D6F64L);

        StructureComponent centre = components.get(0);
        StructureBoundingBox centreBox = centre.getBoundingBox();
        int cx = (centreBox.minX + centreBox.maxX) / 2;
        int cz = (centreBox.minZ + centreBox.maxZ) / 2;

        StructureVillagePieces.Start start = new StandIn(world, random, cx, cz, size);

        List<StructureVillagePieces.PieceWeight> weights = new ArrayList<StructureVillagePieces.PieceWeight>();
        Map<StructureVillagePieces.PieceWeight, VillagerRegistry.IVillageCreationHandler> owners =
                new IdentityHashMap<StructureVillagePieces.PieceWeight, VillagerRegistry.IVillageCreationHandler>();
        StructureVillagePieces.PieceWeight waystone = null;
        int modWeight = 0;

        for (Map.Entry<Class<?>, VillagerRegistry.IVillageCreationHandler> entry : handlers.entrySet()) {
            VillagerRegistry.IVillageCreationHandler handler = entry.getValue();
            if (!allowed(handler)) {
                continue;
            }
            StructureVillagePieces.PieceWeight weight;
            try {
                weight = handler.getVillagePieceWeight(random, size);
            } catch (Exception e) {
                fail(handler, e);
                continue;
            }
            if (weight == null || weight.villagePiecesLimit <= 0 || weight.villagePieceWeight <= 0) {
                continue;
            }
            owners.put(weight, handler);
            if (isWaystone(handler)) {
                waystone = weight;
            } else {
                weights.add(weight);
                modWeight += weight.villagePieceWeight;
            }
        }

        Ground ground = new Ground(heights);
        List<Plot> plots = plots(components, heights);
        if (plots.isEmpty()) {
            return;
        }

        int placed = 0;

        // The waystone first, on the plot nearest the bell.
        if (waystone != null && ModConfig.villages.waystoneNearBell) {
            sortByDistance(plots, cx, cz);
            if (place(waystone, owners.get(waystone), start, components, plots, ground, random, false)) {
                placed++;
            }
        } else if (waystone != null) {
            weights.add(waystone);
            modWeight += waystone.villagePieceWeight;
        }

        int houses = 0;
        for (StructureComponent piece : components) {
            if (piece instanceof ModernVillagePiece && ((ModernVillagePiece) piece).poolName().contains("/houses")) {
                houses++;
            }
        }
        int target = Math.min(ModConfig.villages.maxModPieces,
                (int) Math.round(houses * (double) modWeight / VANILLA_WEIGHT));
        if (modWeight > 0 && target == 0 && random.nextInt(VANILLA_WEIGHT) < modWeight) {
            target = 1;
        }

        Collections.shuffle(plots, random);
        // Only buildings actually placed count towards the target. One that cannot go anywhere - no
        // free plot, or a biome its mod will not build it in - is dropped and another drawn, rather
        // than using up a place, which is what left villages short of their mod buildings.
        int added = 0;
        while (added < target && !weights.isEmpty()) {
            StructureVillagePieces.PieceWeight pick = pick(weights, random);
            if (pick == null) {
                break;
            }
            if (place(pick, owners.get(pick), start, components, plots, ground, random, true)) {
                added++;
                placed++;
            } else {
                // Nowhere it fits in this village; stop offering it.
                weights.remove(pick);
            }
        }

        if (placed > 0) {
            RetroFutureVillageAndPillage.LOGGER.debug("Added {} mod village pieces to the 1.14 village at chunk {}, {}.",
                    placed, chunkX, chunkZ);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Placing
    // ---------------------------------------------------------------------------------------------

    private static final class Plot {
        final int x;
        final int y;
        final int z;
        final EnumFacing facing;

        Plot(int x, int y, int z, EnumFacing facing) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.facing = facing;
        }
    }

    private static List<Plot> plots(List<StructureComponent> components, TerrainHeights heights) {
        List<Plot> plots = new ArrayList<Plot>();
        for (int i = 0; i < components.size(); i++) {
            StructureComponent piece = components.get(i);
            if (!(piece instanceof ModernVillagePiece)) {
                continue;
            }
            String pool = ((ModernVillagePiece) piece).poolName();
            if (i != 0 && !pool.contains("/streets")) {
                continue;
            }
            StructureBoundingBox box = piece.getBoundingBox();
            for (int x = box.minX; x <= box.maxX; x += STEP) {
                plots.add(plot(heights, x, box.minZ - 1, EnumFacing.NORTH));
                plots.add(plot(heights, x, box.maxZ + 1, EnumFacing.SOUTH));
            }
            for (int z = box.minZ; z <= box.maxZ; z += STEP) {
                plots.add(plot(heights, box.minX - 1, z, EnumFacing.WEST));
                plots.add(plot(heights, box.maxX + 1, z, EnumFacing.EAST));
            }
        }
        return plots;
    }

    private static Plot plot(TerrainHeights heights, int x, int z, EnumFacing facing) {
        return new Plot(x, heights.height(x, z), z, facing);
    }

    private static void sortByDistance(List<Plot> plots, final int cx, final int cz) {
        Collections.sort(plots, new Comparator<Plot>() {
            @Override
            public int compare(Plot a, Plot b) {
                long da = (long) (a.x - cx) * (a.x - cx) + (long) (a.z - cz) * (a.z - cz);
                long db = (long) (b.x - cx) * (b.x - cx) + (long) (b.z - cz) * (b.z - cz);
                return Long.compare(da, db);
            }
        });
    }

    private static boolean place(StructureVillagePieces.PieceWeight weight, VillagerRegistry.IVillageCreationHandler handler,
                                 StructureVillagePieces.Start start, List<StructureComponent> components,
                                 List<Plot> plots, Ground ground, Random random, boolean anywhere) {
        if (handler == null) {
            return false;
        }
        // The waystone tries every plot, nearest the bell first; anything else gives up after a few.
        int limit = anywhere ? TRIES : plots.size();
        int tries = 0;
        for (int i = 0; i < plots.size() && tries < limit; i++) {
            Plot plot = plots.get(anywhere ? (i + random.nextInt(plots.size())) % plots.size() : i);
            tries++;
            StructureVillagePieces.Village piece;
            try {
                piece = handler.buildComponent(weight, start, components, random, plot.x, plot.y, plot.z,
                        plot.facing, 1);
            } catch (Exception e) {
                fail(handler, e);
                return false;
            }
            if (piece != null && StructureComponent.findIntersecting(components, piece.getBoundingBox()) == null
                    && ground.suits(piece.getBoundingBox(), plot.y)) {
                components.add(piece);
                weight.villagePiecesSpawned++;
                return true;
            }
        }
        return false;
    }

    private static final class Ground {
        private final TerrainHeights heights;

        Ground(TerrainHeights heights) {
            this.heights = heights;
        }

        boolean suits(StructureBoundingBox box, int streetY) {
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            long total = 0;
            int samples = 0;
            int stepX = Math.max(1, (box.maxX - box.minX) / 4);
            int stepZ = Math.max(1, (box.maxZ - box.minZ) / 4);
            for (int x = box.minX; x <= box.maxX; x += stepX) {
                for (int z = box.minZ; z <= box.maxZ; z += stepZ) {
                    if (this.heights.isWater(x, z)) {
                        return false;
                    }
                    int y = this.heights.height(x, z);
                    min = Math.min(min, y);
                    max = Math.max(max, y);
                    total += y;
                    samples++;
                }
            }
            if (samples == 0 || max - min > MAX_SLOPE) {
                return false;
            }
            int average = (int) (total / samples);
            return Math.abs(average - streetY) <= MAX_STREET_GAP;
        }
    }

    private static StructureVillagePieces.PieceWeight pick(List<StructureVillagePieces.PieceWeight> weights, Random random) {
        List<StructureVillagePieces.PieceWeight> open = new ArrayList<StructureVillagePieces.PieceWeight>();
        int total = 0;
        for (StructureVillagePieces.PieceWeight weight : weights) {
            if (weight.villagePiecesSpawned < weight.villagePiecesLimit) {
                open.add(weight);
                total += weight.villagePieceWeight;
            }
        }
        if (total <= 0) {
            return null;
        }
        int roll = random.nextInt(total);
        for (StructureVillagePieces.PieceWeight weight : open) {
            roll -= weight.villagePieceWeight;
            if (roll < 0) {
                return weight;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------
    // Handlers
    // ---------------------------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private static Map<Class<?>, VillagerRegistry.IVillageCreationHandler> handlers() {
        try {
            Field field = VillagerRegistry.class.getDeclaredField("villageCreationHandlers");
            field.setAccessible(true);
            Object value = field.get(VillagerRegistry.instance());
            if (value instanceof Map) {
                return (Map<Class<?>, VillagerRegistry.IVillageCreationHandler>) value;
            }
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not read other mods' village pieces; 1.14 villages will not have them.", e);
        }
        return Collections.emptyMap();
    }

    private static boolean isWaystone(VillagerRegistry.IVillageCreationHandler handler) {
        return handler.getClass().getName().toLowerCase(Locale.ROOT).contains("waystone");
    }

    static List<String> names(VillagerRegistry.IVillageCreationHandler handler) {
        List<String> names = new ArrayList<String>();
        String mod = modIdOf(handler.getClass());
        Class<?> component;
        try {
            component = handler.getComponentClass();
        } catch (Exception e) {
            component = handler.getClass();
        }
        names.add(mod);
        names.add(mod + ":" + component.getSimpleName());
        try {
            Field structure = handler.getClass().getDeclaredField("structureID");
            structure.setAccessible(true);
            Object id = structure.get(handler);
            if (id != null) {
                names.add(mod + ":" + id);
            }
        } catch (Exception e) {
            // Not a Recurrent Complex handler.
        }
        return names;
    }

    private static boolean allowed(VillagerRegistry.IVillageCreationHandler handler) {
        if (FAILED.contains(handler.getClass())) {
            return false;
        }
        String[] excluded = ModConfig.villages.modPieceExclusions;
        if (excluded == null || excluded.length == 0) {
            return true;
        }
        for (String name : names(handler)) {
            for (String entry : excluded) {
                if (entry != null && name.equalsIgnoreCase(entry.trim())) {
                    return false;
                }
            }
        }
        return true;
    }

    private static String modIdOf(Class<?> type) {
        try {
            File source = jarOf(type);
            for (ModContainer mod : Loader.instance().getModList()) {
                if (mod.getSource() != null && source.equals(mod.getSource().getCanonicalFile())) {
                    return mod.getModId();
                }
            }
        } catch (Exception | LinkageError e) {
            // Fall through.
        }
        return type.getName();
    }

    static File jarOf(Class<?> type) throws Exception {
        String path = type.getName().replace('.', '/') + ".class";
        java.net.URL url = type.getClassLoader().getResource(path);
        if (url != null && "jar".equals(url.getProtocol())) {
            String file = url.getPath();
            file = file.substring(0, file.indexOf("!/"));
            return new File(new java.net.URI(file)).getCanonicalFile();
        }
        return new File(type.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalFile();
    }

    private static void fail(VillagerRegistry.IVillageCreationHandler handler, Exception e) {
        if (FAILED.add(handler.getClass())) {
            RetroFutureVillageAndPillage.LOGGER.warn("Village piece from {} failed in a 1.14 village and will not be offered again "
                    + "this session.", handler.getClass().getName(), e);
        }
    }

    private static void listOnce(Map<Class<?>, VillagerRegistry.IVillageCreationHandler> handlers) {
        if (listed) {
            return;
        }
        listed = true;
        List<String> lines = new ArrayList<String>();
        for (VillagerRegistry.IVillageCreationHandler handler : handlers.values()) {
            List<String> names = names(handler);
            lines.add(names.get(names.size() - 1));
        }
        RetroFutureVillageAndPillage.LOGGER.info("Other mods' village pieces joining 1.14 villages ({}): {}", lines.size(), lines);
    }

    private static final class StandIn extends StructureVillagePieces.Start {

        StandIn(World world, Random random, int x, int z, int size) {
            super(world.getBiomeProvider(), 0, random, x, z,
                    new ArrayList<StructureVillagePieces.PieceWeight>(), size);
            // 1.12.2 makes one village in fifty a zombie village; a 1.14 village decides that itself.
            this.isZombieInfested = false;
        }
    }
}
