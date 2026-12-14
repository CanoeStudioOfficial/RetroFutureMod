package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.trade.VillagerLevel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.IMerchant;
import net.minecraft.inventory.Container;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Field;

@SideOnly(Side.CLIENT)
public final class MerchantOverlay {

    private static final int BAR_HEIGHT = 3;

    private static final int BAR_GAP = 2;

    private static final int COLOUR_TEXT = 0xFFFFFF;
    private static final int COLOUR_BAR_BACKGROUND = 0xFF3E3E3E;
    private static final int COLOUR_BAR_FILL = 0xFF80FF20;
    private static final int COLOUR_BAR_FULL = 0xFF39C0FF;

    private static int currentXp = -1;

    private static int currentLevel = VillagerLevel.MIN_LEVEL;

    @Nullable
    private static Field guiLeftField;

    @Nullable
    private static Field guiTopField;

    private static boolean fieldsResolved;

    private static int[] tradeXp = new int[0];

    private static int[] basePrices = new int[0];

    public static void acceptData(int xp, int level, int[] perTradeXp, int[] perTradeUses,
                                  int[] perTradeBasePrice) {
        currentXp = xp;
        currentLevel = level;
        tradeXp = perTradeXp == null ? new int[0] : perTradeXp;
        basePrices = perTradeBasePrice == null ? new int[0] : perTradeBasePrice;
        applyUses(perTradeUses);
    }

