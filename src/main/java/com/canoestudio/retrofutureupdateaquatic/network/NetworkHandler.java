package com.canoestudio.retrofutureupdateaquatic.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public final class NetworkHandler {

    public static final String CHANNEL = "uabackport";

    public static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        // Streams register their packets below, in id order.
        channel.registerMessage(com.canoestudio.retrofutureupdateaquatic.trident.PacketDrowning.Handler.class,
                com.canoestudio.retrofutureupdateaquatic.trident.PacketDrowning.class, 35, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofutureupdateaquatic.trident.PacketSpin.Handler.class,
                com.canoestudio.retrofutureupdateaquatic.trident.PacketSpin.class, 36, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofutureupdateaquatic.mobs.PacketSquidInk.Handler.class,
                com.canoestudio.retrofutureupdateaquatic.mobs.PacketSquidInk.class,
                65, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofutureupdateaquatic.swim.PacketSwimRules.Handler.class,
                com.canoestudio.retrofutureupdateaquatic.swim.PacketSwimRules.class, 75, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofutureupdateaquatic.mechanics.PacketBannerMarkers.Handler.class,
                com.canoestudio.retrofutureupdateaquatic.mechanics.PacketBannerMarkers.class, 90, net.minecraftforge.fml.relauncher.Side.CLIENT);
    }
}
