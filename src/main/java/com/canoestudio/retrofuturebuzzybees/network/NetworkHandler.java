package com.canoestudio.retrofuturebuzzybees.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public final class NetworkHandler {

    public static final String CHANNEL = "bbbackport";

    public static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        // Streams register their packets below, in id order.
        // 35 was the campfire's dowsing burst, Backport Core's since 1.2.1 (its own channel).
    }
}
