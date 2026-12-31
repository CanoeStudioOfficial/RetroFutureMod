package com.canoestudio.retrofuturelushcave.client;

import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.datapack.NewWorldPacks;
import com.canoestudio.retrofuturecore.datapack.PackRepository;
import com.canoestudio.retrofuturecore.datapack.client.NewWorldPacksClient;
import com.canoestudio.retrofuturecore.settings.RetroFutureSettings;
import com.canoestudio.retrofuturecore.settings.BiomeWeightsPage;
import com.canoestudio.retrofuturecore.settings.Family;
import com.canoestudio.retrofuturecore.settings.SettingsModel;
import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.terrain.ModdedBiomes;
import com.canoestudio.retrofuturelushcave.terrain.WorldOptions;
import com.canoestudio.retrofuturelushcave.terrain.core.Presets;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiCreateWorld;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Create World's Customize screen for the Caves &amp; Cliffs world type, in the family's settings look (RetroFutureCore's
 * settings screen): the vanilla preset (Normal, Large Biomes, Amplified), the modded biomes' share, region size and
 * mods when a mod with overworld biomes is installed, the data packs with biomes (their on/off is the one of Core's Data
 * Packs screen), and a way to Core's Biome Weights page. What it sets goes into the
 * world's generator options ({@link WorldOptions}), so each world keeps its own. There is deliberately no temperature,
 * rainfall or land size slider: any of those would change what a seed makes, and seeds match vanilla's.
 */
public final class CustomizeWorldScreen extends GuiScreen {

    // RetroFutureCore's settings palette (SettingsStyle).
    private static final int PANEL = 0xFF2B2B2B;
    private static final int WELL = 0xFF1B1B1B;
    private static final int BEVEL_LIGHT = 0xFF5E5E5E;
    private static final int BEVEL_DARK = 0xFF141414;
    private static final int ROW = 0xFF242424;
    private static final int ROW_HOVER = 0xFF3A3A3A;
    private static final int SELECTED = 0xFF454545;
    private static final int LINE = 0xFF4C4C4C;
    private static final int TEXT = 0xFFFFFF;
    private static final int MUTED = 0xFFA0A0A0;
    private static final int DIM = 0xFF707070;
    private static final int CHANGED = 0xFFD34D;

    private static final int ID_DONE = 1;
    private static final int ID_CANCEL = 2;
    private static final int ID_RESET = 3;
    private static final int ID_WEIGHTS = 4;
    private static final int ID_PACKS = 5;
    private static final int ID_PRESET = 10;
    private static final int ID_MOD = 100;

    private final GuiCreateWorld parent;
    private WorldOptions options;
    /** Mod id to biome count, of the mods whose biomes can take part; empty hides the Modded Biomes section. */
    private final Map<String, Integer> mods;
    private final List<String> modIds = new ArrayList<String>();
    private final int color;
    /** The new world's data packs, or null where Core offers none. */
    private final NewWorldPacks packs;
    /** Packs switched here and not yet kept: Done keeps them, Cancel does not. */
    private final Map<String, Boolean> switched = new java.util.HashMap<String, Boolean>();
    /** Packs whose files were still being read when the rows were made. */
    private boolean reading;

    private static final int GAP = 2;