    public static void acceptTradeList(int windowId, byte[] data) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.openContainer == null || mc.player.openContainer.windowId != windowId) {
            return;
        }
        GuiScreen screen = mc.currentScreen;
        IMerchant merchant = screen instanceof GuiMerchant ? ((GuiMerchant) screen).getMerchant()
                : screen instanceof GuiVillagerMerchant ? ((GuiVillagerMerchant) screen).merchant() : null;
        if (merchant == null) {
            return;
        }
        MerchantRecipeList recipes;
        try {
            recipes = MerchantRecipeList.readFromBuf(new net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.wrappedBuffer(data)));
        } catch (java.io.IOException | RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not read a villager's trade list", e);
            return;
        }
        merchant.setRecipes(recipes);
        if (mc.player.openContainer instanceof net.minecraft.inventory.ContainerMerchant) {
            ((net.minecraft.inventory.ContainerMerchant) mc.player.openContainer).getMerchantInventory().resetRecipeAndSlots();
        }
    }

    private static void applyUses(int[] uses) {
        if (uses == null || uses.length == 0) {
            return;
        }

        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (!(screen instanceof GuiVillagerMerchant)) {
            return;
        }

        MerchantRecipeList recipes = ((GuiVillagerMerchant) screen).recipes();
        if (recipes == null) {
            return;
        }

        int count = Math.min(uses.length, recipes.size());
        for (int i = 0; i < count; i++) {
            MerchantRecipe recipe = recipes.get(i);
            if (recipe.getToolUses() == uses[i]) {
                continue;
            }

            NBTTagCompound tag = recipe.writeToTags();
            tag.setInteger("uses", uses[i]);
            recipe.readFromTags(tag);
        }
    }

    public static int currentXp() {
        return currentXp;
    }

    public static int currentLevel() {
        return Math.max(VillagerLevel.MIN_LEVEL, currentLevel);
    }

    public static int tradeXp(int index) {
        return index >= 0 && index < tradeXp.length ? tradeXp[index] : 0;
    }

    public static int basePrice(int index) {
        return index >= 0 && index < basePrices.length ? basePrices[index] : 0;
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        GuiScreen gui = event.getGui();

        // Both the vanilla screen and our replacement count as "still trading" - the replacement is
        // not a GuiMerchant, so without naming it here the swap below would wipe the data it needs.
        if (!(gui instanceof GuiMerchant) && !(gui instanceof GuiVillagerMerchant)) {
            currentXp = -1;
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !ModConfig.display.useModernTradeScreen) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (!(mc.currentScreen instanceof GuiMerchant) || !SlotLayout.isAvailable() || mc.player == null) {
            return;
        }

        try {
            GuiMerchant vanilla = (GuiMerchant) mc.currentScreen;
            IMerchant merchant = vanilla.getMerchant();
            if (merchant == null) {
                return;
            }

            // Hold off until the trade list has actually landed. Both packets are drained in the
            // same batch above, so this is normally true on the very first frame - but if they ever
            // split across frames, waiting means showing the vanilla screen briefly rather than
            // swapping to a screen whose trade list was discarded.
            MerchantRecipeList recipes = merchant.getRecipes(mc.player);
            if (recipes == null || recipes.isEmpty()) {
                return;
            }

            // The existing container is handed straight over. It is already registered with the
            // server under a window id, so building a fresh one would leave the server talking to a
            // window the client no longer has.
            Container container = vanilla.inventorySlots;
            SlotLayout.apply(container);

            mc.displayGuiScreen(new GuiVillagerMerchant(container, merchant, mc.player.inventory));
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.error(
                    "Failed to open the 1.14-style trade screen; keeping the vanilla one.", e);
        }
    }

    @SubscribeEvent
    public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!ModConfig.display.showVillagerLevel || currentXp < 0) {
            return;
        }

        GuiScreen screen = event.getGui();

        // Only the vanilla screen needs this. The 1.14-style replacement is a GuiContainer rather
        // than a GuiMerchant and draws level and experience itself, in their proper places, so it
        // never matches here.
        if (!(screen instanceof GuiMerchant)) {
            return;
        }

        Integer guiLeft = readField(guiLeftField(), screen);
        Integer guiTop = readField(guiTopField(), screen);
        if (guiLeft == null || guiTop == null) {
            return;
        }

        draw(guiLeft, guiTop);
    }

    private void draw(int guiLeft, int guiTop) {
        Minecraft mc = Minecraft.getMinecraft();

        int level = VillagerLevel.levelFor(currentXp);
        boolean maxed = !VillagerLevel.canLevelUp(level);

        String label = Translate.levelName(level);
        String progress = maxed
                ? Translate.of("gui.retrofuturevillageandpillage.xp.max", "%s XP", currentXp)
                : Translate.of("gui.retrofuturevillageandpillage.xp.progress", "%s/%s XP",
                        currentXp, VillagerLevel.xpForNextLevel(level));

        String text = label + "  " + progress;

        int barWidth = mc.fontRenderer.getStringWidth(text);
        int textY = guiTop - (mc.fontRenderer.FONT_HEIGHT + BAR_HEIGHT + BAR_GAP);
        int barY = textY + mc.fontRenderer.FONT_HEIGHT;

        mc.fontRenderer.drawStringWithShadow(text, guiLeft, textY, COLOUR_TEXT);

        Gui.drawRect(guiLeft, barY, guiLeft + barWidth, barY + BAR_HEIGHT, COLOUR_BAR_BACKGROUND);

        int filled = maxed ? barWidth : filledWidth(barWidth, level);
        if (filled > 0) {
            Gui.drawRect(guiLeft, barY, guiLeft + filled, barY + BAR_HEIGHT,
                    maxed ? COLOUR_BAR_FULL : COLOUR_BAR_FILL);
        }
    }

    private int filledWidth(int barWidth, int level) {
        int levelStart = VillagerLevel.xpForLevel(level);
        int levelEnd = VillagerLevel.xpForNextLevel(level);

        int span = levelEnd - levelStart;
        if (span <= 0) {
            return 0;
        }

        float fraction = (float) (currentXp - levelStart) / (float) span;
        return Math.round(Math.max(0.0F, Math.min(1.0F, fraction)) * barWidth);
    }

    @Nullable
    private static Integer readField(@Nullable Field field, GuiScreen screen) {
        if (field == null) {
            return null;
        }
        try {
            return field.getInt(screen);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    @Nullable
    private static Field guiLeftField() {
        resolveFields();
        return guiLeftField;
    }

    @Nullable
    private static Field guiTopField() {
        resolveFields();
        return guiTopField;
    }

    private static void resolveFields() {
        if (fieldsResolved) {
            return;
        }
        fieldsResolved = true;

        try {
            guiLeftField = ReflectionHelper.findField(
                    net.minecraft.client.gui.inventory.GuiContainer.class, "guiLeft", "field_147003_i");
            guiLeftField.setAccessible(true);

            guiTopField = ReflectionHelper.findField(
                    net.minecraft.client.gui.inventory.GuiContainer.class, "guiTop", "field_147009_r");
            guiTopField.setAccessible(true);
        } catch (ReflectionHelper.UnableToFindFieldException e) {
            RetroFutureVillageAndPillage.LOGGER.error(
                    "Could not resolve GuiContainer's layout fields; the villager level overlay will "
                            + "not be drawn. Trading itself is unaffected.", e);
            guiLeftField = null;
            guiTopField = null;
        }
    }
}
