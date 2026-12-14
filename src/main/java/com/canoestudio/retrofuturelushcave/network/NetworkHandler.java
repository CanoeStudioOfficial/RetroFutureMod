package com.canoestudio.retrofuturelushcave.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public final class NetworkHandler {

    public static final String CHANNEL = "ccbackport";

    public static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        // Streams register their packets below, in id order.
        channel.registerMessage(com.canoestudio.retrofuturelushcave.common.PacketCaveRegions.Handler.class,
                com.canoestudio.retrofuturelushcave.common.PacketCaveRegions.class, 0, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturelushcave.copper.PacketCopperParticles.Handler.class,
                com.canoestudio.retrofuturelushcave.copper.PacketCopperParticles.class, 10, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturelushcave.powdersnow.PacketFreeze.Handler.class,
                com.canoestudio.retrofuturelushcave.powdersnow.PacketFreeze.class, 30, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturelushcave.glowsquid.PacketGlowInk.Handler.class,
                com.canoestudio.retrofuturelushcave.glowsquid.PacketGlowInk.class, 40, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturelushcave.terrain.PacketChunkBiomes.Handler.class,
                com.canoestudio.retrofuturelushcave.terrain.PacketChunkBiomes.class, 65, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturelushcave.height.HeightPacket.Handler.class,
                com.canoestudio.retrofuturelushcave.height.HeightPacket.class, 66, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturelushcave.height.HeightDimensionsPacket.Handler.class,
                com.canoestudio.retrofuturelushcave.height.HeightDimensionsPacket.class, 67, net.minecraftforge.fml.relauncher.Side.CLIENT);
    }
}
