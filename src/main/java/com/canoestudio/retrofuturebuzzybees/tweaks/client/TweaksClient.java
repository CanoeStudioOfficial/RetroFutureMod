package com.canoestudio.retrofuturebuzzybees.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class TweaksClient {

    private TweaksClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new TweaksClient());
        MinecraftForge.EVENT_BUS.register(new ElytraClient());
        MinecraftForge.EVENT_BUS.register(new HardcoreDeathScreen());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.END && mc.currentScreen instanceof GuiGameOver && mc.player != null
                && mc.player.getHealth() > 0.0F && !mc.player.isDead) {
            mc.displayGuiScreen(null);
        }
    }
}
