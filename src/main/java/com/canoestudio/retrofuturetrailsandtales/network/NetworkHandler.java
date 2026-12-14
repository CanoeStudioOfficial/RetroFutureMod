package com.canoestudio.retrofuturetrailsandtales.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public final class NetworkHandler {

    public static final String CHANNEL = "ttbackport";

    public static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        // Streams register their packets below, in id order.
        com.canoestudio.retrofuturetrailsandtales.sign.SignNetwork.register(channel); // 30-31
        com.canoestudio.retrofuturetrailsandtales.archaeology.ArchaeologyNetwork.register(channel); // 40-41
        com.canoestudio.retrofuturetrailsandtales.wolf.WolfNetwork.register(channel); // 70-71
        com.canoestudio.retrofuturetrailsandtales.effectparticles.EffectParticlesMessage.register(channel); // 90
    }
}
