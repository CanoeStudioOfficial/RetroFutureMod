package com.canoestudio.retrofuturethewildupdate.changes.client;

import com.canoestudio.retrofuturethewildupdate.changes.HurtTilt;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

public final class HurtTiltClient {

    private static boolean serverSends;
    private static EntityPlayer owner;
    private static float yaw;

    private HurtTiltClient() {
    }

    public static void init() {
        HurtTilt.Handler.client = y -> Minecraft.getMinecraft().addScheduledTask(() -> {
            serverSends = true;
            owner = Minecraft.getMinecraft().player;
            yaw = y;
        });
        MinecraftForge.EVENT_BUS.register(HurtTiltClient.class);
    }

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (event.phase != TickEvent.Phase.START || !serverSends || player == null) {
            return;
        }
        if (player != owner) {
            owner = player;
            yaw = 0.0F;
        }
        player.attackedAtYaw = yaw;
    }

    @SubscribeEvent
    public static void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        serverSends = false;
        owner = null;
        yaw = 0.0F;
    }
}
