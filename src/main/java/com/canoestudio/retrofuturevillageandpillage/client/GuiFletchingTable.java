package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturecore.creative.client.ModernTabs;
import com.canoestudio.retrofuturevillageandpillage.block.ContainerFletchingTable;
import com.canoestudio.retrofuturevillageandpillage.block.Names;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.IOException;

/**
 * The fletching table screen: the saw's screen with two tabs on top, Saw and Arrows, drawn as the creative inventory's.
 *
 * <p>The Arrows tab covers the saw's grid and draws a row of three slots (tip, shaft, feather) on the saw's input
 * line, the crafting table's arrow and a result slot. Empty slots show a faded flint, stick and feather, as the 1.20 smithing table shows its templates.
 * Everything is drawn from the stonecutter's texture and vanilla's own, so resource packs carry over.
 */
@SideOnly(Side.CLIENT)
public class GuiFletchingTable extends GuiStonecutter {

    private static final ResourceLocation TABS =
            new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");
    private static final ResourceLocation CRAFTING =
            new ResourceLocation("textures/gui/container/crafting_table.png");

    private static final int TAB_WIDTH = 28;
    private static final int MODERN_TAB_WIDTH = 26;
    private static final int TAB_HEIGHT = 32;

    /** The tab the player last picked, for the next time a table opens. Not saved. */
    private static int lastTab = -1;

    private static final String[] SLOT_KEYS = {
            "container.retrofuturevillageandpillage.fletching_table.tip",
            "container.retrofuturevillageandpillage.fletching_table.shaft",
            "container.retrofuturevillageandpillage.fletching_table.feather"};
    private static final String[] SLOT_NAMES = {"Tip", "Shaft", "Feather"};

    private final ContainerFletchingTable table;
    private final ItemStack[] ghosts = {
            new ItemStack(Items.FLINT), new ItemStack(Items.STICK), new ItemStack(Items.FEATHER)};
    private final ItemStack[] icons = {new ItemStack(Blocks.PLANKS), new ItemStack(Items.ARROW)};

    public GuiFletchingTable(InventoryPlayer playerInventory, ContainerFletchingTable container) {
        super(playerInventory, container, "container.retrofuturevillageandpillage.fletching_table", "Fletching Table");
        this.table = container;
    }

    @Override
    public void initGui() {
        super.initGui();
        if (lastTab >= 0 && lastTab != this.table.getTab() && this.table.hasTab(lastTab)) {
            pickTab(lastTab, false);
        }
    }

    private boolean twoTabs() {
        return this.table.hasTab(ContainerFletchingTable.TAB_SAW) && this.table.hasTab(ContainerFletchingTable.TAB_ARROWS);
    }

    private void pickTab(int tab, boolean sound) {
        int id = ContainerFletchingTable.BUTTON_TAB + tab;
        this.table.enchantItem(this.mc.player, id);
        this.mc.playerController.sendEnchantPacket(this.table.windowId, id);
        if (sound) {
            this.mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------------------------------

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        boolean tabs = twoTabs();
        if (tabs) {
            drawTab(1 - this.table.getTab(), false);
        }

        super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);

        if (this.table.getTab() == ContainerFletchingTable.TAB_ARROWS) {
            drawArrowPanel();
        }

        if (tabs) {
            drawTab(this.table.getTab(), true);
        }
    }

