package com.canoestudio.retrofutureupdateaquatic.swim.client;

import com.canoestudio.retrofuturecore.pose.client.PoseClient;
import com.canoestudio.retrofutureupdateaquatic.swim.SwimContent;
import com.canoestudio.retrofutureupdateaquatic.trident.TridentContent;
import com.canoestudio.retrofutureupdateaquatic.trident.client.TridentPoses;

import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

/**
 * Swimming's client side that is still this mod's: players raise a trident to throw it, through RetroFutureCore's model
 * hook, and the server's switches are forgotten on leaving it. Input and sprinting while swimming are RetroFutureCore's
 * ({@code pose.client.SwimmingClient}) since its 1.6.0.
 */
public final class SwimClient {

    private SwimClient() {
    }

    public static void init() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new SwimClient());
        if (TridentContent.enabled()) {
            PoseClient.addModelHook((model, player) -> TridentPoses.apply(model, player));
        }
    }

    /** Players raise a trident to throw it once the library's model patch is known to be in. */
    @SubscribeEvent
    public void preRenderPlayer(RenderPlayerEvent.Pre event) {
        if (!TridentPoses.playersRaiseArm && TridentContent.enabled() && PoseClient.modelHooksWork()) {
            TridentPoses.playersRaiseArm = true;
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        SwimContent.clearServerRules();
    }
}
