package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;
import com.canoestudio.retrofuturecore.presentation.option.OptionStore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class TitleScreenExtras {

    public static final String SKIP_WARNING = "retrofuturecore:skip_multiplayer_warning";

    private static long fadeStart = -1L;
    private static boolean fadeDone;
    private static boolean bypassWarning;
    public static volatile int fadeFrames;

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.getGui() instanceof GuiMainMenu)) {
            return;
        }
        TITLE_ICONS.clear();
        if (Presentation.isAtLeast(com.canoestudio.retrofuturecore.presentation.LookArea.TITLE, "1.13")) {
            for (GuiButton b : event.getButtonList()) {
                if (b.id == REALMS_BUTTON) {
                    b.displayString = I18n.format("menu.online");
                }
            }
        }
        if (iconRow((GuiMainMenu) event.getGui(), event.getButtonList())) {
            return;
        }
        ResourceLocation icon = Presentation.titleAccessibilityIcon();
        if (icon != null) {
            GuiMainMenu menu = (GuiMainMenu) event.getGui();
            int j = menu.height / 4 + 48;
            event.getButtonList().add(new IconButton(menu.width / 2 + 104, j + 72 + 12, icon, I18n.format("narrator.button.accessibility"),
                    () -> Minecraft.getMinecraft().displayGuiScreen(OptionsListScreen.accessibility(menu))));
        }
    }

    static final int REALMS_BUTTON = 14;
    static final String COPYRIGHT = "Copyright Mojang AB. Do not distribute!";

    @SubscribeEvent
    public void onMouse(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiMainMenu) || !org.lwjgl.input.Mouse.getEventButtonState() || org.lwjgl.input.Mouse.getEventButton() != 0
                || !VanillaRevisions.creditsAndAttribution(Presentation.newest(com.canoestudio.retrofuturecore.presentation.LookArea.TITLE))) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.client.gui.GuiScreen gui = event.getGui();
        int x = org.lwjgl.input.Mouse.getEventX() * gui.width / mc.displayWidth;
        int y = gui.height - org.lwjgl.input.Mouse.getEventY() * gui.height / mc.displayHeight - 1;
        if (copyrightAt(gui, x, y)) {
            event.setCanceled(true);
            mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
            mc.displayGuiScreen(new CreditsAndAttributionScreen(gui));
        }
    }

    static boolean copyrightAt(net.minecraft.client.gui.GuiScreen gui, int x, int y) {
        int w = Minecraft.getMinecraft().fontRenderer.getStringWidth(COPYRIGHT);
        int left = gui.width - w - 2;
        return x > left && x < left + w && y > gui.height - 10 && y < gui.height;
    }

    static final String LANGUAGE_SPRITE = "textures/gui/sprites/icon/language.png";
    static final String ACCESSIBILITY_SPRITE = "textures/gui/sprites/icon/accessibility.png";
    public static final java.util.List<MenuScreens.IconAction> TITLE_ICONS = new java.util.ArrayList<MenuScreens.IconAction>();

    static boolean iconRow(GuiMainMenu menu, java.util.List<GuiButton> buttons) {
        if (!VanillaRevisions.titleIconRow() || Presentation.asset(LANGUAGE_SPRITE) == null
                || Presentation.asset(ACCESSIBILITY_SPRITE) == null) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        int j = menu.height / 4 + 48;
        for (java.util.Iterator<GuiButton> it = buttons.iterator(); it.hasNext(); ) {
            GuiButton b = it.next();
            if (b.id == 5 && b instanceof net.minecraft.client.gui.GuiButtonLanguage) {
                it.remove();
            } else if (b.id == 0 || b.id == 4) {
                // Options... and Quit Game: 1.12.2's j + 84, 26.2's a row under the icons.
                b.y = j + 96;
            }
        }
        if (Presentation.asset(MenuScreens.FRIENDS_SPRITE) != null) {
            boolean available = !mc.isDemo();
            MenuScreens.IconAction friends = new MenuScreens.IconAction(available ? I18n.format("gui.friends.open.tooltip") : null,
                    MenuScreens.FRIENDS_SPRITE, () -> MenuScreens.unavailable(I18n.format("gui.friends.open.tooltip")));
            friends.enabled = available;
            TITLE_ICONS.add(friends);
        }
        TITLE_ICONS.add(new MenuScreens.IconAction(I18n.format("options.language.tooltip"), LANGUAGE_SPRITE,
                () -> mc.displayGuiScreen(new net.minecraft.client.gui.GuiLanguage(menu, mc.gameSettings, mc.getLanguageManager()))));
        TITLE_ICONS.add(new MenuScreens.IconAction(I18n.format("options.accessibility.tooltip"), ACCESSIBILITY_SPRITE,
                () -> mc.displayGuiScreen(OptionsListScreen.accessibility(menu))));
        int count = TITLE_ICONS.size();
        int x = menu.width / 2 - (count * 20 + (count - 1) * 4) / 2;
        for (MenuScreens.IconAction b : TITLE_ICONS) {
            b.x = x;
            b.y = j + 72;
            x += 24;
        }
        buttons.addAll(TITLE_ICONS);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onDrawTooltips(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!(event.getGui() instanceof GuiMainMenu)) {
            return;
        }
        for (MenuScreens.IconAction b : TITLE_ICONS) {
            if (b.visible && b.isMouseOver() && b.tooltip != null) {
                event.getGui().drawHoveringText(b.tooltip, event.getMouseX(), event.getMouseY());
            }
        }
    }

    public static final class IconButton extends OptionWidgets.Action {
        private final ResourceLocation texture;

        IconButton(int x, int y, ResourceLocation texture, String narration, Runnable action) {
            super(x, y, 20, "", action);
            this.texture = texture;
            this.narration = narration;
        }

        final String narration;

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            if (!this.visible) {
                return;
            }
            this.hovered = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
            mc.getTextureManager().bindTexture(this.texture);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableDepth();
            Gui.drawModalRectWithCustomSizedTexture(this.x, this.y, 0.0F, this.hovered ? 20.0F : 0.0F, this.width, this.height, 32.0F, 64.0F);
            GlStateManager.enableDepth();
        }
    }

    // ---- 1.13's fade-in ----

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!(event.getGui() instanceof GuiMainMenu) || fadeDone) {
            return;
        }
        if (!VanillaRevisions.titleFadeIn() || !PanoramaRenderer.modern()) {
            fadeDone = true;
            return;
        }
        if (StartupScreen.opaque()) {
            // 1.16.5: the title screen's clock starts with its first visible frame.
            return;
        }
        long now = Minecraft.getSystemTime();
        if (fadeStart < 0) {
            fadeStart = now;
        }
        float f = (now - fadeStart) / 1000.0F;
        float shown = MathHelper.clamp(f - 1.0F, 0.0F, 1.0F);
        if (shown >= 1.0F) {
            fadeDone = true;
            return;
        }
        GuiMainMenu menu = (GuiMainMenu) event.getGui();
        PanoramaRenderer.redraw(menu, 1.0F - shown);
        fadeFrames++;
    }

    public static boolean fadeDone() {
        return fadeDone;
    }

    // ---- 1.15.2's multiplayer warning ----

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onOpen(GuiOpenEvent event) {
        if (!(event.getGui() instanceof GuiMultiplayer) || bypassWarning) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        String[] keys = Presentation.multiplayerWarning();
        if (keys == null || !(mc.currentScreen instanceof GuiMainMenu) || "true".equals(OptionStore.get(SKIP_WARNING))) {
            return;
        }
        event.setGui(new MultiplayerWarningScreen(mc.currentScreen, keys));
    }

    static void openServerList(net.minecraft.client.gui.GuiScreen parent) {
        bypassWarning = true;
        try {
            Minecraft.getMinecraft().displayGuiScreen(new GuiMultiplayer(parent));
        } finally {
            bypassWarning = false;
        }
    }

    static IconButton iconButton(java.util.List<GuiButton> buttons) {
        for (GuiButton b : buttons) {
            if (b instanceof IconButton) {
                return (IconButton) b;
            }
        }
        return null;
    }
}
