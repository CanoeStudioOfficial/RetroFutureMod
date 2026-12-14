package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiConfirmOpenLink;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.net.URI;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class MenuScreens {

    static final String FEEDBACK_URL = "https://aka.ms/javafeedback?ref=game";
    static final String BUGS_URL = "https://aka.ms/snapshotbugs?ref=game";
    private static final int MOD_OPTIONS = 12;

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onInit(GuiScreenEvent.InitGuiEvent.Post event) {
        GuiScreen gui = event.getGui();
        if (gui.getClass() == GuiIngameMenu.class && VanillaRevisions.pauseIconRow() && iconSprites()) {
            List<GuiButton> before = new java.util.ArrayList<GuiButton>(event.getButtonList());
            pause262(gui, event.getButtonList());
            remember(gui, before, event.getButtonList());
        } else if (gui.getClass() == GuiIngameMenu.class && VanillaRevisions.pauseFeedback()) {
            List<GuiButton> before = new java.util.ArrayList<GuiButton>(event.getButtonList());
            pause(gui, event.getButtonList());
            remember(gui, before, event.getButtonList());
        } else if (gui instanceof net.minecraft.client.gui.GuiWorldSelection || gui instanceof net.minecraft.client.gui.GuiMultiplayer) {
            backForCancel(gui, event.getButtonList());
        } else if (gui instanceof GuiGameOver && VanillaRevisions.hardcoreTitleButton()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world != null && mc.world.getWorldInfo().isHardcoreModeEnabled()) {
                GuiButton b = find(event.getButtonList(), 1);
                if (b != null) {
                    b.displayString = I18n.format("deathScreen.titleScreen");
                }
            }
        }
    }

    public static volatile int hardcoreExits;

    private static final java.util.Set<Integer> LAID_OUT_IDS = new java.util.HashSet<Integer>(java.util.Arrays.asList(4, 5, 6, 0, 7, 1, MOD_OPTIONS));
    private static GuiScreen laidOut;
    private static final java.util.Set<GuiButton> OURS = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<GuiButton, Boolean>());
    public static volatile int movedForeign;

    private static void remember(GuiScreen gui, List<GuiButton> before, List<GuiButton> after) {
        laidOut = gui;
        OURS.clear();
        java.util.Set<GuiButton> old = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<GuiButton, Boolean>());
        old.addAll(before);
        for (GuiButton b : after) {
            if (!old.contains(b) || LAID_OUT_IDS.contains(b.id)) {
                OURS.add(b);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onInitLast(GuiScreenEvent.InitGuiEvent.Post event) {
        if (event.getGui() != laidOut) {
            return;
        }
        movedForeign = moveForeign(event.getButtonList(), OURS);
    }

    static int moveForeign(List<GuiButton> buttons, java.util.Set<GuiButton> ours) {
        List<GuiButton> clash = new java.util.ArrayList<GuiButton>();
        int bottom = Integer.MIN_VALUE;
        for (GuiButton b : buttons) {
            if (ours.contains(b) && b.visible) {
                bottom = Math.max(bottom, b.y + b.height);
            }
        }
        for (GuiButton b : buttons) {
            if (ours.contains(b) || !b.visible) {
                continue;
            }
            for (GuiButton o : ours) {
                if (o.visible && b.x < o.x + o.width && o.x < b.x + b.width && b.y < o.y + o.height && o.y < b.y + b.height) {
                    clash.add(b);
                    break;
                }
            }
        }
        if (clash.isEmpty() || bottom == Integer.MIN_VALUE) {
            return 0;
        }
        int top = Integer.MAX_VALUE;
        for (GuiButton b : clash) {
            top = Math.min(top, b.y);
        }
        int dy = bottom + 4 - top;
        for (GuiButton b : clash) {
            b.y += dy;
        }
        return clash.size();
    }

    static final int CANCEL_BUTTON = 0;

    static void backForCancel(GuiScreen gui, List<GuiButton> buttons) {
        if (!Presentation.isAtLeast(com.canoestudio.retrofuturecore.presentation.LookArea.WORDING, "1.20.2")) {
            return;
        }
        GuiButton cancel = find(buttons, CANCEL_BUTTON);
        if (cancel != null && I18n.format("gui.cancel").equals(cancel.displayString)) {
            cancel.displayString = I18n.format("gui.back");
        }
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (!(event.getGui() instanceof GuiGameOver) || event.getButton().id != 1 || !VanillaRevisions.hardcoreTitleButton()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || !mc.world.getWorldInfo().isHardcoreModeEnabled()) {
            return;
        }
        event.setCanceled(true);
        hardcoreExits++;
        mc.world.sendQuittingDisconnectingPacket();
        mc.loadWorld(null);
        mc.displayGuiScreen(new net.minecraft.client.gui.GuiMainMenu());
    }

    static void pause(GuiScreen gui, List<GuiButton> buttons) {
        int w = gui.width;
        int top = gui.height / 4 - 16;
        for (GuiButton b : buttons) {
            switch (b.id) {
                case 4: // Back to Game
                    place(b, w / 2 - 102, top + 24, 204);
                    break;
                case 5: // Advancements
                    place(b, w / 2 - 102, top + 48, 98);
                    break;
                case 6: // Statistics
                    place(b, w / 2 + 4, top + 48, 98);
                    break;
                case 0: // Options...
                    place(b, w / 2 - 102, top + 96, 98);
                    break;
                case 7: // Open to LAN
                    place(b, w / 2 + 4, top + 96, 98);
                    break;
                case 1: // Save and Quit to Title / Disconnect, a row lower when Forge's Mods row is there
                    place(b, w / 2 - 102, find(buttons, MOD_OPTIONS) != null ? top + 144 : top + 120, 204);
                    break;
                case MOD_OPTIONS: // Forge's own pause-menu Mods row (1.19.2+): full width, above Save and Quit
                    place(b, w / 2 - 102, top + 120, 204);
                    b.displayString = I18n.format("fml.menu.mods");
                    break;
                default:
                    break;
            }
        }
        buttons.add(new OptionWidgets.Action(w / 2 - 102, top + 72, 98, I18n.format("menu.sendFeedback"), () -> confirmLink(gui, feedbackLink())));
        String bugs = reportBugsLink();
        if (!bugs.isEmpty()) {
            buttons.add(new OptionWidgets.Action(w / 2 + 4, top + 72, 98, I18n.format("menu.reportBugs"), () -> confirmLink(gui, bugs)));
        }
    }

    static final String BUG_SPRITE = "textures/gui/sprites/pause_menu/bug.png";
    static final String FEEDBACK_SPRITE = "textures/gui/sprites/pause_menu/social_interactions.png";
    static final String FRIENDS_SPRITE = "textures/gui/sprites/friends/friends.png";
    static final String PLAYER_REPORTING_SPRITE = "textures/gui/sprites/pause_menu/player_reporting.png";
    static final String OTHER_PLAYERS_SPRITE = "textures/gui/sprites/pause_menu/other_players.png";
    public static final String UNAVAILABLE_KEY = "retrofuturecore.pauseMenu.unavailable";

    static boolean iconSprites() {
        return com.canoestudio.retrofuturecore.presentation.Presentation.asset(BUG_SPRITE) != null
                && com.canoestudio.retrofuturecore.presentation.Presentation.asset(FEEDBACK_SPRITE) != null;
    }

    static void pause262(GuiScreen gui, List<GuiButton> buttons) {
        int w = gui.width;
        boolean mods = find(buttons, MOD_OPTIONS) != null;
        int rows = mods ? 6 : 5;
        int top = VanillaRevisions.pauseGridTop(gui.height, rows) + 50;
        String bugs = reportBugsLink();
        ICONS.clear();
        for (GuiButton b : buttons) {
            switch (b.id) {
                case 4:
                    place(b, w / 2 - 102, top, 204);
                    break;
                case 5:
                    place(b, w / 2 - 102, top + 24, 98);
                    break;
                case 6:
                    place(b, w / 2 + 4, top + 24, 98);
                    break;
                case 0:
                    place(b, w / 2 - 102, top + 72, 98);
                    break;
                case 7:
                    place(b, w / 2 + 4, top + 72, 98);
                    break;
                case MOD_OPTIONS:
                    place(b, w / 2 - 102, top + 96, 204);
                    b.displayString = I18n.format("fml.menu.mods");
                    break;
                case 1:
                    place(b, w / 2 - 102, top + (mods ? 120 : 96), 204);
                    break;
                default:
                    break;
            }
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (!bugs.isEmpty()) {
            ICONS.add(new IconAction(I18n.format("menu.reportBugs"), BUG_SPRITE, () -> confirmLink(gui, bugs)));
        }
        ICONS.add(new IconAction(I18n.format("menu.sendFeedback"), FEEDBACK_SPRITE, () -> confirmLink(gui, feedbackLink())));
        if (com.canoestudio.retrofuturecore.presentation.Presentation.asset(FRIENDS_SPRITE) != null) {
            boolean available = !mc.isDemo();
            IconAction friends = new IconAction(available ? I18n.format("gui.friends.open.tooltip") : null, FRIENDS_SPRITE,
                    () -> unavailable(I18n.format("gui.friends.open.tooltip")));
            friends.enabled = available;
            ICONS.add(friends);
        }
        if (VanillaRevisions.otherPlayersIcon() && com.canoestudio.retrofuturecore.presentation.Presentation.asset(OTHER_PLAYERS_SPRITE) != null) {
            // 26.4: Friends, Other Players, Report Bugs, Give Feedback; Other Players opens Core's screen of them, and is
            // inactive (with 26.4's tooltip) in a world nobody else can join.
            IconAction friends = null;
            for (IconAction a : ICONS) {
                if (FRIENDS_SPRITE.equals(a.sprite)) {
                    friends = a;
                }
            }
            List<IconAction> reordered = new java.util.ArrayList<IconAction>();
            if (friends != null) {
                reordered.add(friends);
            }
            IconAction others = new IconAction(I18n.format("menu.other_players"), OTHER_PLAYERS_SPRITE, () -> mc.displayGuiScreen(
                    new com.canoestudio.retrofuturecore.presentation.versions.look264.client.OtherPlayersScreen(gui)));
            if (!com.canoestudio.retrofuturecore.presentation.versions.look264.client.OtherPlayersScreen.available()) {
                others.enabled = false;
                others.tooltip = I18n.format("menu.other_players.no_players");
            }
            reordered.add(others);
            for (IconAction a : ICONS) {
                if (a != friends) {
                    reordered.add(a);
                }
            }
            ICONS.clear();
            ICONS.addAll(reordered);
        } else if (com.canoestudio.retrofuturecore.presentation.Presentation.asset(PLAYER_REPORTING_SPRITE) != null) {
            IconAction reporting = new IconAction(I18n.format("menu.playerReporting"), PLAYER_REPORTING_SPRITE,
                    () -> unavailable(I18n.format("menu.playerReporting")));
            if (mc.isIntegratedServerRunning() && mc.player != null && !otherPlayers(mc)) {
                reporting.enabled = false;
                reporting.tooltip = I18n.format("menu.playerReporting.no_players");
            }
            ICONS.add(reporting);
        }
        int x = w / 2 - (ICONS.size() * 24 - 4) / 2;
        for (IconAction b : ICONS) {
            b.x = x;
            b.y = top + 48;
            x += 24;
        }
        buttons.addAll(ICONS);
    }

    private static boolean otherPlayers(Minecraft mc) {
        if (mc.player.connection == null) {
            return false;
        }
        java.util.UUID self = mc.player.getUniqueID();
        for (net.minecraft.client.network.NetworkPlayerInfo info : mc.player.connection.getPlayerInfoMap()) {
            if (!self.equals(info.getGameProfile().getId())) {
                return true;
            }
        }
        return false;
    }

    static void unavailable(String name) {
        SystemToasts.addOrUpdate(name, I18n.format(UNAVAILABLE_KEY));
    }

    public static final List<IconAction> ICONS = new java.util.ArrayList<IconAction>();

    public static final class IconAction extends OptionWidgets.Action {
        public final String sprite;
        public String tooltip;

        IconAction(String tooltip, String sprite, Runnable action) {
            super(0, 0, 20, "", action);
            this.sprite = sprite;
            this.tooltip = tooltip;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            if (!this.visible) {
                return;
            }
            super.drawButton(mc, mouseX, mouseY, partialTicks);
            mc.getTextureManager().bindTexture(new net.minecraft.util.ResourceLocation(this.sprite));
            net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            net.minecraft.client.renderer.GlStateManager.enableBlend();
            net.minecraft.client.gui.Gui.drawModalRectWithCustomSizedTexture(this.x + this.width / 2 - 7, this.y + this.height / 2 - 7,
                    0.0F, 0.0F, 15, 15, 15.0F, 15.0F);
            net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    @SubscribeEvent
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (event.getGui().getClass() != GuiIngameMenu.class) {
            return;
        }
        for (IconAction b : ICONS) {
            if (b.visible && b.isMouseOver() && b.tooltip != null) {
                event.getGui().drawHoveringText(b.tooltip, event.getMouseX(), event.getMouseY());
            }
        }
    }

    static String feedbackLink() {
        String link = com.canoestudio.retrofuturecore.CoreConfig.presentation.giveFeedbackLink;
        return link == null || link.trim().isEmpty() ? FEEDBACK_URL : link.trim();
    }

    static String reportBugsLink() {
        String link = com.canoestudio.retrofuturecore.CoreConfig.presentation.reportBugsLink;
        return link == null ? "" : link.trim();
    }

    private static void place(GuiButton b, int x, int y, int width) {
        b.x = x;
        b.y = y;
        b.width = width;
    }

    public static void confirmLink(GuiScreen back, String url) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(new GuiConfirmOpenLink((result, id) -> {
            if (result) {
                openLink(url);
            }
            mc.displayGuiScreen(back);
        }, url, 0, true));
    }

    static void openLink(String url) {
        try {
            java.awt.Desktop.getDesktop().browse(new URI(url));
        } catch (Throwable t) {
            RetroFutureCore.LOGGER.error("Couldn't open link {}", url, t);
        }
    }

    private static GuiButton find(List<GuiButton> buttons, int id) {
        for (GuiButton b : buttons) {
            if (b.id == id) {
                return b;
            }
        }
        return null;
    }
}
