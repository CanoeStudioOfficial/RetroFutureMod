package com.canoestudio.retrofuturecore.compat.dregora;

import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.Loader;

public final class DregoraWorlds {
    private DregoraWorlds() {
    }

    public static boolean installed() {
        return Loader.isModLoaded("dregorarl");
    }

    public static void preInit() {
        if (!installed()) {
            return;
        }
        DregoraBiomes.preInit();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new DregoraSites.Events());
        DregoraSites.registerTerrainAdaptation();
    }

    public static void init() {
        if (!installed()) {
            return;
        }
        if (Loader.isModLoaded("iceandfire")) {
            DregoraLairs.register();
        }
    }

    public static void postInit() {
        if (installed()) {
            DregoraBiomes.spawns();
        }
    }

    public static void serverStarted() {
        if (installed() && Loader.isModLoaded("betterquesting")) {
            DregoraQuests.retarget();
        }
    }

    public static boolean otherWorldType(World world) {
        WorldType type = world.getWorldType();
        return type != null && !"OTG".equalsIgnoreCase(type.getName());
    }
}
