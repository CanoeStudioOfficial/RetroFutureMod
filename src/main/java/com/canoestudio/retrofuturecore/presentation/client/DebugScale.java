package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;
import com.canoestudio.retrofuturecore.presentation.option.OptionStore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

@SideOnly(Side.CLIENT)
public final class DebugScale {

    public static final String KEY = "retrofuturecore:debug_gui_scale";
    public static final int UNCHANGED = -1;
    public static final int AUTO = 0;

    public static volatile int frames;

    private DebugScale() {
    }

    public static int chosen() {
        String s = OptionStore.get(KEY);
        if (s != null) {
            try {
                return Math.max(UNCHANGED, Integer.parseInt(s.trim()));
            } catch (NumberFormatException e) {
                return AUTO;
            }
        }
        return AUTO;
    }

    public static void choose(int value) {
        OptionStore.put(KEY, Integer.toString(Math.max(UNCHANGED, value)));
    }

    public static int scaleFor(int want, int w, int h, boolean unicode) {
        int limit = want == 0 ? 1000 : want;
        int f = 1;
        while (f < limit && w / (f + 1) >= 320 && h / (f + 1) >= 240) {
            f++;
        }
        if (unicode && f % 2 != 0 && f != 1) {
            f--;
        }
        return f;
    }

    public static int max(Minecraft mc) {
        return scaleFor(0, mc.displayWidth, mc.displayHeight, mc.isUnicode());
    }

    public static int overlayScale(int chosen, int game, int w, int h, boolean unicode) {
        int s;
        if (chosen == UNCHANGED) {
            s = game;
        } else if (chosen == AUTO) {
            int half = scaleFor(0, w, h, unicode) / 2;
            s = half > 0 ? scaleFor(half, w, h, unicode) : game;
        } else {
            s = scaleFor(chosen, w, h, unicode);
        }
        return s < game && s > 0 ? s : game;
    }

    public static int now(Minecraft mc) {
        if (!VanillaRevisions.debugGuiScale()) {
            return 0;
        }
        int game = new ScaledResolution(mc).getScaleFactor();
        int s = overlayScale(chosen(), game, mc.displayWidth, mc.displayHeight, mc.isUnicode());
        return s < game ? s : 0;
    }

    static int[] begin(Minecraft mc) {
        int s = now(mc);
        if (s <= 0) {
            return null;
        }
        float f = (float) s / (float) new ScaledResolution(mc).getScaleFactor();
        GlStateManager.pushMatrix();
        GlStateManager.scale(f, f, 1.0F);
        return new int[] {mc.displayWidth / s, mc.displayHeight / s, s};
    }

    public static int[] size(Minecraft mc, ScaledResolution res) {
        int s = now(mc);
        return s > 0 ? new int[] {mc.displayWidth / s, mc.displayHeight / s} : new int[] {res.getScaledWidth(), res.getScaledHeight()};
    }

    static void end() {
        GlStateManager.popMatrix();
    }

    static void drawColumns(FontRenderer font, List<String> left, List<String> right, int width) {
        int top = 2;
        for (String msg : left) {
            if (msg == null) {
                continue;
            }
            Gui.drawRect(1, top - 1, 2 + font.getStringWidth(msg) + 1, top + font.FONT_HEIGHT - 1, -1873784752);
            font.drawString(msg, 2, top, 14737632);
            top += font.FONT_HEIGHT;
        }
        top = 2;
        for (String msg : right) {
            if (msg == null) {
                continue;
            }
            int w = font.getStringWidth(msg);
            int x = width - 2 - w;
            Gui.drawRect(x - 1, top - 1, x + w + 1, top + font.FONT_HEIGHT - 1, -1873784752);
            font.drawString(msg, x, top, 14737632);
            top += font.FONT_HEIGHT;
        }
    }

    public static final class Events {
        private int savedGuiScale = -1;
        private boolean pushed;

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onText(RenderGameOverlayEvent.Text event) {
            Minecraft mc = Minecraft.getMinecraft();
            if (!mc.gameSettings.showDebugInfo && !DebugScreen.alwaysShown) {
                return;
            }
            int[] size = begin(mc);
            if (size == null) {
                return;
            }
            try {
                drawColumns(mc.fontRenderer, event.getLeft(), event.getRight(), size[0]);
                frames++;
            } finally {
                end();
            }
            event.setCanceled(true);
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onPre(RenderGameOverlayEvent.Pre event) {
            if (event.getType() != RenderGameOverlayEvent.ElementType.FPS_GRAPH) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            int[] size = begin(mc);
            if (size == null) {
                return;
            }
            this.pushed = true;
            this.savedGuiScale = mc.gameSettings.guiScale;
            mc.gameSettings.guiScale = size[2];
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onPost(RenderGameOverlayEvent.Post event) {
            if (event.getType() == RenderGameOverlayEvent.ElementType.FPS_GRAPH || event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
                restore();
            }
        }

        private void restore() {
            if (this.pushed) {
                this.pushed = false;
                Minecraft.getMinecraft().gameSettings.guiScale = this.savedGuiScale;
                end();
            }
        }
    }
}
