package com.canoestudio.retrofuturelushcave.height;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import javax.annotation.Nullable;
import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

public final class HeightDimensions {

    private static final Set<Integer> EXTENDED = new HashSet<Integer>();

    public static volatile Set<Integer> serverExtended = Collections.emptySet();

    private static final Set<String> WARNED = new HashSet<String>();

    private HeightDimensions() {
    }

    public static Set<Integer> listed() {
        Set<Integer> ids = new LinkedHashSet<Integer>();
        String[] entries = ModConfig.height.dimensions;
        if (entries == null) {
            return ids;
        }
        for (String entry : entries) {
            if (entry == null || entry.trim().isEmpty()) {
                continue;
            }
            String s = entry.trim();
            int id;
            try {
                id = Integer.parseInt(s);
            } catch (NumberFormatException e) {
                warnOnce(s, "Extended height: height.dimensions entry '{}' is not a dimension id (a whole number such as -1); "
                        + "left out.", s);
                continue;
            }
            if (id == 0) {
                warnOnce(s, "Extended height: height.dimensions lists 0, the overworld. The overworld goes by its world type "
                        + "(Caves & Cliffs, or one in height.otherWorldTypes); left out.");
                continue;
            }
            ids.add(id);
        }
        return ids;
    }

    private static void infoOnce(String key, String message, Object... args) {
        synchronized (WARNED) {
            if (!WARNED.add(key)) {
                return;
            }
        }
        RetroFutureLushCave.LOGGER.info(message, args);
    }

    private static void warnOnce(String key, String message, Object... args) {
        synchronized (WARNED) {
            if (!WARNED.add(key)) {
                return;
            }
        }
        RetroFutureLushCave.LOGGER.warn(message, args);
    }

    public static boolean isListed(int dimension) {
        return dimension != 0 && listed().contains(dimension);
    }

    // ---------------------------------------------------------------------------------------------
    // Server
    // ---------------------------------------------------------------------------------------------

    static void serverWorldConstructed(World world, File saveDir) {
        int dim = world.provider.getDimension();
        File dimDir = dimensionDirectory(world.provider, saveDir);
        File file = new File(new File(dimDir, "data"), HeightHooks.DATA_FILE);
        NBTTagCompound saved = HeightHooks.readData(file);
        boolean listed = isListed(dim);
        String name = name(world.provider);
        boolean extended;
        if (saved != null && saved.hasKey("MinY") && saved.hasKey("MaxY")) {
            int min = saved.getInteger("MinY");
            int max = saved.getInteger("MaxY");
            extended = min == HeightLayout.EXTENDED_MIN_Y && max == HeightLayout.EXTENDED_MAX_Y;
            if (!extended && (min != 0 || max != 256)) {
                RetroFutureLushCave.LOGGER.warn("Extended height: {} says y {}..{} for {}; only y -64..319 or y 0..255 "
                        + "exist, so it keeps y 0-255.", file, min, max - 1, name);
            }
            if (extended && !listed) {
                infoOnce("kept " + dim, "Extended height: {} was made with y -64 to 319 and keeps it, though "
                        + "height.dimensions no longer lists it (its blocks below 0 and above 255 would be lost).", name);
            } else if (!extended && listed) {
                infoOnce("old " + dim, "Extended height: {} is in height.dimensions but was made with y 0 to 255 "
                        + "and keeps it. Delete its folder ({}) to make it again with y -64 to 319.", name, dimDir.getName());
            }
        } else if (!listed) {
            return;
        } else {
            String refusal = refusal(world, dimDir);
            extended = refusal == null;
            if (!extended) {
                RetroFutureLushCave.LOGGER.warn("Extended height: {} is in height.dimensions but keeps y 0 to 255: {}.",
                        name, refusal);
            }
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("MinY", extended ? HeightLayout.EXTENDED_MIN_Y : 0);
            tag.setInteger("MaxY", extended ? HeightLayout.EXTENDED_MAX_Y : 256);
            HeightHooks.writeData(file, tag);
        }
        if (!extended) {
            return;
        }
        String failed = extendChecked(world);
        if (failed != null) {
            RetroFutureLushCave.LOGGER.error("Extended height: {} keeps y 0 to 255 this session: {}. Another mod's world "
                    + "class or a mixin answers the build height itself.", name, failed);
            return;
        }
        synchronized (EXTENDED) {
            EXTENDED.add(dim);
        }
        // Once a session: other mods' dimensions unload when empty and load again on every visit.
        infoOnce("runs " + dim, "Extended height: {} runs from y {} to {} (its own terrain from y 0 to 255, "
                + "empty below and above).", name, Heights.minY(world), Heights.topY(world));
        HeightDimensionsPacket.broadcast();
    }

