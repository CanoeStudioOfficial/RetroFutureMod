package com.canoestudio.retrofuturetrickytrials.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class NetworkHandler {

    public static final String CHANNEL = "trbackport";

    public static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        // Streams register their packets below, in id order.
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.common.GustMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.common.GustMessage.class, 0, Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.trial.TrialMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.trial.TrialMessage.class, 35, Side.CLIENT);
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.effects.EffectParticlesMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.effects.EffectParticlesMessage.class, 40, Side.CLIENT);
        // 55-59 bundles
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.bundle.BundleClickMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.bundle.BundleClickMessage.class, 55, Side.SERVER);
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.bundle.BundleSelectMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.bundle.BundleSelectMessage.class, 56, Side.SERVER);
        // 65-69 creaking
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.creaking.CreakingFxMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.creaking.CreakingFxMessage.class, 65, Side.CLIENT);
        // 80-84 animals
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.animals.AnimalVariantMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.animals.AnimalVariantMessage.class, 80, Side.CLIENT);
        // 90-94 locatorBar
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.locator.WaypointMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.locator.WaypointMessage.class, 90, Side.CLIENT);
        // 110-114 spears
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.spear.SpearJabMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.spear.SpearJabMessage.class, 110, Side.SERVER);
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.spear.SpearHitMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.spear.SpearHitMessage.class, 111, Side.CLIENT);
        // 115-119 nautilus
        channel.registerMessage(com.canoestudio.retrofuturetrickytrials.nautilus.NautilusOpenMessage.Handler.class,
                com.canoestudio.retrofuturetrickytrials.nautilus.NautilusOpenMessage.class, 115, Side.SERVER);
    }
}
