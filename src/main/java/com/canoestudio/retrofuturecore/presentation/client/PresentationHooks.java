package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.DebugKeys;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class PresentationHooks {

    private static final int GRADIENT_TOP = 0x80FFFFFF;

    private static Method renderSkybox;
    private static ResourceLocation[] vanillaFaces;
    private static ResourceLocation[] vanillaOwn;
    private static Method drawGradientRect;
    private static Method processKeyF3;
    private static Object openedScreen;
    private static int openedKey = -1;
    private static boolean loggedClassic;

    private PresentationHooks() {
    }

    public static void renderSkybox(GuiMainMenu menu, int mouseX, int mouseY, float partialTicks) {
        if (PanoramaRenderer.modern()) {
            PanoramaRenderer.render(menu);
            return;
        }
        if (!loggedClassic) {
            loggedClassic = true;
            RetroFutureCore.LOGGER.info("Presentation: no backport installed; the title screen is 1.12.2's");
        }
        try {
            if (renderSkybox == null) {
                renderSkybox = ReflectionHelper.findMethod(GuiMainMenu.class, "renderSkybox", "func_73971_c", int.class, int.class, float.class);
                vanillaFaces = ReflectionHelper.getPrivateValue(GuiMainMenu.class, null, "TITLE_PANORAMA_PATHS", "field_73978_o");
                vanillaOwn = vanillaFaces.clone();
            }
            // A custom panorama shows in 1.12.2's look too, drawn as 1.12.2 draws its own.
            ResourceLocation[] want = PanoramaRenderer.choice().custom ? PanoramaRenderer.faces() : vanillaOwn;
            System.arraycopy(want, 0, vanillaFaces, 0, 6);
            renderSkybox.invoke(menu, mouseX, mouseY, partialTicks);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Title screen panorama: vanilla's renderSkybox failed", e);
        }
    }

    public static void drawGradient(GuiMainMenu menu, int left, int top, int right, int bottom, int startColor, int endColor) {
        ResourceLocation overlay = PanoramaRenderer.modern() ? PanoramaRenderer.overlay() : null;
        if (overlay != null) {
            if (startColor == GRADIENT_TOP) {
                PanoramaRenderer.drawOverlay(Minecraft.getMinecraft(), overlay, menu.width, menu.height);
            }
            return;
        }
        try {
            if (drawGradientRect == null) {
                drawGradientRect = ReflectionHelper.findMethod(Gui.class, "drawGradientRect", "func_73733_a",
                        int.class, int.class, int.class, int.class, int.class, int.class);
            }
            drawGradientRect.invoke(menu, left, top, right, bottom, startColor, endColor);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Title screen: vanilla's drawGradientRect failed", e);
        }
    }

    private static final DebugKeys.Key GAME_MODE_SWITCHER = new DebugKeys.Key(org.lwjgl.input.Keyboard.KEY_F4, "debug.gamemodes.help",
            com.canoestudio.retrofuturecore.presentation.versions.client.Look116Client::gameModeSwitcher);

    public static boolean processKeyF3(Minecraft mc, int key) {
        // 1.21.11's Debug key binds: a rebound combination's key stands for its default.
        key = DebugBindings.translate(key);
        if (key < 0) {
            return false;
        }
        List<Contribution> installed = Presentation.installed(com.canoestudio.retrofuturecore.presentation.LookArea.DEBUG);
        // 1.16's F3 + F4 as a single feature (Core 1.5.0): ON adds it at any look, OFF takes it away.
        Boolean switcher = key == org.lwjgl.input.Keyboard.KEY_F4
                ? com.canoestudio.retrofuturecore.presentation.Features.override(com.canoestudio.retrofuturecore.presentation.Feature.GAME_MODE_SWITCHER)
                : null;
        if (Boolean.FALSE.equals(switcher)) {
            return false;
        }
        if (switcher == null && !DebugKeys.changed(installed)) {
            return vanillaF3(mc, key);
        }
        Map<Integer, DebugKeys.Key> map = switcher == null ? DebugKeys.map(installed) : null;
        DebugKeys.Key k = switcher != null ? GAME_MODE_SWITCHER : map.get(key);
        if (k == null) {
            return false;
        }
        if (k.action != null) {
            Object before = mc.currentScreen;
            boolean handled = k.action.run();
            if (mc.currentScreen != null && mc.currentScreen != before) {
                openedScreen = mc.currentScreen;
                openedKey = key;
            }
            return handled;
        }
        if (key == DebugKeys.KEY_Q) {
            debugFeedback("debug.help.message");
            for (DebugKeys.Key line : map.values()) {
                if (line.helpKey != null) { // a key with no help line (1.20.2's F3 + 1, 2 and 3)
                    mc.ingameGUI.getChatGUI().printChatMessage(new TextComponentTranslation(line.helpKey));
                }
            }
            return true;
        }
        return vanillaF3(mc, key);
    }

    static boolean ownedByOpenedScreen(Object screen, int key) {
        return screen != null && screen == openedScreen && key == openedKey;
    }

    private static boolean vanillaF3(Minecraft mc, int key) {
        try {
            if (processKeyF3 == null) {
                processKeyF3 = ReflectionHelper.findMethod(Minecraft.class, "processKeyF3", "func_184122_c", int.class);
            }
            return (Boolean) processKeyF3.invoke(mc, key);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("F3 keys: vanilla's processKeyF3 failed", e);
            return false;
        }
    }

    // ---- P26 to P30 (since Core 1.3.0) ----

    public static void cloudsBegin() {
        RenderOptions.cloudsBegin();
    }

    public static void recipeToastIcon(net.minecraft.client.gui.toasts.GuiToast toasts) {
        if (!com.canoestudio.retrofuturecore.presentation.VanillaRevisions.recipeToastIcon()) {
            return;
        }
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.scale(0.6F, 0.6F, 1.0F);
        toasts.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(null, CRAFTING_TABLE, 3, 3);
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        recipeToastIcons++;
    }

    public static int recipeToastIcons;

    private static final net.minecraft.item.ItemStack CRAFTING_TABLE = new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.CRAFTING_TABLE);

    public static void recipeUnlocked(net.minecraft.client.gui.toasts.GuiToast toasts, net.minecraft.item.crafting.IRecipe recipe) {
        try {
            com.canoestudio.retrofuturecore.recipe.book.client.RecipeUnlockToast.addOrUpdate(toasts,
                    com.canoestudio.retrofuturecore.recipe.book.client.RecipeUnlockToast.CRAFTING_TABLE, recipe.getRecipeOutput());
            return;
        } catch (RuntimeException e) {
            RetroFutureCore.LOGGER.error("Recipe toast: Core's toast failed; vanilla's shows this recipe", e);
        }
        net.minecraft.client.gui.toasts.RecipeToast toast = toasts.getToast(net.minecraft.client.gui.toasts.RecipeToast.class,
                net.minecraft.client.gui.toasts.IToast.NO_TOKEN);
        if (toast == null) {
            toasts.add(new net.minecraft.client.gui.toasts.RecipeToast(recipe.getRecipeOutput()));
        } else {
            toast.addRecipeOutput(recipe.getRecipeOutput());
        }
    }

    public static boolean modernClouds(float partialTicks, double x, double y, double z) {
        return ModernClouds.render(partialTicks, x, y, z);
    }

    public static boolean modernLightmap(net.minecraft.client.renderer.EntityRenderer renderer, float partialTicks) {
        return ModernLightmap.update(renderer, partialTicks);
    }

    public static int cloudFast(int vanilla) {
        return RenderOptions.cloudFast(vanilla);
    }

    public static int cloudFancy(int vanilla) {
        return RenderOptions.cloudFancy(vanilla);
    }

    public static int weatherRadius(int vanilla) {
        return RenderOptions.weatherRadius(vanilla);
    }

    public static void chunkFadePre(net.minecraft.client.renderer.chunk.RenderChunk chunk) {
        RenderOptions.chunkPre(chunk);
    }

    public static void chunkFadeEnd() {
        RenderOptions.chunkLayerEnd();
    }

    public static void titleLogoRect(Gui gui, int x, int y, int u, int v, int w, int h) {
        TitleLogo.rect(gui, x, y, u, v, w, h);
    }

    public static void titleEdition(int x, int y, float u, float v, int w, int h, float tw, float th) {
        TitleLogo.edition(x, y, u, v, w, h, tw, th);
    }

    public static int splashX(int vanilla) {
        return TitleLogo.splashX(vanilla);
    }

    public static float splashY(float vanilla) {
        return TitleLogo.splashY(vanilla);
    }

    public static int debugModifierKey(int vanilla) {
        return DebugBindings.modifierKey(vanilla);
    }

    public static int debugOverlayKey(int vanilla) {
        return DebugBindings.overlayKey(vanilla);
    }

    public static int debugCrashKey(int vanilla) {
        return DebugBindings.crashKey(vanilla);
    }

    // ---- P24, P25: the sky ----

    @javax.annotation.Nullable
    public static float[] sunriseColors(@javax.annotation.Nullable float[] vanilla, float partialTicks) {
        net.minecraft.world.World world = net.minecraft.client.Minecraft.getMinecraft().world;
        return world == null ? vanilla : FogPipeline.sunriseColors(world.provider, world.getCelestialAngle(partialTicks), partialTicks, vanilla);
    }

    public static int cloudTicks(int vanilla) {
        return FogPipeline.cloudTicks(vanilla);
    }

    // ---- P22: menus without a world ----

    public static int menuFramerate(int vanilla) {
        return Presentation.isAtLeast(com.canoestudio.retrofuturecore.presentation.LookArea.MENUS, "1.21.2") ? 60 : vanilla;
    }

    // ---- P100: the world-loading wait ----

    public static long worldLoadWait(long vanilla) {
        return WorldLoadingScreen.drawsGrid() ? 16L : vanilla;
    }

    // ---- P23: the slot highlight ----

    public static volatile int spriteHighlights;

    public static void slotHighlight(net.minecraft.client.gui.inventory.GuiContainer gui, int left, int top, int right, int bottom,
                                     int startColor, int endColor) {
        String back = "textures/gui/sprites/container/slot_highlight_back.png";
        String front = "textures/gui/sprites/container/slot_highlight_front.png";
        if (!Presentation.isAtLeast(com.canoestudio.retrofuturecore.presentation.LookArea.INVENTORY, "1.21.2") || Presentation.asset(back) == null || Presentation.asset(front) == null) {
            net.minecraftforge.fml.client.config.GuiUtils.drawGradientRect(0, left, top, right, bottom, startColor, endColor);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        // vanilla turned depth testing off for its square; the back sprite is drawn at z 0, under the item's depth.
        net.minecraft.client.renderer.GlStateManager.enableDepth();
        net.minecraft.client.renderer.GlStateManager.depthMask(false);
        mc.getTextureManager().bindTexture(new ResourceLocation(back));
        Gui.drawModalRectWithCustomSizedTexture(left - 4, top - 4, 0.0F, 0.0F, 24, 24, 24.0F, 24.0F);
        net.minecraft.client.renderer.GlStateManager.depthMask(true);
        net.minecraft.client.renderer.GlStateManager.disableDepth();
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(0.0F, 0.0F, 300.0F);
        mc.getTextureManager().bindTexture(new ResourceLocation(front));
        Gui.drawModalRectWithCustomSizedTexture(left - 4, top - 4, 0.0F, 0.0F, 24, 24, 24.0F, 24.0F);
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        spriteHighlights++;
    }

    // ---- P12: button labels ----

    public static int buttonTextColor(int vanilla) {
        return com.canoestudio.retrofuturecore.presentation.VanillaRevisions.buttonTextColor(vanilla);
    }

    // ---- P61, P62: text fields and sliders ----

    public static int textFieldFrame(net.minecraft.client.gui.GuiTextField field, int vanilla) {
        return field.isFocused() && com.canoestudio.retrofuturecore.presentation.VanillaRevisions.textFieldFocusFrame() ? 0xFFFFFFFF : vanilla;
    }

    public static int sliderHandleRow(net.minecraft.client.gui.GuiButton slider, int vanilla) {
        return slider.isMouseOver() && com.canoestudio.retrofuturecore.presentation.VanillaRevisions.sliderHandleHover() ? 86 : vanilla;
    }

    // ---- P13, P14: the chat ----

    public static void drawChat(net.minecraft.client.gui.GuiNewChat chat, int updateCounter) {
        if (ChatRenderer.active()) {
            ChatRenderer.draw(chat, updateCounter);
        } else {
            chat.drawChat(updateCounter);
        }
    }

    @javax.annotation.Nullable
    public static net.minecraft.util.text.ITextComponent chatComponent(net.minecraft.client.gui.GuiNewChat chat, int mouseX, int mouseY) {
        if (ChatRenderer.active()) {
            return ChatRenderer.componentAt(chat, mouseX, mouseY);
        }
        return chat.getChatComponent(mouseX, mouseY);
    }

    public static int chatBoxColor(int vanilla) {
        return ChatRenderer.boxColor(vanilla);
    }

    // ---- P15, P16: sky and clouds ----

    public static net.minecraft.util.math.Vec3d skyColor(net.minecraft.util.math.Vec3d vanilla, float partialTicks) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        net.minecraft.entity.Entity entity = mc.getRenderViewEntity();
        return mc.world == null || entity == null ? vanilla : FogPipeline.skyColor(mc.world, entity, partialTicks, vanilla);
    }

    public static float cloudHeight(float vanilla) {
        net.minecraft.world.World world = net.minecraft.client.Minecraft.getMinecraft().world;
        return world == null ? vanilla : FogPipeline.cloudHeight(world.provider, vanilla);
    }

    public static double cloudLayer(double vanilla) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.world == null || !FogPipeline.movesClouds()) {
            return vanilla;
        }
        return cloudHeight(mc.world.provider.getCloudHeight());
    }

    // ---- P31: 1.20.5's menu backgrounds (MenuBackground) ----

    public static void menuDirt(net.minecraft.client.renderer.Tessellator tessellator) {
        MenuBackground.dirt(tessellator);
    }

    public static void menuWorldGradient(net.minecraft.client.gui.GuiScreen screen, int left, int top, int right, int bottom,
            int from, int to) {
        MenuBackground.worldGradient(screen, left, top, right, bottom, from, to);
    }

    public static void listBackground(net.minecraft.client.gui.GuiSlot slot, net.minecraft.client.renderer.Tessellator tessellator) {
        MenuBackground.listBackground(slot, tessellator);
    }

    public static void listOverlay(net.minecraft.client.gui.GuiSlot slot, int startY, int endY, int startAlpha, int endAlpha) {
        MenuBackground.listOverlay(slot, startY, endY, startAlpha, endAlpha);
    }

    public static int listMaxScroll(net.minecraft.client.gui.GuiSlot slot) {
        return MenuBackground.listMaxScroll(slot);
    }

    // ---- P32: 1.20.2's Narrator Hotkey ----

    public static volatile int narratorHotkeyBlocked;

    public static boolean narratorCtrl() {
        boolean ctrl = net.minecraft.client.gui.GuiScreen.isCtrlKeyDown();
        if (ctrl && !narratorHotkeyOn()) {
            narratorHotkeyBlocked++;
            return false;
        }
        return ctrl;
    }

    public static boolean narratorHotkeyOn() {
        return !Presentation.NARRATOR_HOTKEY.isShown() || Presentation.NARRATOR_HOTKEY.get();
    }

    public static void debugFeedback(String key, Object... args) {
        Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(new TextComponentString("")
                .appendSibling(new TextComponentTranslation("debug.prefix").setStyle(new Style().setColor(TextFormatting.YELLOW).setBold(true)))
                .appendText(" ").appendSibling(new TextComponentTranslation(key, args)));
    }

    public static void modListHeader() {
        net.minecraft.client.renderer.GlStateManager.resetColor();
        net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    // ---- Since Core 1.4.5: P57 to P60 ----

    public static void inventoryEffects(net.minecraft.client.renderer.InventoryEffectRenderer gui) {
        InventoryEffects.draw(gui);
    }

    // ---- Since Core 1.5.0: P78 ----

    public static void inventoryPreview(int posX, int posY, int scale, float mouseX, float mouseY, net.minecraft.entity.EntityLivingBase entity) {
        InventoryPreview.survival(posX, posY, scale, mouseX, mouseY, entity);
    }

    public static void creativePreview(int posX, int posY, int scale, float mouseX, float mouseY, net.minecraft.entity.EntityLivingBase entity) {
        InventoryPreview.creative(posX, posY, scale, mouseX, mouseY, entity);
    }

    public static void recipeSearchBox(net.minecraft.client.gui.GuiTextField box) {
        RecipeBookLook.drawSearchBox(box);
    }

    public static volatile int subtitleBoxes;

    public static int subtitleBoxColor(int vanilla) {
        subtitleBoxes++;
        return ChatRenderer.boxColor(vanilla);
    }

    public static void profilerPie(Minecraft mc, long elapsed) {
        FrameCharts.profilerPie(mc, elapsed);
    }
}
