package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.trade.PriceEngine;
import com.canoestudio.retrofuturevillageandpillage.trade.VillagerLevel;

import io.netty.buffer.Unpooled;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.CPacketCustomPayload;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.Locale;

@yalter.mousetweaks.api.MouseTweaksIgnore
@SideOnly(Side.CLIENT)
public class GuiVillagerMerchant extends GuiContainer {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("retrofuturevillageandpillage", "textures/gui/merchant.png");

    private static final float TEX_W = 512.0F;
    private static final float TEX_H = 256.0F;

    private static final int VISIBLE_ROWS = 7;

    private static final int ROW_HEIGHT = 20;
    private static final int ROW_X = 5;
    private static final int ROW_Y = 18;
    private static final int ROW_WIDTH = 89;

    private static final int SLOT_INPUT_A = 0;
    private static final int SLOT_INPUT_B = 1;
    private static final int SLOT_INVENTORY_END = 39;


    private final IMerchant merchant;

    private int selectedRecipe;

    private int scrollOffset;

    private boolean scrolling;


    public GuiVillagerMerchant(Container container, IMerchant merchant, InventoryPlayer playerInventory) {
        super(container);
        this.merchant = merchant;
        this.xSize = 276;
        this.ySize = 166;
    }

    @Override
    public void initGui() {
        super.initGui();

        // One invisible-until-needed button per visible row. Using real buttons rather than
        // hand-rolled hit testing keeps hover highlighting and click handling consistent with the
        // rest of the interface, which is what 1.14 does too.
        this.buttonList.clear();
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            this.buttonList.add(new TradeRowButton(
                    row, this.guiLeft + ROW_X, this.guiTop + ROW_Y + row * ROW_HEIGHT));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (!(button instanceof TradeRowButton)) {
            return;
        }

        select(((TradeRowButton) button).row + this.scrollOffset);
    }

    private void select(int index) {
        MerchantRecipeList recipes = recipes();
        if (recipes == null || index < 0 || index >= recipes.size()) {
            return;
        }

        this.selectedRecipe = index;
        ((ContainerMerchant) this.inventorySlots).setCurrentRecipeIndex(index);

        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        buffer.writeInt(index);
        this.mc.getConnection().sendPacket(new CPacketCustomPayload("MC|TrSel", buffer));

        requestRefill(true);
    }

