package com.canoestudio.retrofuturelushcave.height;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.PropertyManager;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;

public final class DefaultWorldType {

    private DefaultWorldType() {
    }

    @Nullable
    public static WorldType preferred() {
        return ModConfig.height.defaultWorldType && HeightContent.allowed() ? HeightContent.worldType() : null;
    }

    public static void serverInit() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        WorldType type = preferred();
        if (!(server instanceof DedicatedServer) || type == null) {
            return;
        }
        try {
            PropertyManager settings = ReflectionHelper.getPrivateValue(DedicatedServer.class, (DedicatedServer) server,
                    "settings", "field_71340_o");
            if (settings != null && !settings.hasProperty("level-type")) {
                settings.setProperty("level-type", type.getName());
                settings.saveProperties();
                RetroFutureLushCave.LOGGER.info("New server: level-type={} (height.defaultWorldType). Set level-type=DEFAULT "
                        + "in server.properties for the 1.12 terrain.", type.getName());
            }
        } catch (Exception e) {
            RetroFutureLushCave.LOGGER.warn("Could not read server.properties for the default world type ({})", e.toString());
        }
    }
}
