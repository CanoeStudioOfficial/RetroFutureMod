package com.canoestudio.retrofuturenetherupdate.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public final class NetworkHandler {

    public static final String CHANNEL = "nubackport";

    public static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        // Streams register their packets below, in id order.
        channel.registerMessage(com.canoestudio.retrofuturenetherupdate.soul.campfire.PacketSoulCampfireDowse.Handler.class,
                com.canoestudio.retrofuturenetherupdate.soul.campfire.PacketSoulCampfireDowse.class, 20,
                net.minecraftforge.fml.relauncher.Side.CLIENT);
    }
}
