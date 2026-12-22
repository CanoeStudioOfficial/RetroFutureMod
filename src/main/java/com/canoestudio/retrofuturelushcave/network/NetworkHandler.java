package com.canoestudio.retrofuturelushcave.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

/**
 * The mod's one network channel.
 *
 * <h2>Packet ids</h2>
 * Each stream owns a block of five ids (see {@code docs/PLAN.md}) and registers its packets here, inside
 * its own block, so two streams can never pick the same number and merges stay mechanical:
 *
 * <pre>
 *   0-4   common          25-29 lush           50-54 goats
 *   5-9   deepslate       30-34 powder snow    55-59 blocks
 *   10-14 copper          35-39 candles        60-64 music
 *   15-19 amethyst        40-44 glow squid     65-74 terrain
 *   20-24 dripstone       45-49 axolotls
 * </pre>
 *
 * <p>The channel name is short because Forge caps channel names at 20 characters, one fewer than the
 * mod id.
 */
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