    @Nullable
    private static String refusal(World world, File dimDir) {
        if (HeightHooks.hasRegions(dimDir)) {
            return "it was generated before (" + dimDir.getName() + "/region has chunks), and its chunks have nothing "
                    + "below 0. Delete its folder to make it again with y -64 to 319";
        }
        return null;
    }

    @Nullable
    private static String extendChecked(World world) {
        ((HeightWorld) world).retrofuturelushcave$setHeight(HeightLayout.EXTENDED_MIN_Y, HeightLayout.EXTENDED_MAX_Y);
        String failed = HeightHooks.overridden();
        if (failed == null) {
            failed = probe(world);
        }
        if (failed != null) {
            ((HeightWorld) world).retrofuturelushcave$setHeight(0, 256);
        }
        return failed;
    }

    @Nullable
    private static String probe(World world) {
        int[][] cases = {{-65, 1}, {-64, 0}, {319, 0}, {320, 1}};
        for (int[] c : cases) {
            BlockPos pos = new BlockPos(0, c[0], 0);
            boolean outside = c[1] == 1;
            if (world.isOutsideBuildHeight(pos) != outside) {
                return "World.isOutsideBuildHeight(y " + c[0] + ") answers " + !outside;
            }
            if (world.isValid(pos) == outside) {
                return "World.isValid(y " + c[0] + ") answers " + outside;
            }
        }
        return null;
    }

    static void unloaded(World world) {
        if (!world.isRemote) {
            synchronized (EXTENDED) {
                EXTENDED.remove(world.provider.getDimension());
            }
        }
    }

    public static int[] extendedForClients() {
        Set<Integer> ids = new LinkedHashSet<Integer>();
        synchronized (EXTENDED) {
            ids.addAll(EXTENDED);
        }
        if (HeightContent.allowed()) {
            for (int dim : listed()) {
                if (DimensionManager.getWorld(dim) == null && willBeExtended(dim)) {
                    ids.add(dim);
                }
            }
        }
        int[] out = new int[ids.size()];
        int i = 0;
        for (int id : ids) {
            out[i++] = id;
        }
        return out;
    }

    private static boolean willBeExtended(int dim) {
        WorldServer overworld = DimensionManager.getWorld(0);
        if (overworld == null || !DimensionManager.isDimensionRegistered(dim)) {
            return false;
        }
        File saveDir = HeightHooks.saveDirectory(overworld);
        if (saveDir == null) {
            return false;
        }
        WorldProvider provider;
        try {
            provider = DimensionManager.createProviderFor(dim);
        } catch (RuntimeException e) {
            return false;
        }
        File dimDir = dimensionDirectory(provider, saveDir);
        NBTTagCompound saved = HeightHooks.readData(new File(new File(dimDir, "data"), HeightHooks.DATA_FILE));
        if (saved != null && saved.hasKey("MinY")) {
            return saved.getInteger("MinY") == HeightLayout.EXTENDED_MIN_Y;
        }
        return !HeightHooks.hasRegions(dimDir);
    }

    static File dimensionDirectory(WorldProvider provider, File saveDir) {
        String folder;
        try {
            folder = provider.getSaveFolder();
        } catch (RuntimeException e) {
            folder = "DIM" + provider.getDimension();
        }
        return folder == null ? saveDir : new File(saveDir, folder);
    }

    static String name(WorldProvider provider) {
        String type;
        try {
            type = provider.getDimensionType().getName();
        } catch (RuntimeException e) {
            type = provider.getClass().getSimpleName();
        }
        return "dimension " + provider.getDimension() + " (" + type + ")";
    }

    // ---------------------------------------------------------------------------------------------
    // Client
    // ---------------------------------------------------------------------------------------------

    public static boolean clientExtended(int dimension) {
        return dimension != 0 && serverExtended.contains(dimension);
    }
}
