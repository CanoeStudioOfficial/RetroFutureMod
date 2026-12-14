package com.canoestudio.retrofuturegamedrops.changes;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;

public final class ServerProperties {

    private ServerProperties() {
    }

    public static int getInt(MinecraftServer server, String key, int defaultValue) {
        return ((DedicatedServer) server).getIntProperty(key, defaultValue);
    }

    public static void save(MinecraftServer server) {
        ((DedicatedServer) server).saveProperties();
    }
}
