package com.canoestudio.retrofuturecore.mechanics.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.mechanics.CancelUse;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID, value = Side.CLIENT)
public final class CancelUseClient {

    private CancelUseClient() {
    }

    @SubscribeEvent
    public static void open(GuiOpenEvent event) {
        if (!(event.getGui() instanceof GuiIngameMenu) || !Presentation.installedNewest().isAtLeast("26.4")) {
            return;
        }
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player != null && player.isHandActive()) {
            player.resetActiveHand();
            CancelUse.send();
        }
    }
}
