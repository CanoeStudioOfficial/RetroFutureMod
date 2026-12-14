package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class LookFeelClient {

    public static volatile int reloads;

    private static boolean skipNext;

    private String state = state();
    private String resources = resources();

    public static void skipNextReload() {
        skipNext = true;
    }

    static String state() {
        StringBuilder b = new StringBuilder();
        b.append(CoreConfig.lookAndFeel.newerLook).append(' ').append(CoreConfig.lookAndFeel.newestLook);
        for (LookArea a : LookArea.values()) {
            b.append(' ').append(a.switchOn());
        }
        return b.toString();
    }

    static String resources() {
        StringBuilder b = new StringBuilder();
        for (LookArea a : new LookArea[] {LookArea.STARTUP, LookArea.TITLE, LookArea.MENUS, LookArea.TOASTS, LookArea.INVENTORY,
                LookArea.WORDING, LookArea.TEXTURES}) {
            b.append(Presentation.newest(a)).append(' ');
        }
        return b.append(CoreConfig.textures.modernTextures).toString();
    }

    // Post: Core's own handler syncs the fields on the On event.
    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.PostConfigChangedEvent event) {
        if (!RetroFutureCore.MOD_ID.equals(event.getModID())) {
            return;
        }
        boolean skip = skipNext;
        skipNext = false;
        String now = state();
        if (now.equals(this.state)) {
            return;
        }
        this.state = now;
        RetroFutureCore.LOGGER.info("Look and feel: now {} ({})", Presentation.newest(), now);
        PanoramaRenderer.resetChoice();
        com.canoestudio.retrofuturecore.client.ModernTextures.sync();
        String res = resources();
        if (!res.equals(this.resources)) {
            this.resources = res;
            if (skip) {
                return;
            }
            reloads++;
            Minecraft mc = Minecraft.getMinecraft();
            mc.addScheduledTask(mc::refreshResources);
        }
    }
}
