package com.canoestudio.retrofuturecore.settings.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.settings.RetroFutureSettings;
import com.canoestudio.retrofuturecore.settings.BiomeWeightsPage;
import com.canoestudio.retrofuturecore.settings.Family;
import com.canoestudio.retrofuturecore.settings.LookFeelPage;
import com.canoestudio.retrofuturecore.settings.SettingsModel;
import com.canoestudio.retrofuturecore.settings.SettingsModel.Entry;
import com.canoestudio.retrofuturecore.settings.SettingsModel.Group;
import com.canoestudio.retrofuturecore.settings.SettingsModel.Page;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Core's settings screen. Every installed backport on the left (and the ones not installed, dimmed); the chosen
 * one's features on the right, each an on/off row that opens to its settings. Search covers every mod. Changes
 * wait until Done (or Esc, as vanilla's options screens save on Esc); Undo Changes drops them.
 */
@SideOnly(Side.CLIENT)
public class SettingsScreen extends GuiScreen {

    enum View {
        FEATURES, ALL, CHANGED
    }

    private static final int ID_RESET_PAGE = 1;
    private static final int ID_UNDO = 2;
    private static final int ID_DONE = 3;
    private static final int ID_VIEW = 10;
    private static final int ID_GET = 20;
    private static final long SERVER_TIMEOUT_MS = 3000L;

    private final GuiScreen parent;
    private final List<String> side = new ArrayList<String>();
    private String selected;
    private View view = View.FEATURES;
    /** The Biome Weights page's tab; null for its first. */
    private com.canoestudio.retrofuturecore.worldgen.BiomeWeights.Dimension biomeTab;
    final Map<Entry, String[]> staged = new LinkedHashMap<Entry, String[]>();
    private final Set<Group> expanded = new HashSet<Group>();
    private final List<Row> rows = new ArrayList<Row>();

    private GuiTextField search;
    private String query = "";
    private int scroll;
    /** Opened for the Biome Weights section: scroll to it once the rows are built. */
    private boolean scrollToBiomes;
    private int contentHeight;
    private boolean draggingBar;
    private SliderControl dragging;
    private FieldControl focused;
    private long askedAt;

    /** The tab strip's rectangles: {x0, y0, x1, y1, index into side}. */
    private final List<int[]> tabRects = new ArrayList<int[]>();
    private int barY;
    private int mainX;
    private int mainW;
    private int top;
    private int bottom;
    private int headerH;
    private int listTop;
    private int listBottom;
    private int infoY;
    private GuiButton done;
    private GuiButton resetPage;
    private GuiButton getIt;
    private final GuiButton[] chips = new GuiButton[3];

    private List<String> hoverLines = new ArrayList<String>();
    private int hoverColor = SettingsStyle.MUTED;
    private String hoverFull = "";

    public SettingsScreen(GuiScreen parent, String modid) {
        this.parent = parent;
        for (Family.Member m : Family.MEMBERS) {
            this.side.add(m.modid);
        }
        for (String id : RetroFutureSettings.modids()) {
            if (!this.side.contains(id) && !BiomeWeightsPage.ID.equals(id)) {
                this.side.add(id);
            }
        }
        // Biome Weights is a section of the Family page (LookFeelPage.familyPage), not a page of its own: asking
        // for it opens the Family page scrolled to that section.
        if (BiomeWeightsPage.ID.equals(modid)) {
            this.scrollToBiomes = true;
            modid = RetroFutureCore.MOD_ID;
        }
        this.selected = this.side.contains(modid) ? modid : RetroFutureCore.MOD_ID;
    }

    // --- values ------------------------------------------------------------------------------------------------

    boolean serverControlled(Entry e) {
        return e.side == SettingsModel.Side.SERVER && SettingsClient.remote();
    }

    /** @return the value before this screen's changes: the server's for a server setting on a server */
    String[] base(Entry e) {
        if (serverControlled(e)) {
            Map<String, String[]> sv = SettingsClient.serverValues();
            if (sv != null && sv.containsKey(e.id)) {
                return sv.get(e.id);
            }
        }
        return e.get();
    }

    String[] value(Entry e) {
        String[] v = this.staged.get(e);
        return v != null ? v : base(e);
    }

    void stage(Entry e, String[] v) {
        if (SettingsModel.same(v, base(e))) {
            this.staged.remove(e);
        } else {
            this.staged.put(e, v);
        }
    }

    /** @return null if this setting can be changed here, else why not, as a lang key */
    String lockReason(Entry e) {
        if (serverControlled(e)) {
            Map<String, String[]> sv = SettingsClient.serverValues();
            if (sv == null) {
                return SettingsClient.waitingForServer() && !timedOut() ? "retrofuturecore.settings.server.waiting" : "retrofuturecore.settings.server.none";
            }
            if (!sv.containsKey(e.id)) {
                return "retrofuturecore.settings.server.missing";
            }
            return SettingsClient.serverCanEdit() ? null : "retrofuturecore.settings.server.opsOnly";
        }
        if (e.worldRestart && this.mc.world != null) {
            return "retrofuturecore.settings.leaveWorld";
        }
        return null;
    }

    private boolean timedOut() {
        return System.currentTimeMillis() - this.askedAt > SERVER_TIMEOUT_MS;
    }

    void serverAnswered() {
        rebuild();
    }

    private Page page() {
        // The Family page holds the Look & Feel sections too.
        return RetroFutureCore.MOD_ID.equals(this.selected) ? LookFeelPage.familyPage() : RetroFutureSettings.page(this.selected);
    }

    /** @return the Look &amp; Feel page's master switch, as this screen shows it (with its staged change), or true */
    boolean newerLookOn() {
        Page look = LookFeelPage.page();
        if (look.groups.isEmpty() || look.groups.get(0).toggle == null) {
            return true;
        }
        return "true".equals(value(look.groups.get(0).toggle)[0]);
    }

    /** @return true for a look setting the master switch turns off for now (its own choice is kept) */
    boolean offByMaster(Entry e) {
        // Single features' ON and OFF work whatever the master switch.
        return e.lookSection != null && !LookFeelPage.isMaster(e) && !"".equals(e.lookSection) && !"features".equals(e.lookSection)
                && !newerLookOn();
    }

    private int pageColor(String modid) {
        Family.Member m = Family.get(modid);
        return m != null ? m.color : SettingsStyle.CORE;
    }

    // --- layout -----------------------------------------------------------------------------------------------

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        SettingsClient.open = this;
        // The window: a title bar across the top, a tab strip of the modules under it (wrapping onto a second row on a
        // narrow screen), one wide page panel with the list and the info strip sunk into it as wells, and a bottom
        // bar that holds the search box on the left and the buttons on the right.
        this.tabRects.clear();
        int tabX = 6;
        int tabY = 26;
        int maxX = this.width - 6;
        for (int i = 0; i < this.side.size(); i++) {
            String label = tabLabel(this.side.get(i));
            int w = 6 + 14 + (label.isEmpty() ? 0 : 3 + this.fontRenderer.getStringWidth(label)) + 6;
            if (tabX + w > maxX && tabX > 6) {
                tabX = 6;
                tabY += 24;
            }
            this.tabRects.add(new int[] {tabX, tabY, tabX + w, tabY + 22, i});
            tabX += w + 2;
        }
        this.top = tabY + 26;
        this.barY = this.height - 30;
        this.bottom = this.barY - 2;
        this.mainX = 6;
        this.mainW = this.width - 12;
        this.infoY = this.bottom - 24;
        this.headerH = this.mainW >= 290 ? 26 : 48;
        this.listTop = this.top + this.headerH;
        this.listBottom = this.infoY - 2;

        this.buttonList.clear();
        int bw = this.width >= 420 ? 60 : 50;
        int bx = this.width - 10 - bw;
        int by = this.barY + 2;
        this.done = new GuiButton(ID_DONE, bx, by, bw, 20, "");
        this.buttonList.add(this.done);
        this.buttonList.add(new GuiButton(ID_UNDO, bx - bw - 4, by, bw, 20, I18n.format("retrofuturecore.settings.undo")));
        this.resetPage = new GuiButton(ID_RESET_PAGE, bx - 2 * (bw + 4), by, bw, 20, I18n.format("retrofuturecore.settings.resetPage"));
        this.buttonList.add(this.resetPage);
        int sw = MathHelper.clamp(this.resetPage.x - 18, 60, 140);
        String text = this.search == null ? "" : this.search.getText();
        this.search = new GuiTextField(0, this.fontRenderer, 10, this.barY + 4, sw, 16);
        this.search.setMaxStringLength(64);
        this.search.setText(text);

        // The view chips sit at the right of the page header, or under its title on a narrow screen.
        int cw = this.mainW >= 320 ? 54 : 46;
        int cx = this.headerH == 26 ? this.mainX + this.mainW - 6 - 3 * cw - 4 : this.mainX + 6;
        int cy = this.headerH == 26 ? this.top + 3 : this.top + 25;
        String[] views = {"retrofuturecore.settings.view.features", "retrofuturecore.settings.view.all", "retrofuturecore.settings.view.changed"};
        for (int i = 0; i < 3; i++) {
            this.chips[i] = new GuiButton(ID_VIEW + i, cx + i * (cw + 2), cy, cw, 20, I18n.format(views[i]));
            this.buttonList.add(this.chips[i]);
        }
        this.getIt = new GuiButton(ID_GET, this.mainX + this.mainW / 2 - 75, this.top + 110, 150, 20, I18n.format("retrofuturecore.settings.getIt"));
        this.buttonList.add(this.getIt);

        if (SettingsClient.remote() && SettingsClient.serverValues() == null && !SettingsClient.waitingForServer()) {
            this.askedAt = System.currentTimeMillis();
            SettingsClient.askServer();
        } else if (this.askedAt == 0L) {
            this.askedAt = System.currentTimeMillis();
        }
        rebuild();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (SettingsClient.open == this) {
            SettingsClient.open = null;
        }
    }

    private void updateButtons() {
        boolean installed = page() != null;
        boolean searching = !this.query.isEmpty();
        String[] views = {"retrofuturecore.settings.view.features", "retrofuturecore.settings.view.all", "retrofuturecore.settings.view.changed"};
        List<com.canoestudio.retrofuturecore.worldgen.BiomeWeights.Dimension> tabs = biomeTabs();
        for (int i = 0; i < 3; i++) {
            if (tabs != null) {
                // The Biome Weights page: the chips are its dimension tabs.
                this.chips[i].visible = !searching && i < tabs.size();
                this.chips[i].enabled = i < tabs.size() && tabs.get(i) != biomeTab();
                this.chips[i].displayString = i < tabs.size() ? I18n.format(tabs.get(i).langKey()) : "";
                continue;
            }
            this.chips[i].displayString = I18n.format(views[i]);
            this.chips[i].visible = installed && !searching;
            this.chips[i].enabled = this.view.ordinal() != i;
        }
        this.getIt.visible = !installed && !searching && Family.get(this.selected) != null;
        this.resetPage.visible = installed || searching;
        this.done.displayString = this.staged.isEmpty() ? I18n.format("gui.done")
                : I18n.format("retrofuturecore.settings.doneCount", this.staged.size());
    }

    /** @return the Biome Weights page's tabs while it is shown, else null */
    private List<com.canoestudio.retrofuturecore.worldgen.BiomeWeights.Dimension> biomeTabs() {
        Page page = page();
        return page != null && BiomeWeightsPage.ID.equals(page.modid) && this.query.isEmpty() ? BiomeWeightsPage.dimensions(page) : null;
    }

    /** @return the Biome Weights tab shown */
    com.canoestudio.retrofuturecore.worldgen.BiomeWeights.Dimension biomeTab() {
        List<com.canoestudio.retrofuturecore.worldgen.BiomeWeights.Dimension> tabs = biomeTabs();
        if (tabs == null || tabs.isEmpty()) {
            return this.biomeTab;
        }
        return this.biomeTab != null && tabs.contains(this.biomeTab) ? this.biomeTab : tabs.get(0);
    }

    /** Shows a Biome Weights tab (the settings shots use it). */
    public void showBiomeTab(com.canoestudio.retrofuturecore.worldgen.BiomeWeights.Dimension d) {
        this.biomeTab = d;
        this.scroll = 0;
        rebuild();
    }

    // --- rows -------------------------------------------------------------------------------------------------

    void rebuild() {
        this.rows.clear();
        this.focused = null;
        if (!this.query.isEmpty()) {
            buildSearch();
        } else {
            Page page = page();
            if (page != null) {
                buildPage(page);
            }
        }
        int y = 0;
        for (Row r : this.rows) {
            r.y = y;
            y += r.h;
        }
        this.contentHeight = y;
        if (this.scrollToBiomes) {
            this.scrollToBiomes = false;
            for (Row r : this.rows) {
                if (r instanceof GroupRow && BiomeWeightsPage.ID.equals(((GroupRow) r).g.page.modid)) {
                    this.scroll = Math.max(0, r.y - 2 * 16);
                    break;
                }
            }
        }
        clampScroll();
        updateButtons();
    }

    private void buildPage(Page page) {
        // Newer releases: every outdated family mod on the Family page, a mod's own on its page.
        for (Family.Member m : com.canoestudio.retrofuturecore.settings.Updates.outdated()) {
            if (RetroFutureCore.MOD_ID.equals(page.modid) || m.modid.equals(page.modid)) {
                this.rows.add(new UpdateRow(m));
            }
        }
        if (SettingsClient.remote() && hasServerEntries(page)) {
            if (SettingsClient.serverValues() == null) {
                this.rows.add(new MessageRow(I18n.format(SettingsClient.waitingForServer() && !timedOut()
                        ? "retrofuturecore.settings.server.waiting" : "retrofuturecore.settings.server.none"), SettingsStyle.RESTART));
            } else if (!SettingsClient.serverCanEdit()) {
                this.rows.add(new MessageRow(I18n.format("retrofuturecore.settings.server.opsOnly"), SettingsStyle.MUTED));
            } else {
                this.rows.add(new MessageRow(I18n.format("retrofuturecore.settings.server.op"), SettingsStyle.SERVER));
            }
        }
        boolean biomes = BiomeWeightsPage.ID.equals(page.modid);
        if (biomes) {
            this.rows.add(new MessageRow(I18n.format("retrofuturecore.settings.biomes.note"), SettingsStyle.MUTED));
        }
        if (this.view == View.CHANGED && !biomes) {
            int before = this.rows.size();
            for (Entry e : page.entries) {
                if (!e.isDefault(value(e)) || this.staged.containsKey(e)) {
                    this.rows.add(new EntryRow(e, 0, SettingsStyle.name(e.group)));
                }
            }
            if (this.rows.size() == before) {
                this.rows.add(new MessageRow(I18n.format("retrofuturecore.settings.allDefault"), SettingsStyle.MUTED));
            }
            return;
        }
        com.canoestudio.retrofuturecore.worldgen.BiomeWeights.Dimension biomeHeading = null;
        for (Group g : page.groups) {
            if (g.toggle == null && g.entries.isEmpty()) {
                continue;
            }
            if (biomes && BiomeWeightsPage.dimension(g) != biomeTab()) {
                continue;
            }
            boolean biomeGroup = BiomeWeightsPage.ID.equals(g.page.modid);
            // On the Family page: a heading for each dimension's biome weights, the note under the first.
            if (biomeGroup && !biomes && BiomeWeightsPage.dimension(g) != biomeHeading) {
                boolean first = biomeHeading == null;
                if (first) {
                    this.rows.add(new MessageRow("", SettingsStyle.MUTED));
                }
                biomeHeading = BiomeWeightsPage.dimension(g);
                this.rows.add(new MessageRow(I18n.format("retrofuturecore.settings.biomes.heading",
                        I18n.format(biomeHeading.langKey())), SettingsStyle.CORE));
                if (first) {
                    this.rows.add(new MessageRow(I18n.format("retrofuturecore.settings.biomes.note"), SettingsStyle.MUTED));
                }
            }
            this.rows.add(new GroupRow(g, null));
            // Biome weights are all sliders: every mod's open.
            if (this.view == View.ALL || biomes || biomeGroup || this.expanded.contains(g)) {
                for (Entry e : g.entries) {
                    this.rows.add(new EntryRow(e, 14, null));
                }
            }
        }
    }

    private static boolean hasServerEntries(Page page) {
        for (Entry e : page.entries) {
            if (e.side == SettingsModel.Side.SERVER) {
                return true;
            }
        }
        return false;
    }

    private void buildSearch() {
        String q = this.query.toLowerCase(Locale.ROOT);
        int found = 0;
        for (Page page : SettingsModel.pages()) {
            String mod = SettingsClient.modName(page.modid);
            for (Group g : page.groups) {
                String gName = SettingsStyle.name(g);
                if (g.toggle != null && matches(q, gName, SettingsStyle.description(g), g.path)) {
                    this.rows.add(new GroupRow(g, mod));
                    found++;
                }
                for (Entry e : g.entries) {
                    if (matches(q, SettingsStyle.name(e), SettingsStyle.description(e), e.id)) {
                        this.rows.add(new EntryRow(e, 0, mod + " › " + gName));
                        found++;
                    }
                }
                if (found >= 300) {
                    return;
                }
            }
        }
        if (found == 0) {
            this.rows.add(new MessageRow(I18n.format("retrofuturecore.settings.noMatch", this.query), SettingsStyle.MUTED));
        }
    }

    private static boolean matches(String q, String... texts) {
        for (String t : texts) {
            if (t != null && t.toLowerCase(Locale.ROOT).contains(q)) {
                return true;
            }
        }
        return false;
    }

    private void clampScroll() {
        int max = Math.max(0, this.contentHeight - (this.listBottom - this.listTop));
        this.scroll = MathHelper.clamp(this.scroll, 0, max);
    }

    // --- drawing ----------------------------------------------------------------------------------------------

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        this.hoverLines = new ArrayList<String>();
        this.hoverFull = "";
        this.hoverColor = SettingsStyle.MUTED;

        // The window: a title bar across the top, the tab strip under it, the page in one wide panel with its list
        // and info strip sunk into it as wells, and the bottom bar with the search box and the buttons.
        Family.Member core = Family.get(RetroFutureCore.MOD_ID);
        SettingsStyle.panel(6, 4, this.width - 6, 22);
        SettingsStyle.blockIcon(this.mc, core, 10, 5, 16, 1.0F);
        this.fontRenderer.drawStringWithShadow(I18n.format("retrofuturecore.settings.title"), 30, 9, SettingsStyle.CORE);
        drawTabs(mouseX, mouseY);

        SettingsStyle.panel(this.mainX, this.top, this.mainX + this.mainW, this.bottom);
        SettingsStyle.well(this.mainX + 2, this.listTop, this.mainX + this.mainW - 2, this.listBottom);
        SettingsStyle.well(this.mainX + 2, this.infoY - 2, this.mainX + this.mainW - 2, this.bottom - 2);
        SettingsStyle.panel(6, this.barY, this.width - 6, this.barY + 24);
        // The search box sits in the bottom bar, so it is drawn after the bar's panel (it is solid, not translucent).
        this.search.drawTextBox();
        if (this.search.getText().isEmpty() && !this.search.isFocused()) {
            this.fontRenderer.drawString(I18n.format("retrofuturecore.settings.search"), this.search.x + 4, this.search.y + 4, SettingsStyle.DIM);
        }
        drawHeader();
        drawList(mouseX, mouseY, partialTicks);
        drawInfo();
        drawFooter();

        super.drawScreen(mouseX, mouseY, partialTicks);

        if (isShiftKeyDown() && !this.hoverFull.isEmpty()) {
            drawInfoTooltip(mouseX, mouseY);
        }
    }

    /**
     * Draws the whole description under the cursor in a box of its own. Forge's {@code drawHoveringText} fires
     * {@code ItemTooltipEvent} for an empty stack, which some mods crash on while no world is loaded, so this screen
     * draws its own tooltip instead.
     */
    private void drawInfoTooltip(int mouseX, int mouseY) {
        List<String> lines = this.fontRenderer.listFormattedStringToWidth(this.hoverFull, Math.min(320, this.width - 40));
        int w = 0;
        for (String line : lines) {
            w = Math.max(w, this.fontRenderer.getStringWidth(line));
        }
        int h = Math.max(10, lines.size() * 10);
        int x = mouseX + 10;
        int y = mouseY - 4;
        if (x + w + 8 > this.width) {
            x = mouseX - w - 12;
        }
        if (y + h + 8 > this.height) {
            y = this.height - h - 8;
        }
        x = Math.max(4, x);
        y = Math.max(4, y);
        Gui.drawRect(x - 4, y - 4, x + w + 4, y + h + 4, 0xFF000000);
        Gui.drawRect(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF141414);
        for (int i = 0; i < lines.size(); i++) {
            this.fontRenderer.drawString(lines.get(i), x, y + i * 10, i == 0 ? this.hoverColor : SettingsStyle.TEXT);
        }
    }

    /** The tab strip: the modules as small tabs along the top, the chosen one pressed in. */
    private void drawTabs(int mouseX, int mouseY) {
        for (int[] r : this.tabRects) {
            String id = this.side.get(r[4]);
            boolean installed = RetroFutureSettings.page(id) != null;
            boolean sel = id.equals(this.selected) && this.query.isEmpty();
            boolean hover = mouseX >= r[0] && mouseX < r[2] && mouseY >= r[1] && mouseY < r[3];
            if (sel) {
                SettingsStyle.well(r[0], r[1], r[2], r[3]);
            } else {
                SettingsStyle.panel(r[0], r[1], r[2], r[3]);
                if (hover) {
                    Gui.drawRect(r[0] + 2, r[1] + 2, r[2] - 2, r[3] - 2, SettingsStyle.ROW_HOVER);
                }
            }
            Family.Member m = Family.get(id);
            int ix = r[0] + 6;
            int iy = r[1] + 4;
            if (m != null) {
                SettingsStyle.blockIcon(this.mc, m, ix, iy, 14, installed ? 1.0F : 0.35F);
            } else if (LookFeelPage.ID.equals(id)) {
                SettingsStyle.blockIcon(this.mc, "minecraft:quartz_block", ix - 1, iy - 1, 16, 1.0F);
            } else if (BiomeWeightsPage.ID.equals(id)) {
                SettingsStyle.blockIcon(this.mc, "minecraft:grass", ix - 1, iy - 1, 16, 1.0F);
            }
            String label = tabLabel(id);
            if (!label.isEmpty()) {
                this.fontRenderer.drawString(label, ix + 17, r[1] + 7, sel ? 0xFFFFFF : installed ? SettingsStyle.MUTED : SettingsStyle.DIM);
            }
        }
    }

    /** The short label on a module's tab: its version number, or the short name of a page that has none. */
    private static String tabLabel(String id) {
        Family.Member m = Family.get(id);
        if (m != null) {
            return m.version;
        }
        if (LookFeelPage.ID.equals(id)) {
            return I18n.format("retrofuturecore.settings.tab.look");
        }
        if (BiomeWeightsPage.ID.equals(id)) {
            return I18n.format("retrofuturecore.settings.tab.biomes");
        }
        return SettingsClient.modName(id);
    }

    private static String modVersion(String modid) {
        ModContainer mc = Loader.instance().getIndexedModList().get(modid);
        return mc != null ? mc.getVersion() : "";
    }

    private void drawHeader() {
        if (!this.query.isEmpty()) {
            this.fontRenderer.drawString(I18n.format("retrofuturecore.settings.searchTitle"), this.mainX + 8, this.top + 5, SettingsStyle.TEXT);
            this.fontRenderer.drawString(I18n.format("retrofuturecore.settings.searchSub"), this.mainX + 8, this.top + 15, SettingsStyle.MUTED);
            Gui.drawRect(this.mainX + 2, this.listTop - 1, this.mainX + this.mainW - 2, this.listTop, SettingsStyle.LINE);
            return;
        }
        Family.Member m = Family.get(this.selected);
        int tx = this.mainX + 8;
        if (m != null) {
            SettingsStyle.blockIcon(this.mc, m, this.mainX + 6, this.top + 4, 20, page() != null ? 1.0F : 0.5F);
            tx = this.mainX + 30;
        }
        int nameW = (this.headerH == 26 ? this.chips[0].x - 6 : this.mainX + this.mainW - 8) - tx;
        this.fontRenderer.drawString(SettingsStyle.trim(this.fontRenderer, SettingsClient.modName(this.selected), nameW), tx, this.top + 5, SettingsStyle.TEXT);
        String sub = LookFeelPage.ID.equals(this.selected) ? I18n.format("retrofuturecore.settings.look.sub")
                : BiomeWeightsPage.ID.equals(this.selected) ? I18n.format("retrofuturecore.settings.biomes.sub")
                : (m != null && !m.version.isEmpty() ? m.version + "  " : "") + modVersion(this.selected);
        this.fontRenderer.drawString(SettingsStyle.trim(this.fontRenderer, sub, nameW), tx, this.top + 15, SettingsStyle.MUTED);
        Gui.drawRect(this.mainX + 2, this.listTop - 1, this.mainX + this.mainW - 2, this.listTop, 0xFF000000 | pageColor(this.selected));
    }

    private void drawList(int mouseX, int mouseY, float partialTicks) {
        if (this.query.isEmpty() && page() == null) {
            drawNotInstalled();
            return;
        }
        int x = this.mainX + 5;
        int w = this.mainW - 14;
        ScaledResolution sr = new ScaledResolution(this.mc);
        int f = sr.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((this.mainX + 4) * f, this.mc.displayHeight - (this.listBottom - 2) * f, (this.mainW - 8) * f,
                (this.listBottom - this.listTop - 4) * f);
        boolean inList = mouseX >= this.mainX && mouseX < this.mainX + this.mainW && mouseY >= this.listTop && mouseY < this.listBottom;
        for (Row r : this.rows) {
            int ry = this.listTop + 2 + r.y - this.scroll;
            if (ry + r.h < this.listTop || ry > this.listBottom) {
                continue;
            }
            boolean hover = inList && mouseY >= ry && mouseY < ry + r.h && mouseX < x + w;
            if (hover) {
                r.hover(); // before drawing, so a control under the mouse (Reset) can say what it does instead
            }
            r.draw(x, ry, w, mouseX, mouseY, hover, partialTicks);
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);

        int view = this.listBottom - this.listTop - 4;
        if (this.contentHeight > view) {
            int bx = this.mainX + this.mainW - 8;
            int wy = this.listTop + 2;
            Gui.drawRect(bx, wy, bx + 3, wy + view, 0xFF101010);
            int th = Math.max(16, view * view / this.contentHeight);
            int ty = wy + (view - th) * this.scroll / Math.max(1, this.contentHeight - view);
            Gui.drawRect(bx, ty, bx + 3, ty + th, 0xFF9A9A9A);
        }
    }

    private void drawNotInstalled() {
        Family.Member m = Family.get(this.selected);
        if (m == null) {
            return;
        }
        int cx = this.mainX + this.mainW / 2;
        SettingsStyle.blockIcon(this.mc, m, cx - 24, this.listTop + 10, 48, 1.0F);
        drawCenteredString(this.fontRenderer, I18n.format("retrofuturecore.settings.notInstalled"), cx, this.listTop + 64, SettingsStyle.MUTED);
        List<String> about = this.fontRenderer.listFormattedStringToWidth(I18n.format(m.aboutKey()), this.mainW - 24);
        int y = this.listTop + 78;
        for (String line : about) {
            drawCenteredString(this.fontRenderer, line, cx, y, SettingsStyle.TEXT);
            y += 10;
        }
        this.getIt.y = Math.min(y + 6, this.listBottom - 22);
    }

    private void drawInfo() {
        int y = this.infoY + 1;
        if (this.hoverLines.isEmpty() && (page() != null || !this.query.isEmpty())) {
            List<String> hint = this.fontRenderer.listFormattedStringToWidth(I18n.format("retrofuturecore.settings.hint"), this.mainW - 12);
            for (int i = 0; i < Math.min(2, hint.size()); i++) {
                this.fontRenderer.drawString(hint.get(i), this.mainX + 6, y + i * 10, SettingsStyle.DIM);
            }
            return;
        }
        for (int i = 0; i < Math.min(2, this.hoverLines.size()); i++) {
            String line = this.hoverLines.get(i);
            if (i == 1 && this.hoverLines.size() > 2) {
                line = SettingsStyle.trim(this.fontRenderer, line + " ...", this.mainW - 12 - this.fontRenderer.getStringWidth(I18n.format("retrofuturecore.settings.shiftMore")))
                        + " " + I18n.format("retrofuturecore.settings.shiftMore");
            }
            this.fontRenderer.drawString(line, this.mainX + 6, y, i == 0 ? this.hoverColor : SettingsStyle.MUTED);
            y += 10;
        }
    }

    private void drawFooter() {
        int n = SettingsClient.waitingForRestart();
        if (n > 0) {
            String text = I18n.format(n == 1 ? "retrofuturecore.settings.restart.one" : "retrofuturecore.settings.restart.many", n);
            String line = SettingsStyle.trim(this.fontRenderer, text, Math.max(40, this.width - 10 - 30 - 100));
            this.fontRenderer.drawString(line, this.width - 10 - this.fontRenderer.getStringWidth(line), 9, SettingsStyle.RESTART);
        }
    }

    /** Sets what the info line shows: the first two lines of {@code text}, and the whole of it with Shift. */
    void info(String text, int color) {
        this.hoverFull = text;
        this.hoverColor = color;
        this.hoverLines = this.fontRenderer.listFormattedStringToWidth(text, this.mainW - 12);
    }

    // --- input ------------------------------------------------------------------------------------------------

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == ID_DONE) {
            finish();
        } else if (button.id == ID_UNDO) {
            this.staged.clear();
            rebuild();
        } else if (button.id == ID_RESET_PAGE) {
            List<Entry> entries = new ArrayList<Entry>();
            // The Biome Weights page resets the tab shown, as the rows show it.
            if (this.query.isEmpty() && page() != null && biomeTabs() == null) {
                entries.addAll(page().entries);
            } else {
                for (Row r : this.rows) {
                    if (r instanceof EntryRow) {
                        entries.add(((EntryRow) r).e);
                    }
                }
            }
            for (Entry e : entries) {
                if (lockReason(e) == null && !e.isDefault(value(e))) {
                    stage(e, e.defaults());
                }
            }
            rebuild();
        } else if (button.id >= ID_VIEW && button.id < ID_VIEW + 3 && biomeTabs() != null) {
            this.biomeTab = biomeTabs().get(button.id - ID_VIEW);
            this.scroll = 0;
            rebuild();
        } else if (button.id >= ID_VIEW && button.id < ID_VIEW + 3) {
            this.view = View.values()[button.id - ID_VIEW];
            this.scroll = 0;
            rebuild();
        } else if (button.id == ID_GET) {
            Family.Member m = Family.get(this.selected);
            if (m != null) {
                com.canoestudio.retrofuturecore.presentation.client.MenuScreens.confirmLink(this, m.curseForgeUrl());
            }
        }
    }

    private void finish() {
        Map<Entry, String[]> changes = new LinkedHashMap<Entry, String[]>();
        for (Map.Entry<Entry, String[]> c : this.staged.entrySet()) {
            if (lockReason(c.getKey()) == null && c.getKey().check(c.getValue()) == null) {
                changes.put(c.getKey(), c.getValue());
            }
        }
        this.staged.clear();
        if (!changes.isEmpty()) {
            SettingsClient.apply(changes);
        }
        this.mc.displayGuiScreen(this.parent);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        this.search.mouseClicked(mouseX, mouseY, mouseButton);
        if (this.search.isFocused() && this.focused != null) {
            this.focused.field.setFocused(false);
            this.focused = null;
        }
        if (mouseButton != 0) {
            return;
        }
        // The tab strip.
        for (int[] r : this.tabRects) {
            if (mouseX >= r[0] && mouseX < r[2] && mouseY >= r[1] && mouseY < r[3]) {
                this.selected = this.side.get(r[4]);
                this.search.setText("");
                this.query = "";
                this.view = View.FEATURES;
                this.scroll = 0;
                rebuild();
                playClick();
                return;
            }
        }
        // The scroll bar.
        int bx = this.mainX + this.mainW - 8;
        if (mouseX >= bx && mouseX < bx + 3 && mouseY >= this.listTop + 2 && mouseY < this.listBottom - 2
                && this.contentHeight > this.listBottom - this.listTop - 4) {
            this.draggingBar = true;
            dragBar(mouseY);
            return;
        }
        if (mouseY < this.listTop || mouseY >= this.listBottom || mouseX < this.mainX || mouseX >= bx) {
            return;
        }
        FieldControl before = this.focused;
        this.focused = null;
        for (Row r : new ArrayList<Row>(this.rows)) {
            int ry = this.listTop + 2 + r.y - this.scroll;
            for (Control c : r.controls) {
                if (c instanceof FieldControl) {
                    FieldControl fc = (FieldControl) c;
                    fc.field.mouseClicked(mouseX, mouseY, mouseButton);
                    if (fc.field.isFocused()) {
                        this.focused = fc;
                        this.search.setFocused(false);
                    }
                }
            }
            if (mouseY >= ry && mouseY < ry + r.h) {
                if (r.click(mouseX, mouseY)) {
                    return;
                }
            }
        }
        if (before != null && before != this.focused) {
            before.field.setFocused(false);
        }
    }

    private void dragBar(int mouseY) {
        int view = this.listBottom - this.listTop - 4;
        this.scroll = (mouseY - this.listTop - 2) * (this.contentHeight - view) / Math.max(1, view);
        clampScroll();
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (this.draggingBar) {
            dragBar(mouseY);
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        this.draggingBar = false;
        if (this.dragging != null) {
            this.dragging.button.mouseReleased(mouseX, mouseY);
            this.dragging = null;
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            this.scroll -= Integer.signum(wheel) * 22;
            clampScroll();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            finish();
            return;
        }
        if (keyCode == Keyboard.KEY_F && isCtrlKeyDown()) {
            if (this.focused != null) {
                this.focused.field.setFocused(false);
                this.focused = null;
            }
            this.search.setFocused(true);
            return;
        }
        if (this.search.isFocused()) {
            this.search.textboxKeyTyped(typedChar, keyCode);
            String q = this.search.getText().trim();
            if (!q.equals(this.query)) {
                this.query = q;
                this.scroll = 0;
                rebuild();
                this.search.setFocused(true);
            }
            return;
        }
        if (this.focused != null) {
            this.focused.key(typedChar, keyCode);
        }
    }

    @Override
    public void updateScreen() {
        this.search.updateCursorCounter();
        if (this.focused != null) {
            this.focused.field.updateCursorCounter();
        }
        // The server's silence becomes "this server does not share its settings".
        if (SettingsClient.remote() && SettingsClient.serverValues() == null && timedOut() && !this.rows.isEmpty()
                && this.rows.get(0) instanceof MessageRow && ((MessageRow) this.rows.get(0)).waiting) {
            rebuild();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }

    void playClick() {
        this.mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(
                net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Back from the list editor with a new value (null when cancelled). */
    void listEdited(Entry e, String[] value) {
        if (value != null) {
            stage(e, value);
        }
        this.mc.displayGuiScreen(this);
    }

    // =========================================================================================================
    // Rows
    // =========================================================================================================

    abstract class Row {
        int y;
        int h;
        final List<Control> controls = new ArrayList<Control>();

        abstract void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks);

        /** @return whether the click was used */
        boolean click(int mouseX, int mouseY) {
            for (Control c : this.controls) {
                if (c.visible && c.inside(mouseX, mouseY)) {
                    c.click(mouseX, mouseY);
                    return true;
                }
            }
            return false;
        }

        void hover() {
        }

        /** Places the controls at the row's right edge; @return the x where they start */
        int placeControls(int x, int y, int w, int rowH, int mouseX, int mouseY, float partialTicks) {
            int cx = x + w - 2;
            for (Control c : this.controls) {
                if (!c.visible) {
                    continue;
                }
                cx -= c.w;
                c.x = cx;
                c.y = y + (rowH - 20) / 2;
                c.draw(mouseX, mouseY, partialTicks);
                cx -= 2;
            }
            return cx;
        }
    }

    /** A newer release of a family mod: click to open its CurseForge page. */
    final class UpdateRow extends Row {
        final Family.Member member;
        final String text;

        UpdateRow(Family.Member member) {
            this.member = member;
            this.h = 16;
            String newer = com.canoestudio.retrofuturecore.settings.Updates.newer(member.modid);
            this.text = I18n.format("retrofuturecore.settings.update.row", SettingsClient.modName(member.modid), newer, modVersion(member.modid));
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            String t = SettingsStyle.trim(SettingsScreen.this.fontRenderer, this.text, w - 12);
            SettingsScreen.this.fontRenderer.drawString(hover ? "§n" + t : t, x + 6, y + 4, SettingsStyle.CHANGED);
        }

        @Override
        void hover() {
            SettingsScreen.this.hoverLines.add(I18n.format("retrofuturecore.settings.getIt"));
        }

        @Override
        boolean click(int mouseX, int mouseY) {
            com.canoestudio.retrofuturecore.presentation.client.MenuScreens.confirmLink(SettingsScreen.this, this.member.curseForgeUrl());
            return true;
        }
    }

    final class MessageRow extends Row {
        final String text;
        final int color;
        final boolean waiting;

        MessageRow(String text, int color) {
            this.text = text;
            this.color = color;
            this.h = 16;
            this.waiting = text.equals(I18n.format("retrofuturecore.settings.server.waiting"));
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            SettingsScreen.this.fontRenderer.drawString(SettingsStyle.trim(SettingsScreen.this.fontRenderer, this.text, w - 12), x + 6, y + 4, this.color);
        }

        /** A note too long for its row (the Biome Weights note at a large GUI scale) reads whole on the info line. */
        @Override
        void hover() {
            info(this.text, this.color);
        }
    }

    /** Badges for a setting, after its name. */
    private int badges(Entry e, int x, int y, int limit) {
        List<String> texts = new ArrayList<String>();
        List<Integer> colors = new ArrayList<Integer>();
        if (e.restart) {
            texts.add(I18n.format("retrofuturecore.settings.badge.restart"));
            colors.add(SettingsStyle.RESTART);
        }
        if (e.worldRestart) {
            texts.add(I18n.format("retrofuturecore.settings.badge.rejoin"));
            colors.add(SettingsStyle.RESTART);
        }
        if (e.newChunks) {
            texts.add(I18n.format("retrofuturecore.settings.badge.newChunks"));
            colors.add(SettingsStyle.CHUNKS);
        }
        String versions = LookFeelPage.versions(e);
        if (versions != null) {
            texts.add(versions);
            colors.add(SettingsStyle.CORE);
        }
        if (e.side == SettingsModel.Side.CLIENT) {
            texts.add(I18n.format("retrofuturecore.settings.badge.client"));
            colors.add(SettingsStyle.CLIENT);
        } else {
            texts.add(I18n.format("retrofuturecore.settings.badge.server"));
            colors.add(SettingsStyle.SERVER);
        }
        int bx = x;
        for (int i = 0; i < texts.size(); i++) {
            int bw = SettingsStyle.badgeWidth(this.fontRenderer, texts.get(i));
            if (bx + bw > limit) {
                break;
            }
            SettingsStyle.badge(this.fontRenderer, texts.get(i), bx, y - 1, colors.get(i));
            bx += bw + 3;
        }
        return bx;
    }

    /** The info line for a setting. */
    private void infoFor(Entry e, String description) {
        String why = lockReason(e);
        StringBuilder b = new StringBuilder();
        if (why != null) {
            b.append(I18n.format(why)).append(' ');
        } else if (offByMaster(e)) {
            b.append(I18n.format("retrofuturecore.settings.look.offByMaster")).append(' ');
        }
        b.append(description.replace('\n', ' ').trim());
        String changedIn = LookFeelPage.versionList(e);
        if (!changedIn.isEmpty()) {
            b.append(' ').append(I18n.format("retrofuturecore.settings.look.changedIn", changedIn));
        }
        if (e.type != SettingsModel.Type.LIST) {
            b.append(' ').append(I18n.format("retrofuturecore.settings.default", SettingsStyle.value(e, e.defaults())));
            if (e.vanilla != null) {
                b.append(' ').append(I18n.format("retrofuturecore.settings.vanilla",
                        e.type == SettingsModel.Type.ENUM ? SettingsStyle.enumValue(e, e.vanilla) : e.vanilla));
            }
        }
        if (this.staged.containsKey(e) && e.waitsForRestart(value(e))) {
            b.append(' ').append(I18n.format(serverControlled(e) ? "retrofuturecore.settings.afterServerRestart" : "retrofuturecore.settings.afterRestart"));
        }
        info(b.toString(), why != null ? SettingsStyle.RESTART : SettingsStyle.TEXT);
    }

    /** A feature: its on/off switch, and its settings under it. */
    final class GroupRow extends Row {
        final Group g;
        final String crumb;

        GroupRow(Group g, String crumb) {
            this.g = g;
            this.crumb = crumb;
            this.h = 24;
            if (g.toggle != null) {
                this.controls.add(control(g.toggle));
                this.controls.add(new ResetControl(g.toggle));
            }
        }

        private boolean openable() {
            return !this.g.entries.isEmpty() && this.crumb == null && SettingsScreen.this.view == View.FEATURES && !alwaysOpen();
        }

        private boolean alwaysOpen() {
            return BiomeWeightsPage.ID.equals(this.g.page.modid);
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            Gui.drawRect(x, y + 1, x + w, y + this.h - 1, hover ? SettingsStyle.ROW_HOVER : SettingsStyle.ROW);
            int left = placeControls(x, y, w, this.h, mouseX, mouseY, partialTicks);
            if (openable()) {
                boolean open = SettingsScreen.this.expanded.contains(this.g);
                SettingsScreen.this.fontRenderer.drawString(open ? "▾" : "▸", x + 3, y + 8, SettingsStyle.MUTED);
            } else if (!this.g.entries.isEmpty() && SettingsScreen.this.view == View.ALL) {
                SettingsScreen.this.fontRenderer.drawString("▾", x + 3, y + 8, SettingsStyle.DIM);
            }
            ItemStack icon = SettingsStyle.icon(this.g.icon);
            if (icon != null) {
                SettingsStyle.item(SettingsScreen.this.mc, icon, x + 12, y + 4);
            } else {
                SettingsStyle.swatch(x + 12, y + 4, pageColor(this.g.page.modid));
            }
            int tx = x + 32;
            String name = SettingsStyle.name(this.g);
            boolean dirty = false;
            for (Entry e : this.g.all()) {
                dirty |= SettingsScreen.this.staged.containsKey(e);
            }
            if (this.crumb != null) {
                SettingsScreen.this.fontRenderer.drawString(SettingsStyle.trim(SettingsScreen.this.fontRenderer, this.crumb, left - tx - 4), tx, y + 2, SettingsStyle.DIM);
                drawName(name, dirty, tx, y + 12, left);
                return;
            }
            drawName(name, dirty, tx, y + 3, left);
            String desc = SettingsStyle.shortLine(this.g);
            if (this.g.entries.isEmpty() || SettingsScreen.this.view == View.ALL || alwaysOpen() || SettingsScreen.this.expanded.contains(this.g)) {
                SettingsScreen.this.fontRenderer.drawString(SettingsStyle.trim(SettingsScreen.this.fontRenderer, desc, left - tx - 4), tx, y + 13, SettingsStyle.MUTED);
            } else {
                String more = this.g.entries.size() == 1 ? I18n.format("retrofuturecore.settings.more.one")
                        : I18n.format("retrofuturecore.settings.more", this.g.entries.size());
                int mw = SettingsScreen.this.fontRenderer.getStringWidth(more);
                SettingsScreen.this.fontRenderer.drawString(SettingsStyle.trim(SettingsScreen.this.fontRenderer, desc, left - tx - 10 - mw), tx, y + 13, SettingsStyle.MUTED);
                SettingsScreen.this.fontRenderer.drawString(more, left - 4 - mw, y + 13, SettingsStyle.DIM);
            }
        }

        private void drawName(String name, boolean dirty, int tx, int ty, int left) {
            String shown = SettingsStyle.trim(SettingsScreen.this.fontRenderer, name, left - tx - 8);
            SettingsScreen.this.fontRenderer.drawString(shown, tx, ty, SettingsStyle.TEXT);
            int end = tx + SettingsScreen.this.fontRenderer.getStringWidth(shown);
            if (dirty) {
                SettingsScreen.this.fontRenderer.drawString("*", end + 1, ty, SettingsStyle.CHANGED);
                end += 6;
            }
            if (this.g.toggle != null) {
                badges(this.g.toggle, end + 4, ty, left - 4);
            }
        }

        @Override
        boolean click(int mouseX, int mouseY) {
            if (super.click(mouseX, mouseY)) {
                return true;
            }
            if (openable()) {
                if (!SettingsScreen.this.expanded.remove(this.g)) {
                    SettingsScreen.this.expanded.add(this.g);
                }
                rebuild();
                playClick();
                return true;
            }
            return false;
        }

        @Override
        void hover() {
            if (this.g.toggle != null) {
                String own = SettingsStyle.description(this.g.toggle);
                infoFor(this.g.toggle, this.g.toggle.name.equals("enabled") || own.isEmpty() ? SettingsStyle.description(this.g) : own);
            } else {
                info(SettingsStyle.description(this.g), SettingsStyle.TEXT);
            }
        }
    }

    /** One setting. */
    final class EntryRow extends Row {
        final Entry e;
        final int indent;
        final String crumb;

        EntryRow(Entry e, int indent, String crumb) {
            this.e = e;
            this.indent = indent;
            this.crumb = crumb;
            this.h = crumb != null ? 24 : 22;
            this.controls.add(control(e));
            this.controls.add(new ResetControl(e));
        }

        @Override
        void draw(int x, int y, int w, int mouseX, int mouseY, boolean hover, float partialTicks) {
            if (hover) {
                Gui.drawRect(x + this.indent, y + 1, x + w, y + this.h - 1, SettingsStyle.ROW_HOVER);
            }
            if (this.indent > 0) {
                Gui.drawRect(x + 8, y, x + 9, y + this.h, SettingsStyle.LINE);
            }
            int left = placeControls(x, y, w, this.h, mouseX, mouseY, partialTicks);
            int tx = x + 6 + this.indent;
            String name = SettingsStyle.name(this.e);
            int nameY = y + 2;
            if (this.crumb != null) {
                SettingsScreen.this.fontRenderer.drawString(SettingsStyle.trim(SettingsScreen.this.fontRenderer, this.crumb, left - tx - 4), tx, y + 2, SettingsStyle.DIM);
                nameY = y + 12;
            }
            String shown = SettingsStyle.trim(SettingsScreen.this.fontRenderer, name, left - tx - 8);
            boolean locked = lockReason(this.e) != null || offByMaster(this.e);
            SettingsScreen.this.fontRenderer.drawString(shown, tx, nameY, locked ? SettingsStyle.MUTED : SettingsStyle.TEXT);
            int end = tx + SettingsScreen.this.fontRenderer.getStringWidth(shown);
            if (SettingsScreen.this.staged.containsKey(this.e)) {
                SettingsScreen.this.fontRenderer.drawString("*", end + 1, nameY, SettingsStyle.CHANGED);
                end += 6;
            }
            badges(this.e, end + 4, nameY, left - 4);
            if (this.crumb == null) {
                String desc = SettingsStyle.shortLine(this.e);
                SettingsScreen.this.fontRenderer.drawString(SettingsStyle.trim(SettingsScreen.this.fontRenderer, desc, left - tx - 4), tx, y + 12, SettingsStyle.MUTED);
            }
        }

        @Override
        void hover() {
            infoFor(this.e, SettingsStyle.description(this.e));
        }
    }

    // =========================================================================================================
    // Controls
    // =========================================================================================================

    Control control(Entry e) {
        if (e.bound != null && e.bound.sliderMax() > 0.0D) {
            return new SliderControl(e, e.bound.sliderStops());
        }
        switch (e.type) {
            case BOOL:
                return new ToggleControl(e);
            case ENUM:
                return new CycleControl(e);
            case LIST:
                return new ListControl(e);
            case INT:
                if (sliderFits(e)) {
                    return new SliderControl(e, Integer.parseInt(e.min()), Integer.parseInt(e.max()), 1.0D);
                }
                return new FieldControl(e, 70);
            case DOUBLE:
                return new FieldControl(e, 70);
            default:
                return new FieldControl(e, 110);
        }
    }

    /** @return whether an integer's range is small enough for a slider */
    static boolean sliderFits(Entry e) {
        try {
            long min = Long.parseLong(e.min());
            long max = Long.parseLong(e.max());
            return max > min && max - min <= 1000;
        } catch (NumberFormatException | NullPointerException ex) {
            return false;
        }
    }

    abstract class Control {
        final Entry e;
        int x;
        int y;
        final int w;
        boolean visible = true;

        Control(Entry e, int w) {
            this.e = e;
            this.w = w;
        }

        boolean inside(int mouseX, int mouseY) {
            return mouseX >= this.x && mouseX < this.x + this.w && mouseY >= this.y && mouseY < this.y + 20;
        }

        boolean enabled() {
            return lockReason(this.e) == null;
        }

        abstract void draw(int mouseX, int mouseY, float partialTicks);

        abstract void click(int mouseX, int mouseY);
    }

    /** A control drawn as one of vanilla's buttons. */
    abstract class ButtonControl extends Control {
        final GuiButton button;

        ButtonControl(Entry e, int w) {
            this(e, w, new GuiButton(-1, 0, 0, w, 20, ""));
        }

        ButtonControl(Entry e, int w, GuiButton button) {
            super(e, w);
            this.button = button;
        }

        abstract String label();

        abstract void press();

        @Override
        void draw(int mouseX, int mouseY, float partialTicks) {
            this.button.x = this.x;
            this.button.y = this.y;
            this.button.enabled = enabled();
            this.button.displayString = label();
            this.button.drawButton(SettingsScreen.this.mc, mouseX, mouseY, partialTicks);
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (enabled()) {
                this.button.playPressSound(SettingsScreen.this.mc.getSoundHandler());
                press();
            }
        }
    }

    final class ToggleControl extends ButtonControl {
        ToggleControl(Entry e) {
            super(e, 44);
        }

        @Override
        String label() {
            return SettingsStyle.value(this.e, value(this.e));
        }

        @Override
        void press() {
            stage(this.e, new String[]{Boolean.toString(!"true".equals(value(this.e)[0]))});
            updateButtons();
        }
    }

    final class CycleControl extends ButtonControl {
        CycleControl(Entry e) {
            super(e, 100);
        }

        @Override
        String label() {
            return SettingsStyle.trim(SettingsScreen.this.fontRenderer, SettingsStyle.value(this.e, value(this.e)), this.w - 8);
        }

        @Override
        void press() {
            String[] values = this.e.validValues();
            int i = java.util.Arrays.asList(values).indexOf(value(this.e)[0]);
            i = (i + (isShiftKeyDown() ? values.length - 1 : 1)) % values.length;
            stage(this.e, new String[]{values[i]});
            updateButtons();
        }
    }

    final class ListControl extends ButtonControl {
        ListControl(Entry e) {
            super(e, 70);
        }

        @Override
        String label() {
            return I18n.format("retrofuturecore.settings.list.edit", value(this.e).length);
        }

        @Override
        void press() {
            SettingsScreen.this.mc.displayGuiScreen(new ListEditScreen(SettingsScreen.this, this.e, value(this.e), enabled()));
        }

        @Override
        void click(int mouseX, int mouseY) {
            // Opens read-only when locked, so the list can still be read.
            this.button.playPressSound(SettingsScreen.this.mc.getSoundHandler());
            press();
        }

        @Override
        void draw(int mouseX, int mouseY, float partialTicks) {
            super.draw(mouseX, mouseY, partialTicks);
            this.button.enabled = true;
        }
    }

    /** "Reset to default", shown only while the value is not the default: Forge's undo arrow, as its config screen draws it. */
    final class ResetControl extends ButtonControl {
        ResetControl(Entry e) {
            super(e, 20, new net.minecraftforge.fml.client.config.GuiUnicodeGlyphButton(-1, 0, 0, 20, 20, "",
                    net.minecraftforge.fml.client.config.GuiUtils.UNDO_CHAR, 2.0F));
        }

        @Override
        String label() {
            return "";
        }

        @Override
        void draw(int mouseX, int mouseY, float partialTicks) {
            if (this.e.isDefault(value(this.e)) || !enabled()) {
                return;
            }
            super.draw(mouseX, mouseY, partialTicks);
            if (inside(mouseX, mouseY)) {
                info(I18n.format("retrofuturecore.settings.resetOne", SettingsStyle.value(this.e, this.e.defaults())), SettingsStyle.TEXT);
            }
        }

        @Override
        boolean inside(int mouseX, int mouseY) {
            return !this.e.isDefault(value(this.e)) && enabled() && super.inside(mouseX, mouseY);
        }

        @Override
        void press() {
            stage(this.e, this.e.defaults());
            rebuildFieldsOf(this.e);
            updateButtons();
        }
    }

    /** A text field's text follows a reset. */
    void rebuildFieldsOf(Entry e) {
        for (Row r : this.rows) {
            for (Control c : r.controls) {
                if (c instanceof FieldControl && c.e == e) {
                    ((FieldControl) c).field.setText(value(e)[0]);
                }
            }
        }
    }

    /**
     * An integer with a small range, or a biome weight in steps, as a vanilla slider. A tick marks vanilla's value.
     * A value past the end (typed in the file) shows as it is, with the knob at the end, until the slider is moved.
     */
    final class SliderControl extends Control {
        final double min;
        final double max;
        final double step;
        /** The values it stops at, spread evenly along it ({@link com.canoestudio.retrofuturecore.settings.SliderStops}), or null: every step. */
        final double[] stops;
        final GuiButton button;
        boolean drag;

        SliderControl(Entry e, double[] stops) {
            this(e, stops[0], stops[stops.length - 1], 0.0D, stops);
        }

        SliderControl(Entry e, double min, double max, double step) {
            this(e, min, max, step, null);
        }

        private SliderControl(Entry e, double min, double max, double step, double[] stops) {
            super(e, 100);
            this.min = min;
            this.max = max;
            this.step = step;
            this.stops = stops;
            this.button = new GuiButton(-1, 0, 0, 100, 20, "") {
                @Override
                protected int getHoverState(boolean mouseOver) {
                    return 0;
                }

                @Override
                protected void mouseDragged(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
                    if (this.visible) {
                        if (SliderControl.this.drag) {
                            setFrom(mouseX);
                        }
                        mc.getTextureManager().bindTexture(BUTTON_TEXTURES);
                        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                        int knob = this.x + (int) (fraction() * (double) (this.width - 8));
                        drawTexturedModalRect(knob, this.y, 0, com.canoestudio.retrofuturecore.presentation.client.PresentationHooks.sliderHandleRow(this, 66), 4, 20);
                        drawTexturedModalRect(knob + 4, this.y, 196, com.canoestudio.retrofuturecore.presentation.client.PresentationHooks.sliderHandleRow(this, 66), 4, 20);
                    }
                }

                @Override
                public void mouseReleased(int mouseX, int mouseY) {
                    SliderControl.this.drag = false;
                }
            };
        }

        double current() {
            try {
                return Double.parseDouble(value(this.e)[0].trim());
            } catch (NumberFormatException ex) {
                return this.min;
            }
        }

        double fraction() {
            return fractionOf(current());
        }

        /** @return where a value sits along the slider, 0 to 1 */
        double fractionOf(double v) {
            if (this.stops != null) {
                return com.canoestudio.retrofuturecore.settings.SliderStops.fraction(this.stops, v);
            }
            return MathHelper.clamp((v - this.min) / (this.max - this.min), 0.0D, 1.0D);
        }

        String text(double v) {
            return this.e.bound != null ? com.canoestudio.retrofuturecore.worldgen.BiomeWeights.format(v) : Long.toString(Math.round(v));
        }

        void setFrom(int mouseX) {
            double f = MathHelper.clamp((double) (mouseX - (this.button.x + 4)) / (double) (this.button.width - 8), 0.0D, 1.0D);
            double v = this.stops != null ? com.canoestudio.retrofuturecore.settings.SliderStops.value(this.stops, f)
                    : this.min + Math.round(f * (this.max - this.min) / this.step) * this.step;
            if (v != current()) {
                stage(this.e, new String[]{text(v)});
                updateButtons();
            }
        }

        @Override
        void draw(int mouseX, int mouseY, float partialTicks) {
            this.button.x = this.x;
            this.button.y = this.y;
            this.button.enabled = enabled();
            this.button.displayString = SettingsStyle.value(this.e, value(this.e));
            this.button.drawButton(SettingsScreen.this.mc, mouseX, mouseY, partialTicks);
            String mark = this.e.vanilla != null ? this.e.vanilla : this.e.defaults()[0];
            try {
                double v = Double.parseDouble(mark.trim());
                double f = fractionOf(v);
                int tx = this.x + 4 + (int) (f * (this.w - 8));
                Gui.drawRect(tx - 1, this.y + 17, tx + 1, this.y + 20, 0xFF000000 | SettingsStyle.CHANGED);
            } catch (NumberFormatException ignored) {
            }
        }

        @Override
        void click(int mouseX, int mouseY) {
            if (!enabled()) {
                return;
            }
            this.drag = true;
            SettingsScreen.this.dragging = this;
            setFrom(mouseX);
        }
    }

    /** A number or a line of text. Red while it is not a value the setting takes. */
    final class FieldControl extends Control {
        final GuiTextField field;
        private boolean valid = true;

        FieldControl(Entry e, int w) {
            super(e, w);
            this.field = new GuiTextField(-1, SettingsScreen.this.fontRenderer, 0, 0, w - 2, 18);
            this.field.setMaxStringLength(e.type == SettingsModel.Type.STRING ? 512 : 32);
            this.field.setText(value(e)[0]);
            this.field.setCursorPositionZero();
        }

        @Override
        void draw(int mouseX, int mouseY, float partialTicks) {
            this.field.x = this.x + 1;
            this.field.y = this.y + 1;
            this.field.setEnabled(enabled());
            this.field.setTextColor(!this.valid ? SettingsStyle.ERROR : enabled() ? 0xE0E0E0 : 0x707070);
            if (!this.field.isFocused() && !this.field.getText().equals(value(this.e)[0]) && this.valid) {
                this.field.setText(value(this.e)[0]);
            }
            this.field.drawTextBox();
        }

        @Override
        void click(int mouseX, int mouseY) {
            // Focus is handled by the screen's click pass.
        }

        void key(char typedChar, int keyCode) {
            if (!enabled()) {
                return;
            }
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_TAB) {
                this.field.setFocused(false);
                SettingsScreen.this.focused = null;
                return;
            }
            this.field.textboxKeyTyped(typedChar, keyCode);
            String[] v = {this.field.getText()};
            this.valid = this.e.check(v) == null;
            if (this.valid) {
                stage(this.e, v);
                updateButtons();
            }
        }
    }
}
