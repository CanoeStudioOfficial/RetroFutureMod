package com.canoestudio.retrofuturegamedrops.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class NetworkHandler {

    public static final String CHANNEL = "gdbackport";

    public static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        // 5-9 babies
        channel.registerMessage(com.canoestudio.retrofuturegamedrops.babies.AgeLockMessage.Handler.class,
                com.canoestudio.retrofuturegamedrops.babies.AgeLockMessage.class, 5, Side.CLIENT);
        // 20-24 sulfurCaves
        channel.registerMessage(com.canoestudio.retrofuturegamedrops.sulfurcaves.SulfurNet.Handler.class,
                com.canoestudio.retrofuturegamedrops.sulfurcaves.SulfurNet.InsideMessage.class, 20, Side.CLIENT);
        // 40-44 changes
        channel.registerMessage(com.canoestudio.retrofuturegamedrops.changes.TeleportTrails.Handler.class,
                com.canoestudio.retrofuturegamedrops.changes.TeleportTrails.Message.class, 40, Side.CLIENT);
    }
}
