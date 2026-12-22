package com.canoestudio.retrofuturenetherupdate.biome;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.io.File;
import java.util.Locale;

/**
 * Whose nether a world gets when another mod (Biomes O' Plenty) has replaced it: {@code biomes.otherMods}, decided per
 * world and saved in it ({@code data/retrofuturenetherupdate_nether.dat}), so a world's nether never changes generator
 * under it.
 *
 * <ul>
 *   <li>A world with a saved mode keeps it.</li>
 *   <li>A world without one whose nether was generated before (it has {@code DIM-1/region/*.mca}) was made before 1.2.1,
 *       which had only {@code overrideOtherMods}: on, the 1.16 nether replaced the other mod's (OURS); off, the 1.16
 *       biomes stepped aside (THEIRS). The migrated setting says which ({@code overrideOtherMods=true} became
 *       {@code otherMods=OURS}), so such a world keeps OURS when the setting is OURS and THEIRS otherwise.</li>
 *   <li>Any other world takes the setting.</li>
 * </ul>
 * Decided when the overworld loads, which on a server is before the nether is made (dimension 0 is the first in
 * {@code DimensionManager}'s order), by registering dimension -1 with this mod's provider or the other mod's.
 * {@code /netherbiomes} changes a world's saved mode for its next start.
 */
public final class NetherMode {

    public static final String DATA = RetroFutureNetherUpdate.MOD_ID + "_nether";

    /** This mod's dimension type; null until post-init made it (or never, with no nether or the biomes off). */
    @Nullable
    private static DimensionType ours;
    /** The other mod's dimension type; null when the nether was vanilla's. */
    @Nullable
    private static DimensionType theirs;
    private static volatile ModConfig.OtherMods current;

    private NetherMode() {
    }

    /** Called once from post-init with the two dimension types, then applies the setting until a world loads. */
    static void init(DimensionType oursType, @Nullable DimensionType theirsType) {
        ours = oursType;
        theirs = theirsType;
        apply(ModConfig.biomes.otherMods);
    }

    /** @return true when another mod has replaced the nether, so a world's mode decides anything */
    public static boolean otherNether() {
        return theirs != null;
    }

    /** @return the mode in use: the loaded world's, or the setting before any world has loaded */
    public static ModConfig.OtherMods current() {
        ModConfig.OtherMods m = current;
        return m == null ? ModConfig.biomes.otherMods : m;
    }

    /** Registers dimension -1 for a mode. Without another mod's nether every mode is this mod's provider. */
    static void apply(ModConfig.OtherMods mode) {
        current = mode;
        if (ours == null) {
            return;
        }
        boolean step = theirs != null && mode == ModConfig.OtherMods.THEIRS;
        OtherNethers.setActive(theirs != null && mode == ModConfig.OtherMods.BOTH);
        DimensionType want = step ? theirs : ours;
        if (DimensionManager.isDimensionRegistered(-1) && DimensionManager.getProviderType(-1) == want) {
            BiomeContent.setProviderReplaced(!step);
            return;
        }
        if (DimensionManager.isDimensionRegistered(-1)) {
            DimensionManager.unregisterDimension(-1);
        }
        DimensionManager.registerDimension(-1, want);
        BiomeContent.setProviderReplaced(!step);
    }

    // ------------------------------------------------------------------------------------------

    /** The saved mode. */
    public static final class Data extends WorldSavedData {
        @Nullable
        ModConfig.OtherMods mode;

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound nbt) {
            this.mode = parse(nbt.getString("otherMods"));
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
            if (this.mode != null) {
                nbt.setString("otherMods", this.mode.name());
            }
            return nbt;
        }
    }

    @Nullable
    public static ModConfig.OtherMods parse(@Nullable String s) {
        if (s == null) {
            return null;
        }
        for (ModConfig.OtherMods m : ModConfig.OtherMods.values()) {
            if (m.name().equalsIgnoreCase(s.trim())) {
                return m;
            }
        }
        return null;
    }

    @Nullable
    private static Data data(World overworld) {
        MapStorage storage = overworld.getMapStorage();
        if (storage == null) {
            return null;
        }
        return (Data) storage.getOrLoadData(Data.class, DATA);
    }

    /** @return this world's saved mode, or null */
    @Nullable
    public static ModConfig.OtherMods saved(World overworld) {
        Data d = data(overworld);
        return d == null ? null : d.mode;
    }

    /** Saves a world's mode, and writes it at once (a crash before the next save must not lose it). */
    public static void save(World overworld, ModConfig.OtherMods mode) {
        MapStorage storage = overworld.getMapStorage();
        if (storage == null) {
            return;
        }
        Data d = data(overworld);
        if (d == null) {
            d = new Data(DATA);
            storage.setData(DATA, d);
        }
        d.mode = mode;
        d.markDirty();
        storage.saveAllData();
    }

    /** @return true when the world's nether has chunks on disk already */
    static boolean netherGenerated(World overworld) {
        File dir = overworld.getSaveHandler().getWorldDirectory();
        File[] mca = new File(new File(dir, "DIM-1"), "region").listFiles((d, name) -> name.endsWith(".mca"));
        return mca != null && mca.length > 0;
    }

    /** The overworld loads: decide its mode, before the nether is made. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void load(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0 || ours == null) {
            return;
        }
        ModConfig.OtherMods mode = saved(world);
        String why;
        if (mode != null) {
            why = "saved in this world";
        } else if (theirs != null && netherGenerated(world)) {
            mode = ModConfig.biomes.otherMods == ModConfig.OtherMods.OURS ? ModConfig.OtherMods.OURS : ModConfig.OtherMods.THEIRS;
            why = "this world's nether was generated before 1.2.1, which " + (mode == ModConfig.OtherMods.OURS
                    ? "replaced the other mod's nether (overrideOtherMods)" : "left it to the other mod") + "; it keeps that";
            save(world, mode);
        } else {
            mode = ModConfig.biomes.otherMods;
            why = "a new world: biomes.otherMods";
            save(world, mode);
        }
        if (DimensionManager.getWorld(-1) != null) {
            RetroFutureNetherUpdate.LOGGER.warn("The nether was loaded before the overworld; its mode ({}) applies from the next start.", mode);
        }
        apply(mode);
        if (theirs != null) {
            RetroFutureNetherUpdate.LOGGER.info("Another mod has replaced the nether; this world's nether is {} ({}). /netherbiomes changes it.",
                    mode, why);
        }
    }

    /** The server stopped: back to the setting, for the next world (or a server the client joins). */
    public static void reset() {
        apply(ModConfig.biomes.otherMods);
    }

    /** @return the mode's lower-case name, as the command takes it */
    public static String id(ModConfig.OtherMods mode) {
        return mode.name().toLowerCase(Locale.ROOT);
    }
}
