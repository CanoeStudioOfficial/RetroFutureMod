package com.canoestudio.retrofuturelushcave.client;

import com.canoestudio.retrofuturecore.settings.RetroFutureSettings;
import com.canoestudio.retrofuturecore.settings.BiomeWeightsPage;
import com.canoestudio.retrofuturecore.settings.client.SettingsScreen;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.terrain.ModdedBiomes;
import com.canoestudio.retrofuturelushcave.terrain.WorldOptions;
import com.canoestudio.retrofuturelushcave.terrain.core.Presets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiCreateWorld;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class CustomizeWorldScreen extends GuiScreen {

    private static final int TEXT = 0xFFFFFF;
    private static final int MUTED = 0xA0A0A0;

    private static final int ID_DONE = 1;
    private static final int ID_CANCEL = 2;
    private static final int ID_RESET = 3;
    private static final int ID_WEIGHTS = 4;
    private static final int ID_MOD = 100;

    private final GuiCreateWorld parent;
    private WorldOptions options;
    private final Map<String, Integer> mods;
    private final List<String> modIds = new ArrayList<String>();

    private int panelX;
    private int panelW;
    private int listTop;
    private int listBottom;
    private int scroll;
    private int contentHeight;
    private final List<Row> rows = new ArrayList<Row>();
    private String info = "";
    private Slider share;
    private Slider regionSize;
    private Slider dragging;

    public CustomizeWorldScreen(GuiCreateWorld parent) {
        this.parent = parent;
        this.options = WorldOptions.parse(parent.chunkProviderSettingsJson, null);
        Map<String, Integer> found;
        try {
            found = ModdedBiomes.participants();
        } catch (RuntimeException | LinkageError e) {
            RetroFutureLushCave.LOGGER.warn("Could not list the mods with overworld biomes.", e);
            found = new java.util.TreeMap<String, Integer>();
        }
        this.mods = found;
        this.modIds.addAll(found.keySet());
    }

    public static void open(Minecraft mc, GuiCreateWorld parent) {
        mc.displayGuiScreen(new CustomizeWorldScreen(parent));
    }

    // --- layout ------------------------------------------------------------------------------------------------

    @Override
    public void initGui() {
        this.panelW = Math.min(420, this.width - 12);
        this.panelX = (this.width - this.panelW) / 2;
        this.listTop = 30;
        this.listBottom = this.height - 34;
        this.buttonList.clear();
        int bw = Math.min(100, (this.panelW - 8) / 3);
        int by = this.height - 25;
        int right = this.panelX + this.panelW;
        this.buttonList.add(new GuiButton(ID_DONE, right - bw, by, bw, 20, I18n.format("gui.done")));
        this.buttonList.add(new GuiButton(ID_CANCEL, right - 2 * bw - 4, by, bw, 20, I18n.format("gui.cancel")));
        this.buttonList.add(new GuiButton(ID_RESET, right - 3 * bw - 8, by, bw, 20, I18n.format("retrofuturelushcave.customize.reset")));
        rebuild();
    }

    private void rebuild() {
        this.rows.clear();
        int y = 0;
        y = add(new PresetRow(), y);
        if (!this.mods.isEmpty()) {
            y = add(new Header("retrofuturelushcave.customize.modded", "retrofuturelushcave.customize.modded.sub"), y);
            this.share = new Slider(0, 100, 5) {
                @Override
                int value() {
                    return options.moddedShare >= 0 ? options.moddedShare : defaultShare();
                }

                @Override
                void set(int v) {
                    options = options.withModdedShare(v == defaultShare() ? -1 : v);
                }

                @Override
                String label(int v) {
                    return I18n.format("retrofuturelushcave.customize.share.value", v);
                }
            };
            y = add(new SliderRow("retrofuturelushcave.customize.share", this.share), y);
            this.regionSize = new Slider(2, 6, 1) {
                @Override
                int value() {
                    return options.regionSize > 0 ? options.regionSize : ModConfig.height.terraBlenderRegionSize;
                }

                @Override
                void set(int v) {
                    options = options.withRegionSize(v == ModConfig.height.terraBlenderRegionSize ? -1 : v);
                }

                @Override
                String label(int v) {
                    return I18n.format("retrofuturelushcave.customize.regionSize.value", v);
                }
            };
            y = add(new SliderRow("retrofuturelushcave.customize.regionSize", this.regionSize), y);
            for (int i = 0; i < this.modIds.size(); i++) {
                y = add(new ModRow(this.modIds.get(i), ID_MOD + i), y);
            }
        }
        if (RetroFutureSettings.page(BiomeWeightsPage.ID) != null) {
            y = add(new Header("retrofuturelushcave.customize.weights", "retrofuturelushcave.customize.weights.sub"), y);
            y = add(new WeightsRow(), y);
        }
        this.contentHeight = y;
        this.scroll = MathHelper.clamp(this.scroll, 0, Math.max(0, this.contentHeight - (this.listBottom - this.listTop)));
    }

    private int add(Row r, int y) {
        r.y = y;
        this.rows.add(r);
        return y + r.h;
    }

    int defaultShare() {
        return ModdedBiomes.defaultShare(this.options.excludedMods);
    }

    // --- drawing -----------------------------------------------------------------------------------------------

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        this.info = "";
        drawCenteredString(this.fontRenderer, I18n.format("retrofuturelushcave.customize.title"), this.width / 2, 8, TEXT);

        int x = this.panelX + 4;
        int w = this.panelW - 12;
        ScaledResolution sr = new ScaledResolution(this.mc);
        int f = sr.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(this.panelX * f, this.mc.displayHeight - this.listBottom * f, this.panelW * f, (this.listBottom - this.listTop) * f);
        boolean inList = mouseY >= this.listTop && mouseY < this.listBottom;
        for (Row r : this.rows) {
            int ry = this.listTop + r.y - this.scroll;
            if (ry + r.h < this.listTop || ry > this.listBottom) {
                continue;
            }
            boolean hover = inList && mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + r.h;
            r.draw(x, ry, w, mouseX, mouseY, hover, partialTicks);
            if (hover && r.info() != null) {
                this.info = r.info();
            }
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        int view = this.listBottom - this.listTop;
        if (this.contentHeight > view) {
            int trackX = this.panelX + this.panelW - 6;
            int barH = Math.max(12, view * view / this.contentHeight);
            int barY = this.listTop + (view - barH) * this.scroll / Math.max(1, this.contentHeight - view);
            Gui.drawRect(trackX, this.listTop, trackX + 6, this.listBottom, 0xFF000000);
            Gui.drawRect(trackX, barY, trackX + 6, barY + barH, 0xFF808080);
            Gui.drawRect(trackX, barY, trackX + 5, barY + barH - 1, 0xFFC0C0C0);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
        if (!this.info.isEmpty()) {
            List<String> lines = this.fontRenderer.listFormattedStringToWidth(this.info, 200);
            drawHoveringText(lines, mouseX, mouseY);
        }
    }

    private String trim(String text, int width) {
        if (this.fontRenderer.getStringWidth(text) <= width) {
            return text;
        }
        return this.fontRenderer.trimStringToWidth(text, Math.max(0, width - this.fontRenderer.getStringWidth("..."))) + "...";
    }

    // --- input -------------------------------------------------------------------------------------------------

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == ID_DONE) {
            this.parent.chunkProviderSettingsJson = this.options.write();
            this.mc.displayGuiScreen(this.parent);
        } else if (button.id == ID_CANCEL) {
            this.mc.displayGuiScreen(this.parent);
        } else if (button.id == ID_RESET) {
            this.options = WorldOptions.DEFAULT;
            rebuild();
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0 || mouseY < this.listTop || mouseY >= this.listBottom) {
            return;
        }
        int x = this.panelX + 4;
        int w = this.panelW - 12;
        for (Row r : this.rows) {
            int ry = this.listTop + r.y - this.scroll;
            if (mouseY >= ry && mouseY < ry + r.h && mouseX >= x && mouseX < x + w) {
                r.click(mouseX, mouseY);
                return;
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (this.dragging != null) {
            this.dragging.setFrom(mouseX);
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        this.dragging = null;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int max = Math.max(0, this.contentHeight - (this.listBottom - this.listTop));
            this.scroll = MathHelper.clamp(this.scroll - Integer.signum(wheel) * 20, 0, max);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    void playClick() {
        this.mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(
                net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    // --- rows --------------------------------------------------------------------------------------------------

    abstract class Row {
        int y;
        int h;

        abstract void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks);

        void click(int mouseX, int mouseY) {
        }

        String info() {
            return null;
        }
    }

    final class Header extends Row {
        final String name;
        final String sub;

        Header(String name, String sub) {
            this.name = name;
            this.sub = sub;
            this.h = 22;
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            fontRenderer.drawStringWithShadow(I18n.format(this.name), x + 2, y + 6, TEXT);
        }

        @Override
        String info() {
            return I18n.format(this.sub);
        }
    }

    final class PresetRow extends Row {
        final GuiButton button = new GuiButton(-1, 0, 0, 150, 20, "");

        PresetRow() {
            this.h = 28;
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            this.button.x = x + 2;
            this.button.y = y + 3;
            this.button.width = Math.min(200, w - 8);
            this.button.displayString = I18n.format("retrofuturelushcave.customize.preset") + ": "
                    + I18n.format(presetKey(options.preset));
            this.button.drawButton(mc, mouseX, mouseY, partialTicks);
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (this.button.mousePressed(mc, mouseX, mouseY)) {
                options = options.withPreset((options.preset + 1) % Presets.COUNT);
            }
        }

        @Override
        String info() {
            return I18n.format(presetKey(options.preset) + ".info");
        }
    }

    static String presetKey(int preset) {
        return "retrofuturelushcave.customize.preset." + Presets.name(preset);
    }

    abstract class Slider {
        final int min;
        final int max;
        final int step;
        final GuiButton button = new GuiButton(-1, 0, 0, 120, 20, "") {
            @Override
            protected int getHoverState(boolean mouseOver) {
                return 0;
            }

            @Override
            protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
                if (this.visible) {
                    mc.getTextureManager().bindTexture(BUTTON_TEXTURES);
                    GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                    int knob = this.x + (int) (fraction(value()) * (double) (this.width - 8));
                    drawTexturedModalRect(knob, this.y, 0, 66, 4, 20);
                    drawTexturedModalRect(knob + 4, this.y, 196, 66, 4, 20);
                }
            }
        };

        Slider(int min, int max, int step) {
            this.min = min;
            this.max = max;
            this.step = step;
        }

        abstract int value();

        abstract void set(int v);

        abstract String label(int v);

        double fraction(int v) {
            return MathHelper.clamp((double) (v - this.min) / (double) (this.max - this.min), 0.0D, 1.0D);
        }

        void setFrom(int mouseX) {
            double f = MathHelper.clamp((double) (mouseX - (this.button.x + 4)) / (double) (this.button.width - 8), 0.0D, 1.0D);
            int v = this.min + (int) Math.round(f * (this.max - this.min) / this.step) * this.step;
            if (v != value()) {
                set(v);
            }
        }

        void draw(int x, int y, int w, int mouseX, int mouseY, float partialTicks) {
            this.button.x = x;
            this.button.y = y;
            this.button.width = w;
            this.button.displayString = label(value());
            this.button.drawButton(mc, mouseX, mouseY, partialTicks);
        }

        boolean inside(int mouseX, int mouseY) {
            return mouseX >= this.button.x && mouseX < this.button.x + this.button.width && mouseY >= this.button.y
                    && mouseY < this.button.y + 20;
        }
    }

    final class SliderRow extends Row {
        final String key;
        final Slider slider;

        SliderRow(String key, Slider slider) {
            this.key = key;
            this.slider = slider;
            this.h = 24;
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            int sw = Math.min(150, w / 2);
            int sx = x + w - sw;
            this.slider.draw(sx, y + 2, sw, mouseX, mouseY, partialTicks);
            String name = I18n.format(this.key);
            int nameW = sx - x - 6;
            fontRenderer.drawStringWithShadow(trim(name, nameW), x + 2, y + 6, TEXT);
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (this.slider.inside(mouseX, mouseY)) {
                dragging = this.slider;
                this.slider.setFrom(mouseX);
            }
        }

        @Override
        String info() {
            return I18n.format(this.key + ".info");
        }
    }

    final class ModRow extends Row {
        final String modid;
        final GuiButton toggle;

        ModRow(String modid, int id) {
            this.modid = modid;
            this.toggle = new GuiButton(id, 0, 0, 44, 20, "");
            this.h = 24;
        }

        boolean on() {
            return !options.excludedMods.contains(this.modid);
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            this.toggle.x = x + w - 50;
            this.toggle.y = y + 2;
            this.toggle.displayString = I18n.format(on() ? "options.on" : "options.off");
            this.toggle.drawButton(mc, mouseX, mouseY, partialTicks);
            ModContainer container = Loader.instance().getIndexedModList().get(this.modid);
            String name = container != null ? container.getName() : this.modid;
            int nameW = this.toggle.x - x - 6;
            fontRenderer.drawStringWithShadow(trim(name, nameW), x + 2, y + 6, on() ? TEXT : MUTED);
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (this.toggle.mousePressed(mc, mouseX, mouseY)) {
                playClick();
                options = options.withExcluded(this.modid, on());
            }
        }

        @Override
        String info() {
            return I18n.format("retrofuturelushcave.customize.mod.info");
        }
    }

    final class WeightsRow extends Row {
        final GuiButton open = new GuiButton(ID_WEIGHTS, 0, 0, 150, 20, "");

        WeightsRow() {
            this.h = 26;
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            this.open.x = x + 2;
            this.open.y = y + 3;
            this.open.width = Math.min(200, w - 8);
            this.open.displayString = I18n.format("retrofuturelushcave.customize.weights.open");
            this.open.drawButton(mc, mouseX, mouseY, partialTicks);
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (this.open.mousePressed(mc, mouseX, mouseY)) {
                playClick();
                mc.displayGuiScreen(new SettingsScreen(CustomizeWorldScreen.this, BiomeWeightsPage.ID));
            }
        }

        @Override
        String info() {
            return I18n.format("retrofuturelushcave.customize.weights.info");
        }
    }
}