    private void requestRefill(boolean replace) {
        // Doing this while the player is dragging a stack would drop it somewhere unexpected.
        if (!this.mc.player.inventory.getItemStack().isEmpty()) {
            return;
        }

        com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler.requestRefill(this.selectedRecipe, replace);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == refillKey()) {
            MerchantRecipeList recipes = recipes();
            if (recipes != null && this.selectedRecipe >= 0 && this.selectedRecipe < recipes.size()) {
                // The same click the trade rows make when pressed. Refilling by keyboard otherwise
                // happens in silence, leaving no confirmation that anything was picked up.
                this.mc.getSoundHandler().playSound(
                        PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));

                requestRefill(false);
                return;
            }
        }

        super.keyTyped(typedChar, keyCode);
    }

    MerchantRecipeList recipes() {
        return this.merchant.getRecipes(this.mc.player);
    }

    IMerchant merchant() {
        return this.merchant;
    }

    // ------------------------------------------------------------------ input

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();

        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }

        int maxScroll = maxScroll();
        if (maxScroll <= 0) {
            return;
        }

        this.scrollOffset = MathHelper.clamp(this.scrollOffset - Integer.signum(wheel), 0, maxScroll);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);

        if (maxScroll() > 0 && isOverScrollbar(mouseX, mouseY)) {
            this.scrolling = true;
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        this.scrolling = false;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        int maxScroll = maxScroll();

        if (this.scrolling && maxScroll > 0) {
            int trackTop = this.guiTop + ROW_Y;
            int trackHeight = VISIBLE_ROWS * ROW_HEIGHT - 27;
            float fraction = (float) (mouseY - trackTop - 13) / (float) trackHeight;
            this.scrollOffset = MathHelper.clamp(Math.round(fraction * maxScroll), 0, maxScroll);
        } else {
            super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        }
    }

    private boolean isOverScrollbar(int mouseX, int mouseY) {
        int x = this.guiLeft + 94;
        int y = this.guiTop + ROW_Y;
        return mouseX >= x && mouseX < x + 6 && mouseY >= y && mouseY < y + VISIBLE_ROWS * ROW_HEIGHT;
    }

    private int maxScroll() {
        MerchantRecipeList recipes = recipes();
        return recipes == null ? 0 : Math.max(0, recipes.size() - VISIBLE_ROWS);
    }

    // ----------------------------------------------------------------- render

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        drawModalRectWithCustomSizedTexture(
                this.guiLeft, this.guiTop, 0.0F, 0.0F, this.xSize, this.ySize, TEX_W, TEX_H);

        drawExperienceBar();
        drawScrollbar();
        drawOutOfStockMarker();
    }

    private void drawExperienceBar() {
        int xp = MerchantOverlay.currentXp();
        if (xp < 0) {
            return;
        }

        // The level in effect, not the one the experience would imply. While the screen is open a
        // villager can hold enough experience for the next rank without having taken it yet, and the
        // bar is supposed to sit full through that rather than resetting early.
        int level = MerchantOverlay.currentLevel();
        if (!VillagerLevel.canLevelUp(level)) {
            return;
        }

        int x = this.guiLeft + 136;
        int y = this.guiTop + 16;

        this.mc.getTextureManager().bindTexture(TEXTURE);
        drawModalRectWithCustomSizedTexture(x, y, 0.0F, 186.0F, 102, 5, TEX_W, TEX_H);

        int levelStart = VillagerLevel.xpForLevel(level);
        int levelEnd = VillagerLevel.xpForNextLevel(level);
        int span = levelEnd - levelStart;
        if (span <= 0) {
            return;
        }

        // 1.14 scales against a 100px fill area inside the 102px bar, then draws one extra pixel.
        //
        // It computes this as `(float)(100 / span)` - integer division, so at levels 2 through 4
        // the scale collapses to 1 and the bar tops out at 60, 80 and 100 percent instead of
        // filling. That is a bug rather than a design, and copying it would mean shipping a bar
        // that never reaches the end, so the division is done in floating point here.
        float perXp = 100.0F / (float) span;

        // Clamped because experience can exceed the current level's threshold while the level-up
        // waits for the screen to close. The bar fills and holds there instead of overrunning.
        int filled = MathHelper.clamp(MathHelper.floor(perXp * (float) (xp - levelStart)), 0, 100);
        drawModalRectWithCustomSizedTexture(x, y, 0.0F, 191.0F, filled + 1, 5, TEX_W, TEX_H);

        drawPendingExperience(x, y, filled, perXp);
    }

    private void drawPendingExperience(int x, int y, int filled, float perXp) {
        // Only preview experience for a trade that could actually be completed right now.
        //
        // 1.14 does this through MerchantInventory: the pending amount is reset to zero whenever the
        // input slots are empty or do not match an offer, and only set once a real trade is lined up.
        //
        // The condition is the input slots, not the result slot, and the difference is visible. The
        // result slot empties for a moment every time a trade is taken and is refilled on the same
        // click if the inputs still cover another one - so keying the preview off it makes the
        // marker blink out and back on every single trade. Trading quickly turns that into a strobe
        // at the end of the bar, which is what a player sees as the bar jumping about. The inputs
        // stay put across a trade, so the preview stays put with them, and it is still empty when
        // the screen first opens with nothing lined up.
        if (inputEmpty(SLOT_INPUT_A) && inputEmpty(SLOT_INPUT_B)) {
            return;
        }

        MerchantRecipeList recipes = recipes();
        if (recipes == null || this.selectedRecipe < 0 || this.selectedRecipe >= recipes.size()) {
            return;
        }

        if (recipes.get(this.selectedRecipe).isRecipeDisabled()) {
            return;
        }

        // Sent by the server, which is the only side that knows which tier each trade came from.
        int pending = MerchantOverlay.tradeXp(this.selectedRecipe);
        if (pending <= 0) {
            return;
        }

        int width = Math.min(MathHelper.floor((float) pending * perXp), 100 - filled);
        if (width <= 0) {
            return;
        }

        // Inset by a pixel on both axes so it sits inside the bar's border rather than over it.
        drawModalRectWithCustomSizedTexture(
                x + filled + 1, y + 1, 2.0F, 182.0F, width, 3, TEX_W, TEX_H);
    }

    private void drawScrollbar() {
        int x = this.guiLeft + 94;
        int y = this.guiTop + ROW_Y;
        int maxScroll = maxScroll();

        this.mc.getTextureManager().bindTexture(TEXTURE);

        if (maxScroll <= 0) {
            // The greyed-out handle, at u=6 rather than u=0.
            drawModalRectWithCustomSizedTexture(x, y, 6.0F, 199.0F, 6, 27, TEX_W, TEX_H);
            return;
        }

        int track = VISIBLE_ROWS * ROW_HEIGHT - 27;
        int offset = Math.round((float) this.scrollOffset / (float) maxScroll * (float) track);
        drawModalRectWithCustomSizedTexture(x, y + offset, 0.0F, 199.0F, 6, 27, TEX_W, TEX_H);
    }

    private void drawOutOfStockMarker() {
        MerchantRecipeList recipes = recipes();
        if (recipes == null || this.selectedRecipe < 0 || this.selectedRecipe >= recipes.size()) {
            return;
        }

        if (!recipes.get(this.selectedRecipe).isRecipeDisabled()) {
            return;
        }

        GlStateManager.disableLighting();
        this.mc.getTextureManager().bindTexture(TEXTURE);
        drawModalRectWithCustomSizedTexture(
                this.guiLeft + 182, this.guiTop + 35, 311.0F, 0.0F, 28, 21, TEX_W, TEX_H);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        // Coordinates here are relative to the window, not the screen.
        String title = Translate.villagerName(this.merchant.getDisplayName().getFormattedText());
        int xp = MerchantOverlay.currentXp();

        if (xp >= 0) {
            String rank = "- " + Translate.levelName(MerchantOverlay.currentLevel());
            int titleWidth = this.fontRenderer.getStringWidth(title);
            int rankWidth = this.fontRenderer.getStringWidth(rank);
            int left = 49 + this.xSize / 2 - (titleWidth + rankWidth + 3) / 2;

            this.fontRenderer.drawString(title, left, 6, 4210752);
            this.fontRenderer.drawString(rank, left + titleWidth + 3, 6, 4210752);
        } else {
            int left = 49 + this.xSize / 2 - this.fontRenderer.getStringWidth(title) / 2;
            this.fontRenderer.drawString(title, left, 6, 4210752);
        }

        String trades = Translate.of("gui.retrofuturevillageandpillage.trades", "Trades");
        this.fontRenderer.drawString(trades, 53 - this.fontRenderer.getStringWidth(trades) / 2, 6, 4210752);

        this.fontRenderer.drawString(
                this.mc.player.inventory.getDisplayName().getUnformattedText(), 107, this.ySize - 94, 4210752);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);

        MerchantRecipeList recipes = recipes();
        if (recipes != null && !recipes.isEmpty()) {
            drawTradeRows(recipes);
        }

        // Slot tooltips first, then the trade list's. The two regions never overlap, so at most one
        // of them draws anything.
        this.renderHoveredToolTip(mouseX, mouseY);

        if (recipes != null && !recipes.isEmpty()) {
            drawTradeTooltip(recipes, mouseX, mouseY);
            drawOutOfStockTooltip(recipes, mouseX, mouseY);
        }

        drawExperienceTooltip(mouseX, mouseY);
    }

    private void drawExperienceTooltip(int mouseX, int mouseY) {
        int xp = MerchantOverlay.currentXp();
        if (xp < 0 || !VillagerLevel.canLevelUp(MerchantOverlay.currentLevel())) {
            return;
        }

        if (!isPointInRegion(136, 15, 102, 7, mouseX, mouseY)) {
            return;
        }

        int next = VillagerLevel.xpForNextLevel(VillagerLevel.levelFor(xp));

        String text = next > 0
                ? Translate.of("gui.retrofuturevillageandpillage.xp.progress", "%s/%s XP", xp, next)
                : Translate.of("gui.retrofuturevillageandpillage.xp.max", "%s XP", xp);

        drawHoveringText(text, mouseX, mouseY);
    }

    private void drawOutOfStockTooltip(MerchantRecipeList recipes, int mouseX, int mouseY) {
        if (this.selectedRecipe < 0 || this.selectedRecipe >= recipes.size()) {
            return;
        }

        if (!recipes.get(this.selectedRecipe).isRecipeDisabled()) {
            return;
        }

        if (isPointInRegion(186, 35, 22, 21, mouseX, mouseY)) {
            drawHoveringText(Translate.of("gui.retrofuturevillageandpillage.outofstock",
                    "Villagers restock up to two times per day."), mouseX, mouseY);
        }
    }

    private void drawTradeTooltip(MerchantRecipeList recipes, int mouseX, int mouseY) {
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = row + this.scrollOffset;
            if (index >= recipes.size()) {
                return;
            }

            MerchantRecipe recipe = recipes.get(index);
            int y = this.guiTop + 19 + row * ROW_HEIGHT;

            ItemStack hovered = hoveredStack(recipe, y, mouseX, mouseY);
            if (!hovered.isEmpty()) {
                this.renderToolTip(hovered, mouseX, mouseY);
                return;
            }
        }
    }

    private ItemStack hoveredStack(MerchantRecipe recipe, int y, int mouseX, int mouseY) {
        if (mouseY < y || mouseY >= y + 16) {
            return ItemStack.EMPTY;
        }

        if (isOverIcon(mouseX, this.guiLeft + 10)) {
            return PriceEngine.pricedStack(recipe);
        }
        if (isOverIcon(mouseX, this.guiLeft + 40)) {
            return PriceEngine.unpricedStack(recipe);
        }
        if (isOverIcon(mouseX, this.guiLeft + 73)) {
            return recipe.getItemToSell();
        }

        return ItemStack.EMPTY;
    }

    private boolean isOverIcon(int mouseX, int iconX) {
        return mouseX >= iconX && mouseX < iconX + 16;
    }

    private void drawTradeRows(MerchantRecipeList recipes) {
        GlStateManager.pushMatrix();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableColorMaterial();
        GlStateManager.enableLighting();

        this.itemRender.zLevel = 100.0F;

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = row + this.scrollOffset;
            if (index >= recipes.size()) {
                break;
            }

            MerchantRecipe recipe = recipes.get(index);
            int y = this.guiTop + 19 + row * ROW_HEIGHT;

            // The priced stack goes in the first column whichever slot the recipe keeps it in, so
            // an enchanted book reads emeralds-then-book as it does in 1.14 and the struck-out
            // price always has the gap beside the first column to sit in.
            drawCost(PriceEngine.pricedStack(recipe), MerchantOverlay.basePrice(index), this.guiLeft + 10, y);

            ItemStack second = PriceEngine.unpricedStack(recipe);
            if (!second.isEmpty()) {
                drawStack(second, this.guiLeft + 40, y);
            }

            drawArrow(recipe, this.guiLeft + 60, y + 3);
            drawStack(recipe.getItemToSell(), this.guiLeft + 73, y);
        }

        this.itemRender.zLevel = 0.0F;

        GlStateManager.disableLighting();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private static int refillKey() {
        int key = Keyboard.getKeyIndex(ModConfig.display.refillKey.trim().toUpperCase(Locale.ROOT));
        return key == Keyboard.KEY_NONE ? Keyboard.KEY_SPACE : key;
    }

    private boolean inputEmpty(int slot) {
        return this.inventorySlots.getSlot(slot).getStack().isEmpty();
    }

    private void drawCost(ItemStack cost, int basePrice, int x, int y) {
        // Either direction: demand and a grudge raise a price, goodwill and a cure lower it, and the
        // game strikes out the original whenever the two differ.
        if (basePrice <= 0 || basePrice == cost.getCount()) {
            drawStack(cost, x, y);
            return;
        }

        ItemStack original = cost.copy();
        original.setCount(basePrice);

        // The item once, with the original count on it, and the price now as a bare number beside
        // it - the way the game draws it. A count of one is written out, where it would normally be
        // left off, because "1" next to a struck-out "3" is the whole point.
        this.itemRender.renderItemAndEffectIntoGUI(original, x, y);
        this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, original, x, y,
                original.getCount() == 1 ? "1" : null);
        this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, cost, x + 14, y,
                cost.getCount() == 1 ? "1" : null);

        // Over the item, or the line lands underneath it and is never seen.
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.0F, 400.0F);

        RenderHelper.disableStandardItemLighting();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);

        drawModalRectWithCustomSizedTexture(x + 7, y + 12, 0.0F, 176.0F, 9, 2, TEX_W, TEX_H);

        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private void drawStack(ItemStack stack, int x, int y) {
        this.itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        this.itemRender.renderItemOverlays(this.fontRenderer, stack, x, y);
    }

    private void drawArrow(MerchantRecipe recipe, int x, int y) {
        RenderHelper.disableStandardItemLighting();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);

        float u = recipe.isRecipeDisabled() ? 25.0F : 15.0F;
        drawModalRectWithCustomSizedTexture(x, y, u, 171.0F, 10, 9, TEX_W, TEX_H);

        RenderHelper.enableGUIStandardItemLighting();
    }

    private class TradeRowButton extends GuiButton {

        private final int row;

        TradeRowButton(int row, int x, int y) {
            super(row, x, y, ROW_WIDTH, ROW_HEIGHT, "");
            this.row = row;
        }

        @Override
        public void drawButton(net.minecraft.client.Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            MerchantRecipeList recipes = GuiVillagerMerchant.this.recipes();
            this.visible = recipes != null && this.row + GuiVillagerMerchant.this.scrollOffset < recipes.size();

            if (this.visible) {
                super.drawButton(mc, mouseX, mouseY, partialTicks);
            }
        }
    }
}
