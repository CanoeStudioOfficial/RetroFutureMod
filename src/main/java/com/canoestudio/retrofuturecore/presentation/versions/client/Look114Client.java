package com.canoestudio.retrofuturecore.presentation.versions.client;

import com.canoestudio.retrofuturecore.presentation.LegacyCopies;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.client.DebugText;
import com.canoestudio.retrofuturecore.presentation.client.PresentationHooks;
import com.canoestudio.retrofuturecore.presentation.versions.Look114;
import com.canoestudio.retrofuturecore.presentation.versions.ScrollAccumulator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

@SideOnly(Side.CLIENT)
public final class Look114Client {

    static final String LEGACY_SCROLL = "com.canoestudio.retrofuturevillageandpillage.lookfeel.ScrollAccumulator";
    static final String LEGACY_PAUSE = "com.canoestudio.retrofuturevillageandpillage.lookfeel.client.GuiPauseOnly";

    static final double NOTCH = ScrollAccumulator.notch();

    public static volatile int pauseOnlyScreens;
    public static volatile int debugEdits;

    private final ScrollAccumulator scroll = new ScrollAccumulator();

    private Look114Client() {
    }

    static void init() {
        Presentation.core("1.14.1").debugKey(Keyboard.KEY_N, "debug.creative_spectator.help", Look114Client::creativeSpectator);
        MinecraftForge.EVENT_BUS.register(new Look114Client());
        // Village & Pillage's exact (version, name): an older jar's copy of the step is left out.
        DebugText.add("1.14.2", "server chunk cache", Look114Client::debugText);
    }

    static void debugText(DebugText.Lines lines) {
        Minecraft mc = lines.mc;
        IntegratedServer server = mc.getIntegratedServer();
        if (server == null || mc.player == null || mc.world == null) {
            return;
        }
        WorldServer world = server.getWorld(mc.player.dimension);
        String client = mc.world.getProviderName();
        int at = lines.left.indexOf(client);
        if (world != null && at >= 0) {
            lines.left.add(at + 1, world.getChunkProvider().makeString());
            debugEdits++;
        }
    }

    static boolean creativeSpectator() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) {
            return false;
        }
        if (!mc.player.canUseCommand(2, "")) {
            PresentationHooks.debugFeedback("debug.creative_spectator.error");
        } else if (mc.player.isCreative()) {
            mc.player.sendChatMessage("/gamemode spectator");
        } else {
            mc.player.sendChatMessage("/gamemode creative");
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onGuiOpen(GuiOpenEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getGui() != null && event.getGui().getClass() == GuiIngameMenu.class && mc.currentScreen == null
                && Presentation.isAtLeast(LookArea.DEBUG, "1.14.1") && Keyboard.isKeyDown(Keyboard.KEY_F3)
                && Keyboard.isKeyDown(Keyboard.KEY_ESCAPE) && LegacyCopies.coreRuns(LEGACY_PAUSE)) {
            event.setGui(new GuiPauseOnly());
            pauseOnlyScreens++;
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        int wheel = event.getDwheel();
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        // While Scroll Sensitivity is hidden (no 1.14 backport, or Core's Look & Feel page turned the options screens
        // off), 1.12.2's scrolling.
        if (wheel == 0 || event.getButton() != -1 || mc.currentScreen != null || player == null
                || !Look114.SCROLL_SENSITIVITY.isShown() || !LegacyCopies.coreRuns(LEGACY_SCROLL)) {
            return;
        }
        event.setCanceled(true);
        int slots = this.scroll.add(ScrollAccumulator.amount(wheel / NOTCH));
        if (slots == 0) {
            return;
        }
        if (player.isSpectator()) {
            if (mc.ingameGUI.getSpectatorGui().isMenuActive()) {
                mc.ingameGUI.getSpectatorGui().onMouseScroll(-slots);
            } else {
                player.capabilities.setFlySpeed(MathHelper.clamp(player.capabilities.getFlySpeed() + slots * 0.005F, 0.0F, 0.2F));
            }
        } else {
            player.inventory.changeCurrentItem(slots);
        }
    }
}