    private void drawArrowPanel() {
        int left = this.guiLeft;
        int top = this.guiTop;

        // Cover the saw's grid, scrollbar and slots with the panel's own grey.
        Gui.drawRect(left + 10, top + 13, left + 168, top + 71, 0xFFC6C6C6);

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        for (int i = 0; i < 3; i++) {
            // The saw's input slot frame.
            drawTexturedModalRect(left + ContainerFletchingTable.ARROW_SLOT_X - 1 + i * 18,
                    top + ContainerFletchingTable.ARROW_SLOT_Y - 1, 19, 32, 18, 18);
        }
        // The saw's large result frame.
        drawTexturedModalRect(left + ContainerFletchingTable.ARROW_RESULT_X - 5,
                top + ContainerFletchingTable.ARROW_RESULT_Y - 5, 138, 28, 26, 26);

        // The crafting table's arrow, midway between the feather slot and the result.
        this.mc.getTextureManager().bindTexture(CRAFTING);
        drawTexturedModalRect(left + 91, top + 34, 90, 35, 22, 15);

        // Faded flint, stick and feather in empty slots.
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < 3; i++) {
            Slot slot = arrowSlot(i);
            if (slot != null && !slot.getHasStack()) {
                this.itemRender.renderItemAndEffectIntoGUI(this.ghosts[i], left + slot.xPos, top + slot.yPos);
            }
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
        for (int i = 0; i < 3; i++) {
            Slot slot = arrowSlot(i);
            if (slot != null && !slot.getHasStack()) {
                Gui.drawRect(left + slot.xPos, top + slot.yPos, left + slot.xPos + 16, top + slot.yPos + 16, 0xA08B8B8B);
            }
        }
        GlStateManager.enableDepth();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** @return the tip, shaft or feather slot */
    private Slot arrowSlot(int which) {
        return this.table.arrowSlot(which);
    }

    /**
     * @return true while the creative menu shows 1.19.3's tabs (Core's look): {@code tabs.png} is then Core's 1.19.3
     *         sheet, 26 pixels to a tab, and the tabs sit 27 apart
     */
    private static boolean modernTabs() {
        return ModernTabs.active();
    }

    private static int tabWidth() {
        return modernTabs() ? MODERN_TAB_WIDTH : TAB_WIDTH;
    }

    /** Drawn as Core's creative screen draws its tabs, so both look the same in every look and resource pack. */
    private void drawTab(int tab, boolean selected) {
        int x = tabX(tab);
        int y = this.guiTop - TAB_HEIGHT + 4;
        int v = selected ? TAB_HEIGHT : 0;
        boolean modern = modernTabs();

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        this.mc.getTextureManager().bindTexture(TABS);
        if (!modern) {
            drawTexturedModalRect(x, y, tab * TAB_WIDTH, v, TAB_WIDTH, TAB_HEIGHT);
        } else if (ModernTabs.modernSprites()) {
            drawTexturedModalRect(x, y, tab * MODERN_TAB_WIDTH, v, MODERN_TAB_WIDTH, TAB_HEIGHT);
        } else {
            // A resource pack's 1.12.2 sheet at 1.19.3's width: the first or a middle sprite's left and right 13 pixels.
            int old = tab == 0 ? 0 : 1;
            drawTexturedModalRect(x, y, old * TAB_WIDTH, v, 13, TAB_HEIGHT);
            drawTexturedModalRect(x + 13, y, old * TAB_WIDTH + 15, v, 13, TAB_HEIGHT);
        }

        this.zLevel = 100.0F;
        this.itemRender.zLevel = 100.0F;
        GlStateManager.enableLighting();
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(this.icons[tab], x + (modern ? 5 : 6), y + 9 + (selected ? 0 : 1));
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        this.itemRender.zLevel = 0.0F;
        this.zLevel = 0.0F;
    }

    private int tabX(int tab) {
        return this.guiLeft + tab * (tabWidth() + 1);
    }

    private int tabAt(int mouseX, int mouseY) {
        if (!twoTabs()) {
            return -1;
        }
        int y = this.guiTop - TAB_HEIGHT + 4;
        for (int tab = 0; tab < 2; tab++) {
            int x = tabX(tab);
            if (mouseX >= x && mouseX < x + tabWidth() && mouseY >= y && mouseY < this.guiTop) {
                return tab;
            }
        }
        return -1;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);

        int tab = tabAt(mouseX, mouseY);
        if (tab >= 0) {
            drawHoveringText(tabName(tab), mouseX, mouseY);
            return;
        }

        if (this.table.getTab() == ContainerFletchingTable.TAB_ARROWS && this.mc.player.inventory.getItemStack().isEmpty()) {
            for (int i = 0; i < 3; i++) {
                Slot slot = arrowSlot(i);
                if (slot != null && !slot.getHasStack() && isPointInRegion(slot.xPos, slot.yPos, 16, 16, mouseX, mouseY)) {
                    drawHoveringText(Names.translateOr(SLOT_KEYS[i], SLOT_NAMES[i]), mouseX, mouseY);
                }
            }
        }
    }

    private static String tabName(int tab) {
        return tab == ContainerFletchingTable.TAB_SAW
                ? Names.translateOr("container.retrofuturevillageandpillage.fletching_table.saw", "Saw")
                : Names.translateOr("container.retrofuturevillageandpillage.fletching_table.arrows", "Arrows");
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        int tab = tabAt(mouseX, mouseY);
        if (tab >= 0 && mouseButton == 0) {
            if (tab != this.table.getTab()) {
                lastTab = tab;
                pickTab(tab, true);
            }
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    /** Clicking a tab is not a click outside the window, which would drop the held stack. */
    @Override
    protected boolean hasClickedOutside(int mouseX, int mouseY, int guiLeft, int guiTop) {
        return tabAt(mouseX, mouseY) < 0 && super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop);
    }
}