    private int sideX;
    private int sideW;
    private int mainX;
    private int mainW;
    private int titleRoom;
    private int top;
    private int bottom;
    private int scroll;
    private int contentHeight;
    private final List<Row> rows = new ArrayList<Row>();
    /** The section keys, in the sidebar's order, and their rectangles: {x0, y0, x1, y1, index}. */
    private final List<String> sections = new ArrayList<String>();
    private final List<int[]> sideRects = new ArrayList<int[]>();
    /** The section shown in the panel on the right. */
    private String section = "preset";
    /** The Biome Weights changes staged on the right, saved with Done. */
    private final Map<SettingsModel.Entry, String[]> weightStaged = new LinkedHashMap<SettingsModel.Entry, String[]>();
    private BiomeWeights.Dimension weightDim;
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
        Family.Member m = Family.get(RetroFutureLushCave.MOD_ID);
        this.color = m != null ? m.color : 0xA678F0;
        this.packs = NewWorldPacksClient.available() && CoreConfig.dataPacks.worldGeneration ? NewWorldPacksClient.packs(parent) : null;
    }

    /** WorldType.onCustomizeButton. */
    public static void open(Minecraft mc, GuiCreateWorld parent) {
        mc.displayGuiScreen(new CustomizeWorldScreen(parent));
    }

    // --- layout ------------------------------------------------------------------------------------------------

    @Override
    public void initGui() {
        // A slim header bar with the title and the buttons on its right, a sidebar of the sections on the left, and
        // the chosen section's settings in a panel on the right, so the arrangement matches neither vanilla's nor the
        // upstream screen's.
        this.sideX = 6;
        this.sideW = MathHelper.clamp(this.width / 4, 84, 132);
        this.mainX = this.sideX + this.sideW + 6;
        this.mainW = this.width - 6 - this.mainX;
        this.top = 36;
        this.bottom = this.height - 8;
        this.buttonList.clear();
        int bw = this.width >= 420 ? 60 : 50;
        int bx = this.width - 10 - bw;
        int resetX = bx - 2 * (bw + 4);
        int by = 6;
        this.buttonList.add(new GuiButton(ID_RESET, resetX, by, bw, 20, I18n.format("retrofuturelushcave.customize.reset")));
        this.buttonList.add(new GuiButton(ID_CANCEL, bx - (bw + 4), by, bw, 20, I18n.format("gui.cancel")));
        this.buttonList.add(new GuiButton(ID_DONE, bx, by, bw, 20, I18n.format("gui.done")));
        this.titleRoom = Math.max(20, resetX - 34);
        rebuild();
    }

    private void rebuild() {
        this.rows.clear();
        this.dragging = null;
        this.sections.clear();
        this.sections.add("preset");
        if (!this.mods.isEmpty()) {
            this.sections.add("modded");
        }
        if (this.packs != null) {
            this.sections.add("packs");
        }
        if (RetroFutureSettings.page(BiomeWeightsPage.ID) != null) {
            this.sections.add("weights");
        }
        if (!this.sections.contains(this.section)) {
            this.section = "preset";
        }
        this.sideRects.clear();
        int sy = this.top;
        for (int i = 0; i < this.sections.size(); i++) {
            this.sideRects.add(new int[] {this.sideX, sy, this.sideX + this.sideW, sy + 24, i});
            sy += 28;
        }
        int y = 0;
        this.reading = false;
        if ("preset".equals(this.section)) {
            y = add(new PresetRow(), y);
        } else if ("modded".equals(this.section)) {
            this.share = new Slider(0, 100, 5) {
                @Override
                int value() {
                    return options.moddedShare >= 0 ? options.moddedShare : defaultShare();
                }

                @Override
                int mark() {
                    return defaultShare();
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
            y = add(new SliderRow("retrofuturelushcave.customize.share", this.share, () -> this.options.moddedShare >= 0,
                    () -> this.options = this.options.withModdedShare(-1)), y);
            this.regionSize = new Slider(2, 6, 1) {
                @Override
                int value() {
                    return options.regionSize > 0 ? options.regionSize : ModConfig.height.terraBlenderRegionSize;
                }

                @Override
                int mark() {
                    return ModConfig.height.terraBlenderRegionSize;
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
            y = add(new SliderRow("retrofuturelushcave.customize.regionSize", this.regionSize, () -> this.options.regionSize > 0,
                    () -> this.options = this.options.withRegionSize(-1)), y);
            for (int i = 0; i < this.modIds.size(); i++) {
                y = add(new ModRow(this.modIds.get(i), ID_MOD + i), y);
            }
        } else if ("packs".equals(this.section) && this.packs != null) {
            List<PackRepository.Pack> all = new ArrayList<PackRepository.Pack>(this.packs.selected());
            all.addAll(this.packs.available());
            all.sort((a, b) -> NewWorldPacks.name(a).compareToIgnoreCase(NewWorldPacks.name(b)));
            for (PackRepository.Pack p : all) {
                NewWorldPacks.Biomes biomes = this.packs.biomes(p);
                if (biomes == null) {
                    this.reading = true;
                } else if (!biomes.isEmpty()) {
                    y = add(new PackRow(p, biomes), y);
                }
            }
            y = add(new PacksRow(), y);
        } else if ("weights".equals(this.section)) {
            SettingsModel.Page page = RetroFutureSettings.page(BiomeWeightsPage.ID);
            if (page != null) {
                List<BiomeWeights.Dimension> dims = BiomeWeightsPage.dimensions(page);
                if (this.weightDim == null || !dims.contains(this.weightDim)) {
                    this.weightDim = dims.isEmpty() ? BiomeWeights.Dimension.OVERWORLD : dims.get(0);
                }
                y = add(new DimRow(dims), y);
                for (SettingsModel.Group g : page.groups) {
                    if (BiomeWeightsPage.dimension(g) != this.weightDim || g.entries.isEmpty()) {
                        continue;
                    }
                    y = add(new ModLabelRow(g), y);
                    for (SettingsModel.Entry e : g.entries) {
                        y = add(new WeightRow(e), y);
                    }
                }
            }
        }
        this.contentHeight = y;
        this.scroll = MathHelper.clamp(this.scroll, 0, Math.max(0, this.contentHeight - (this.bottom - this.top - 8)));
    }

    private String sectionLabel(String key) {
        if ("preset".equals(key)) {
            return I18n.format("retrofuturelushcave.customize.preset");
        }
        if ("modded".equals(key)) {
            return I18n.format("retrofuturelushcave.customize.modded");
        }
        if ("packs".equals(key)) {
            return I18n.format("retrofuturelushcave.customize.packs");
        }
        return I18n.format("retrofuturelushcave.customize.weights");
    }

    /** @return the block a section shows in the sidebar */
    private static String sectionBlock(String key) {
        if ("preset".equals(key)) {
            return "minecraft:grass";
        }
        if ("modded".equals(key)) {
            return "minecraft:leaves";
        }
        if ("packs".equals(key)) {
            return "minecraft:chest";
        }
        return "retrofuturelushcave:amethyst_block";
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.reading) {
            rebuild();
        }
    }

    /** Keeps what was switched here in the new world's choice of packs. */
    private void keepPacks() {
        for (Map.Entry<String, Boolean> e : this.switched.entrySet()) {
            PackRepository.Pack p = this.packs.find(e.getKey());
            if (p != null && e.getValue()) {
                this.packs.select(p);
            } else if (p != null) {
                this.packs.unselect(p);
            }
        }
        this.switched.clear();
    }

    private int add(Row r, int y) {
        r.y = y;
        this.rows.add(r);
        return y + r.h + GAP;
    }

    int defaultShare() {
        return ModdedBiomes.defaultShare(this.options.excludedMods);
    }

    // --- drawing -----------------------------------------------------------------------------------------------

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        this.info = "";
        // The window: a slim header bar with the title on the left and the buttons on the right, a sidebar of the
        // sections on the left (the chosen one pressed in), and the chosen section's settings in the panel on the
        // right, the hovered row's explanation as a floating box.
        Family.Member m = Family.get(RetroFutureLushCave.MOD_ID);
        panel(6, 4, this.width - 6, 28);
        if (m != null) {
            icon(m, 10, 7, 16);
        }
        this.fontRenderer.drawStringWithShadow(trim(I18n.format("retrofuturelushcave.customize.title"), this.titleRoom), 30, 10, 0xFFFFFF);
        for (int[] r : this.sideRects) {
            String key = this.sections.get(r[4]);
            boolean sel = key.equals(this.section);
            boolean hover = mouseX >= r[0] && mouseX < r[2] && mouseY >= r[1] && mouseY < r[3];
            if (sel) {
                well(r[0], r[1], r[2], r[3]);
            } else {
                panel(r[0], r[1], r[2], r[3]);
                if (hover) {
                    Gui.drawRect(r[0] + 2, r[1] + 2, r[2] - 2, r[3] - 2, ROW_HOVER);
                }
            }
            ItemStack icon = blockStack(sectionBlock(key));
            int tx = r[0] + 8;
            if (icon != null) {
                renderStack(icon, r[0] + 5, r[1] + 6, 12);
                tx = r[0] + 21;
            }
            String label = trim(sectionLabel(key), r[2] - tx - 6);
            this.fontRenderer.drawString(label, tx, r[1] + 8, sel ? TEXT : hover ? 0xFFFFFF : MUTED);
        }
        panel(this.mainX, this.top, this.mainX + this.mainW, this.bottom);

        int x = this.mainX + 8;
        int w = this.mainW - 16;
        ScaledResolution sr = new ScaledResolution(this.mc);
        int f = sr.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((this.mainX + 2) * f, this.mc.displayHeight - (this.bottom - 2) * f, (this.mainW - 4) * f,
                (this.bottom - this.top - 4) * f);
        boolean inList = mouseX >= this.mainX && mouseX < this.mainX + this.mainW && mouseY >= this.top && mouseY < this.bottom;
        for (Row r : this.rows) {
            int ry = this.top + 4 + r.y - this.scroll;
            if (ry + r.h < this.top || ry > this.bottom) {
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
        int view = this.bottom - this.top - 8;
        if (this.contentHeight > view) {
            int bx = this.mainX + this.mainW - 8;
            int wy = this.top + 4;
            Gui.drawRect(bx, wy, bx + 3, wy + view, 0xFF101010);
            int barH = Math.max(12, view * view / this.contentHeight);
            int barY = wy + (view - barH) * this.scroll / Math.max(1, this.contentHeight - view);
            Gui.drawRect(bx, barY, bx + 3, barY + barH, 0xFF9A9A9A);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (!this.info.isEmpty()) {
            drawInfoTooltip(mouseX, mouseY);
        }
    }

    /** The hovered row's explanation, in a small box beside the cursor. */
    private void drawInfoTooltip(int mouseX, int mouseY) {
        List<String> lines = this.fontRenderer.listFormattedStringToWidth(this.info, Math.min(300, this.width - 40));
        int w = 0;
        for (String line : lines) {
            w = Math.max(w, this.fontRenderer.getStringWidth(line));
        }
        int h = Math.max(10, lines.size() * 10);
        int x = mouseX + 12;
        int y = mouseY + 10;
        if (x + w + 10 > this.width) {
            x = mouseX - w - 14;
        }
        if (y + h + 10 > this.height) {
            y = mouseY - h - 14;
        }
        x = Math.max(4, x);
        y = Math.max(4, y);
        Gui.drawRect(x - 5, y - 5, x + w + 5, y + h + 5, 0xFF000000);
        Gui.drawRect(x - 4, y - 4, x + w + 4, y + h + 4, WELL);
        Gui.drawRect(x - 4, y - 4, x + w + 4, y - 3, BEVEL_DARK);
        Gui.drawRect(x - 4, y - 4, x - 3, y + h + 4, BEVEL_DARK);
        for (int i = 0; i < lines.size(); i++) {
            this.fontRenderer.drawString(lines.get(i), x, y + i * 10, 0xC8C8C8);
        }
    }

    /** A raised panel in the old vanilla manner: black outline, solid face, light top-left and dark bottom-right bevels. */
    private static void panel(int x0, int y0, int x1, int y1) {
        Gui.drawRect(x0, y0, x1, y1, 0xFF000000);
        Gui.drawRect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PANEL);
        Gui.drawRect(x0 + 1, y0 + 1, x1 - 1, y0 + 2, BEVEL_LIGHT);
        Gui.drawRect(x0 + 1, y0 + 1, x0 + 2, y1 - 1, BEVEL_LIGHT);
        Gui.drawRect(x0 + 1, y1 - 2, x1 - 1, y1 - 1, BEVEL_DARK);
        Gui.drawRect(x1 - 2, y0 + 1, x1 - 1, y1 - 1, BEVEL_DARK);
    }

    /** A recessed well: the opposite bevel, for a sidebar item that is chosen. */
    private static void well(int x0, int y0, int x1, int y1) {
        Gui.drawRect(x0, y0, x1, y1, 0xFF000000);
        Gui.drawRect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, WELL);
        Gui.drawRect(x0 + 1, y0 + 1, x1 - 1, y0 + 2, BEVEL_DARK);
        Gui.drawRect(x0 + 1, y0 + 1, x0 + 2, y1 - 1, BEVEL_DARK);
        Gui.drawRect(x0 + 1, y1 - 2, x1 - 1, y1 - 1, BEVEL_LIGHT);
        Gui.drawRect(x1 - 2, y0 + 1, x1 - 1, y1 - 1, BEVEL_LIGHT);
    }

    private void icon(Family.Member m, int x, int y, int size) {
        ItemStack stack = blockStack(m.block);
        if (stack != null) {
            renderStack(stack, x, y, size);
            return;
        }
        this.mc.getTextureManager().bindTexture(new ResourceLocation("retrofuturecore", "textures/gui/family/" + m.icon + ".png"));
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, size, size, size, size);
    }

    /** Draws an item (a block, rendered as a block) scaled to {@code size}. */
    private void renderStack(ItemStack stack, int x, int y, int size) {
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, 0.0F);
        GlStateManager.scale(size / 16.0F, size / 16.0F, 1.0F);
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        this.mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        GlStateManager.popMatrix();
        if (!depth) {
            GlStateManager.disableDepth();
        }
        GlStateManager.disableLighting();
    }

    /** @return the icon a group names, else its mod's family block, as a stack; null for none */
    private static ItemStack groupIcon(SettingsModel.Group g) {
        ItemStack stack = blockStack(g.icon);
        if (stack != null) {
            return stack;
        }
        int dot = g.path.lastIndexOf('.');
        String modid = dot >= 0 ? g.path.substring(dot + 1) : "";
        Family.Member m = Family.get(modid);
        return m != null ? blockStack(m.block) : null;
    }

    /** @return the member's block as a stack, or null when that block is not installed */
    private static ItemStack blockStack(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        Item item = Item.getByNameOrId(id);
        if (item == null || item == net.minecraft.init.Items.AIR) {
            Block block = Block.getBlockFromName(id);
            item = block == null ? null : Item.getItemFromBlock(block);
        }
        return item == null || item == net.minecraft.init.Items.AIR ? null : new ItemStack(item);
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
            keepPacks();
            if (!this.weightStaged.isEmpty()) {
                RetroFutureSettings.apply(new LinkedHashMap<SettingsModel.Entry, String[]>(this.weightStaged), this.mc.world != null);
                this.weightStaged.clear();
            }
            this.mc.displayGuiScreen(this.parent);
        } else if (button.id == ID_CANCEL) {
            this.mc.displayGuiScreen(this.parent);
        } else if (button.id == ID_RESET) {
            this.options = WorldOptions.DEFAULT;
            this.switched.clear();
            SettingsModel.Page weights = RetroFutureSettings.page(BiomeWeightsPage.ID);
            if (weights != null) {
                this.weightStaged.clear();
                for (SettingsModel.Entry e : weights.entries) {
                    BiomeWeights.Registered r = BiomeWeightsPage.biome(e);
                    if (r != null) {
                        stageWeight(e, r.defaultWeight);
                    }
                }
            }
            rebuild();
        }
    }

    // --- biome weights ----------------------------------------------------------------------------------------

    private double weight(SettingsModel.Entry e) {
        String[] v = this.weightStaged.get(e);
        String s = v != null ? v[0] : e.get()[0];
        try {
            return Double.parseDouble(s.trim());
        } catch (RuntimeException ex) {
            return 1.0D;
        }
    }

    private void stageWeight(SettingsModel.Entry e, double w) {
        String[] v = new String[] {BiomeWeights.format(w)};
        if (SettingsModel.same(v, e.get())) {
            this.weightStaged.remove(e);
        } else {
            this.weightStaged.put(e, v);
        }
    }

    private static int nearestStop(double w) {
        int best = 0;
        for (int i = 1; i < BiomeWeightsPage.STOPS.length; i++) {
            if (Math.abs(BiomeWeightsPage.STOPS[i] - w) < Math.abs(BiomeWeightsPage.STOPS[best] - w)) {
                best = i;
            }
        }
        return best;
    }

    private static String weightLabel(double w) {
        return w == 0.0D ? I18n.format("options.off")
                : I18n.format("retrofuturecore.settings.biomes.times", BiomeWeights.format(w));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0 || mouseY < this.top || mouseY >= this.bottom) {
            return;
        }
        for (int[] r : this.sideRects) {
            if (mouseX >= r[0] && mouseX < r[2] && mouseY >= r[1] && mouseY < r[3]) {
                String key = this.sections.get(r[4]);
                if (!key.equals(this.section)) {
                    this.section = key;
                    this.scroll = 0;
                    rebuild();
                    playClick();
                }
                return;
            }
        }
        int x = this.mainX + 8;
        int w = this.mainW - 16;
        for (Row r : new ArrayList<Row>(this.rows)) {
            int ry = this.top + 4 + r.y - this.scroll;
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
            int max = Math.max(0, this.contentHeight - (this.bottom - this.top - 8));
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

    /** The three vanilla presets, one button each, the chosen one marked. */
    final class PresetRow extends Row {
        final GuiButton[] buttons = new GuiButton[Presets.COUNT];
        int hovered = -1;

        PresetRow() {
            this.h = 46;
            for (int p = 0; p < Presets.COUNT; p++) {
                this.buttons[p] = new GuiButton(ID_PRESET + p, 0, 0, 100, 20, I18n.format(presetKey(p)));
            }
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            int bw = (w - 16) / Presets.COUNT;
            this.hovered = -1;
            for (int p = 0; p < Presets.COUNT; p++) {
                GuiButton b = this.buttons[p];
                b.x = x + 6 + p * (bw + 2);
                b.y = y + 3;
                b.width = bw;
                boolean chosen = options.preset == p;
                b.displayString = (chosen ? "§l" : "") + I18n.format(presetKey(p));
                b.drawButton(mc, mouseX, mouseY, partialTicks);
                if (hover && mouseX >= b.x && mouseX < b.x + bw && mouseY >= b.y && mouseY < b.y + 20) {
                    this.hovered = p;
                }
            }
            fontRenderer.drawString(trim(I18n.format(presetKey(options.preset) + ".sub"), w - 12), x + 6, y + 30, MUTED);
        }

        @Override
        void click(int mouseX, int mouseY) {
            for (int p = 0; p < Presets.COUNT; p++) {
                GuiButton b = this.buttons[p];
                if (mouseX >= b.x && mouseX < b.x + b.width && mouseY >= b.y && mouseY < b.y + 20) {
                    playClick();
                    options = options.withPreset(p);
                    return;
                }
            }
        }

        @Override
        String info() {
            int p = this.hovered >= 0 ? this.hovered : options.preset;
            return I18n.format(presetKey(p) + ".info");
        }
    }

    static String presetKey(int preset) {
        return "retrofuturelushcave.customize.preset." + Presets.name(preset);
    }

    /** An integer slider drawn as the settings screen's: vanilla's button with a handle and a mark at the default. */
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

        abstract int mark();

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

        String text() {
            return label(value());
        }

        void draw(int x, int y, int w, int mouseX, int mouseY, float partialTicks) {
            this.button.x = x;
            this.button.y = y;
            this.button.width = w;
            this.button.displayString = text();
            this.button.drawButton(mc, mouseX, mouseY, partialTicks);
            int tx = x + 4 + (int) (fraction(mark()) * (w - 8));
            Gui.drawRect(tx - 1, y + 17, tx + 1, y + 20, 0xFF000000 | CHANGED);
        }

        boolean inside(int mouseX, int mouseY) {
            return mouseX >= this.button.x && mouseX < this.button.x + this.button.width && mouseY >= this.button.y
                    && mouseY < this.button.y + 20;
        }
    }

    /** A named setting with a slider and a reset to the config's value. */
    final class SliderRow extends Row {
        final String key;
        final Slider slider;
        final java.util.function.BooleanSupplier changed;
        final Runnable reset;
        final GuiButton resetButton = new GuiButton(-1, 0, 0, 20, 20, "↺");

        SliderRow(String key, Slider slider, java.util.function.BooleanSupplier changed, Runnable reset) {
            this.key = key;
            this.slider = slider;
            this.changed = changed;
            this.reset = reset;
            this.h = 24;
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            if (hover) {
                Gui.drawRect(x, y + 1, x + w, y + this.h - 1, ROW_HOVER);
            }
            int sw = Math.min(140, w / 2 - 10);
            int sx = x + w - sw - 26;
            this.slider.draw(sx, y + 2, sw, mouseX, mouseY, partialTicks);
            this.resetButton.x = x + w - 22;
            this.resetButton.y = y + 2;
            this.resetButton.enabled = this.changed.getAsBoolean();
            this.resetButton.drawButton(mc, mouseX, mouseY, partialTicks);
            String name = I18n.format(this.key);
            int nameW = sx - x - 14;
            fontRenderer.drawString(trim(name, nameW), x + 8, y + 3, TEXT);
            if (this.changed.getAsBoolean()) {
                fontRenderer.drawString("*", x + 9 + Math.min(nameW, fontRenderer.getStringWidth(name)), y + 3, CHANGED);
            }
            fontRenderer.drawString(trim(I18n.format(this.key + ".sub"), nameW), x + 8, y + 13, MUTED);
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (this.slider.inside(mouseX, mouseY)) {
                dragging = this.slider;
                this.slider.setFrom(mouseX);
            } else if (this.resetButton.enabled && this.resetButton.mousePressed(mc, mouseX, mouseY)) {
                playClick();
                this.reset.run();
            }
        }

        @Override
        String info() {
            return I18n.format(this.key + ".info");
        }
    }

    /** One mod whose overworld biomes can take part, with its on/off. */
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
            if (hover) {
                Gui.drawRect(x, y + 1, x + w, y + this.h - 1, ROW_HOVER);
            }
            Gui.drawRect(x + 8, y, x + 9, y + this.h, LINE);
            this.toggle.x = x + w - 70;
            this.toggle.y = y + 2;
            this.toggle.displayString = I18n.format(on() ? "options.on" : "options.off");
            this.toggle.drawButton(mc, mouseX, mouseY, partialTicks);
            ModContainer container = Loader.instance().getIndexedModList().get(this.modid);
            String name = container != null ? container.getName() : this.modid;
            int nameW = this.toggle.x - x - 20;
            fontRenderer.drawString(trim(name, nameW), x + 14, y + 3, on() ? TEXT : MUTED);
            fontRenderer.drawString(trim(I18n.format("retrofuturelushcave.customize.mod.biomes", mods.get(this.modid)), nameW),
                    x + 14, y + 13, DIM);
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

    /** One data pack with biomes, with the switch Core's Data Packs screen has for it. */
    final class PackRow extends Row {
        final PackRepository.Pack pack;
        final NewWorldPacks.Biomes biomes;
        final GuiButton toggle = new GuiButton(ID_PACKS, 0, 0, 44, 20, "");
        final String names;

        PackRow(PackRepository.Pack pack, NewWorldPacks.Biomes biomes) {
            this.pack = pack;
            this.biomes = biomes;
            this.h = 24;
            StringBuilder b = new StringBuilder();
            for (List<String> ids : java.util.Arrays.asList(biomes.added, biomes.changed)) {
                for (String id : ids) {
                    b.append(b.length() == 0 ? "" : ", ").append(id);
                }
            }
            this.names = b.toString();
        }

        boolean on() {
            Boolean now = switched.get(this.pack.id);
            return now != null ? now : packs.selected().contains(this.pack);
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            if (hover) {
                Gui.drawRect(x, y + 1, x + w, y + this.h - 1, ROW_HOVER);
            }
            Gui.drawRect(x + 8, y, x + 9, y + this.h, LINE);
            this.toggle.x = x + w - 70;
            this.toggle.y = y + 2;
            this.toggle.displayString = I18n.format(on() ? "options.on" : "options.off");
            this.toggle.drawButton(mc, mouseX, mouseY, partialTicks);
            int nameW = this.toggle.x - x - 20;
            fontRenderer.drawString(trim(NewWorldPacks.name(this.pack), nameW), x + 14, y + 3, on() ? TEXT : MUTED);
            String count = this.biomes.added.isEmpty() ? "" : I18n.format("retrofuturelushcave.customize.packs.new", this.biomes.added.size());
            if (!this.biomes.changed.isEmpty()) {
                count += (count.isEmpty() ? "" : ", ") + I18n.format("retrofuturelushcave.customize.packs.changed", this.biomes.changed.size());
            }
            fontRenderer.drawString(trim(count, nameW), x + 14, y + 13, DIM);
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (this.toggle.mousePressed(mc, mouseX, mouseY)) {
                playClick();
                switched.put(this.pack.id, !on());
            }
        }

        @Override
        String info() {
            // On the switch what it does, elsewhere the pack's biomes by name.
            return this.toggle.isMouseOver() ? I18n.format("retrofuturelushcave.customize.packs.info")
                    : trim(this.names, 2 * (mainW - 16) - 60);
        }
    }

    /** Opens Core's Data Packs screen, where packs are added and ordered. */
    final class PacksRow extends Row {
        final GuiButton open = new GuiButton(ID_PACKS, 0, 0, 150, 20, "");

        PacksRow() {
            this.h = 26;
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            this.open.x = x + 6;
            this.open.y = y + 3;
            this.open.width = Math.min(180, w - 12);
            this.open.displayString = I18n.format("retrofuturelushcave.customize.packs.open");
            this.open.drawButton(mc, mouseX, mouseY, partialTicks);
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (this.open.mousePressed(mc, mouseX, mouseY)) {
                playClick();
                keepPacks();
                NewWorldPacksClient.open(parent, CustomizeWorldScreen.this);
            }
        }

        @Override
        String info() {
            return I18n.format("retrofuturelushcave.customize.packs.open.info");
        }
    }

    /** The Biome Weights dimension tabs (Overworld, Nether, End) shown in the panel. */
    final class DimRow extends Row {
        final List<BiomeWeights.Dimension> dims;
        final GuiButton[] buttons;

        DimRow(List<BiomeWeights.Dimension> dims) {
            this.dims = dims;
            this.buttons = new GuiButton[dims.size()];
            this.h = 26;
            for (int i = 0; i < dims.size(); i++) {
                this.buttons[i] = new GuiButton(-1, 0, 0, 60, 20, I18n.format(dims.get(i).langKey()));
            }
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            int n = this.dims.size();
            int bw = Math.min(90, (w - 2 * (n - 1)) / Math.max(1, n));
            for (int i = 0; i < n; i++) {
                GuiButton b = this.buttons[i];
                b.x = x + i * (bw + 2);
                b.y = y + 3;
                b.width = bw;
                boolean chosen = this.dims.get(i) == weightDim;
                b.displayString = (chosen ? "§l" : "") + I18n.format(this.dims.get(i).langKey());
                b.drawButton(mc, mouseX, mouseY, partialTicks);
            }
        }

        @Override
        void click(int mouseX, int mouseY) {
            for (int i = 0; i < this.dims.size(); i++) {
                if (this.buttons[i].mousePressed(mc, mouseX, mouseY)) {
                    playClick();
                    weightDim = this.dims.get(i);
                    scroll = 0;
                    rebuild();
                    return;
                }
            }
        }

        @Override
        String info() {
            return I18n.format("retrofuturelushcave.customize.weights.info");
        }
    }

    /** One mod's biomes in the Biome Weights list. */
    final class ModLabelRow extends Row {
        final SettingsModel.Group group;

        ModLabelRow(SettingsModel.Group group) {
            this.group = group;
            this.h = 22;
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            Gui.drawRect(x, y + this.h - 1, x + w, y + this.h, LINE);
            ItemStack icon = groupIcon(this.group);
            if (icon != null) {
                renderStack(icon, x + 2, y + 3, 16);
            } else {
                Gui.drawRect(x + 4, y + 5, x + 16, y + 17, 0xFF000000 | color);
            }
            String name = this.group.langKey != null && I18n.hasKey(this.group.langKey) ? I18n.format(this.group.langKey)
                    : this.group.page.modid;
            fontRenderer.drawString(trim(name, w - 24), x + 22, y + 7, TEXT);
        }
    }

    /** One biome's weight: a slider along the page's stops and a reset to its default. */
    final class WeightRow extends Row {
        final SettingsModel.Entry entry;
        final double fallback;
        final Slider slider;
        final GuiButton resetButton = new GuiButton(-1, 0, 0, 20, 20, "↺");

        WeightRow(SettingsModel.Entry e) {
            this.entry = e;
            BiomeWeights.Registered r = BiomeWeightsPage.biome(e);
            this.fallback = r != null ? r.defaultWeight : 1.0D;
            this.h = 24;
            this.slider = new Slider(0, BiomeWeightsPage.STOPS.length - 1, 1) {
                @Override
                int value() {
                    return nearestStop(weight(WeightRow.this.entry));
                }

                @Override
                int mark() {
                    return nearestStop(WeightRow.this.fallback);
                }

                @Override
                void set(int v) {
                    stageWeight(WeightRow.this.entry, BiomeWeightsPage.STOPS[v]);
                }

                @Override
                String label(int v) {
                    return weightLabel(BiomeWeightsPage.STOPS[v]);
                }

                @Override
                String text() {
                    return weightLabel(weight(WeightRow.this.entry));
                }
            };
        }

        private boolean changed() {
            return weightStaged.containsKey(this.entry) || Math.abs(weight(this.entry) - this.fallback) > 1.0E-9D;
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            if (hover) {
                Gui.drawRect(x, y + 1, x + w, y + this.h - 1, ROW_HOVER);
            }
            int sw = Math.min(140, w / 2 - 10);
            int sx = x + w - sw - 26;
            this.slider.draw(sx, y + 2, sw, mouseX, mouseY, partialTicks);
            this.resetButton.x = x + w - 22;
            this.resetButton.y = y + 2;
            this.resetButton.enabled = changed();
            this.resetButton.drawButton(mc, mouseX, mouseY, partialTicks);
            String key = this.entry.langKey();
            String name = key != null && I18n.hasKey(key) ? I18n.format(key) : this.entry.name;
            int nameW = sx - x - 14;
            String shown = trim(name, nameW);
            fontRenderer.drawString(shown, x + 8, y + 3, TEXT);
            if (changed()) {
                fontRenderer.drawString("*", x + 9 + fontRenderer.getStringWidth(shown), y + 3, CHANGED);
            }
            String subKey = key == null ? null : key + ".short";
            if (subKey != null && I18n.hasKey(subKey)) {
                fontRenderer.drawString(trim(I18n.format(subKey), nameW), x + 8, y + 13, MUTED);
            }
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (this.slider.inside(mouseX, mouseY)) {
                dragging = this.slider;
                this.slider.setFrom(mouseX);
            } else if (this.resetButton.enabled && this.resetButton.mousePressed(mc, mouseX, mouseY)) {
                playClick();
                stageWeight(this.entry, this.fallback);
            }
        }

        @Override
        String info() {
            String key = this.entry.langKey();
            String tip = key == null ? null : key + ".tooltip";
            if (tip != null && I18n.hasKey(tip)) {
                return I18n.format(tip);
            }
            String shortKey = key == null ? null : key + ".short";
            return shortKey != null && I18n.hasKey(shortKey) ? I18n.format(shortKey) : "";
        }
    }
}
