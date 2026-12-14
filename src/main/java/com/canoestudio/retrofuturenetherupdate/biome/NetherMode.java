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

public final class NetherMode {

    public static final String DATA = RetroFutureNetherUpdate.MOD_ID + "_nether";

    @Nullable
    private static DimensionType ours;
    @Nullable
    private static DimensionType theirs;
    private static volatile ModConfig.OtherMods current;

    private NetherMode() {
    }

    static void init(DimensionType oursType, @Nullable DimensionType theirsType) {
        ours = oursType;
        theirs = theirsType;
        apply(ModConfig.biomes.otherMods);
    }

    public static boolean otherNether() {
        return theirs != null;
    }

    public static ModConfig.OtherMods current() {
        ModConfig.OtherMods m = current;
        return m == null ? ModConfig.biomes.otherMods : m;
    }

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

    @Nullable
    public static ModConfig.OtherMods saved(World overworld) {
        Data d = data(overworld);
        return d == null ? null : d.mode;
    }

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

    static boolean netherGenerated(World overworld) {
        File dir = overworld.getSaveHandler().getWorldDirectory();
        File[] mca = new File(new File(dir, "DIM-1"), "region").listFiles((d, name) -> name.endsWith(".mca"));
        return mca != null && mca.length > 0;
    }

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

    public static void reset() {
        apply(ModConfig.biomes.otherMods);
    }

    public static String id(ModConfig.OtherMods mode) {
        return mode.name().toLowerCase(Locale.ROOT);
    }
}
