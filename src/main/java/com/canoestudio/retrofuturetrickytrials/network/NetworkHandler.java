package com.canoestudio.retrofuturetrickytrials.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The mod's one network channel.
 *
 * <h2>Packet ids</h2>
 * Each stream owns a block of five ids (see {@code docs/PLAN.md}) and registers its packets here, inside
 * its own block, so two streams can never pick the same number and merges stay mechanical:
 *
 * <pre>
 *   0-4   common        35-39 trials       65-69 creaking      95-99   copperGolem
 *   5-9   tuff          40-44 effects      70-74 resin         100-104 copperGear
 *   10-14 copper        45-49 decor        75-79 flora         105-109 shelves
 *   15-19 breeze        50-54 chambers     80-84 animals       110-114 spears
 *   20-24 bogged        55-59 bundles      85-89 happyGhast    115-119 nautilus
 *   25-29 mace          60-64 paleGarden   90-94 locatorBar    120-124 mounts
 *   30-34 crafter                                              125-129 tweaks
 *   130-134 babies  135-139 sulfur  140-144 sulfurCube  145-149 sulfurCaves
 *   150-154 poplar  155-159 softBlocks  160-164 camps
 * </pre>
 *
 * <p>The channel name is short because Forge caps channel names at 20 characters, one fewer than the
 * mod id.
 */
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
