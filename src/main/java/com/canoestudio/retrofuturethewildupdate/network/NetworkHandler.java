package com.canoestudio.retrofuturethewildupdate.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public final class NetworkHandler {

    public static final String CHANNEL = "wubackport";

    public static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        // Streams register their packets below, in id order.
        // 5 was the vibration particle, now Backport Core's (gameevent.GameEventNetwork).
        channel.registerMessage(com.canoestudio.retrofuturethewildupdate.sculk.SculkEffectPacket.Handler.class,
                com.canoestudio.retrofuturethewildupdate.sculk.SculkEffectPacket.class, 25, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturethewildupdate.warden.SonicBoomPacket.Handler.class,
                com.canoestudio.retrofuturethewildupdate.warden.SonicBoomPacket.class, 40, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturethewildupdate.items.LastDeathLocation.Handler.class,
                com.canoestudio.retrofuturethewildupdate.items.LastDeathLocation.Packet.class, 45, net.minecraftforge.fml.relauncher.Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturethewildupdate.changes.HurtTilt.Handler.class,
                com.canoestudio.retrofuturethewildupdate.changes.HurtTilt.Packet.class, 50, net.minecraftforge.fml.relauncher.Side.CLIENT);
    }
}
