package com.canoestudio.retrofuturecore.simulation;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;

final class DedicatedProperties {

    private DedicatedProperties() {
    }

    static int simulationDistance(MinecraftServer server) {
        return ((DedicatedServer) server).getIntProperty(SimulationDistance.PROPERTY, SimulationDistance.DEFAULT_SERVER);
    }
}
