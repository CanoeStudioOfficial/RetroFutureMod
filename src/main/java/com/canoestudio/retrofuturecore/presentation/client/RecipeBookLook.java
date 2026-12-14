package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@SideOnly(Side.CLIENT)
public final class RecipeBookLook {

    private static final Set<GuiTextField> RAISED = Collections.newSetFromMap(new WeakHashMap<GuiTextField, Boolean>());

    public static volatile int hints;
    public static volatile int[] lastBox;

    private RecipeBookLook() {
    }

    public static void drawSearchBox(GuiTextField box) {
        if (VanillaRevisions.recipeSearchBoxRaised() && RAISED.add(box)) {
            box.y -= 1;
            box.width += 1;
        }
        box.drawTextBox();
        lastBox = new int[] {box.x, box.y, box.width};
        if (VanillaRevisions.recipeSearchHint() && box.getVisible() && !box.isFocused() && box.getText().isEmpty()) {
            Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(
                    TextFormatting.GRAY.toString() + TextFormatting.ITALIC + I18n.format("gui.recipebook.search_hint"), box.x, box.y, 0xFFFFFF);
            hints++;
        }
    }

    public static boolean magnifierClick(GuiTextField box, int mouseX, int mouseY) {
        if (!VanillaRevisions.recipeMagnifier() || box == null || !box.getVisible()) {
            return false;
        }
        int left = box.x - 25 + 8;
        if (mouseX >= left && mouseX < left + 25 && mouseY >= box.y && mouseY < box.y + box.height) {
            box.setFocused(true);
            magnifierClicks++;
            return true;
        }
        return false;
    }

    public static volatile int magnifierClicks;

    private static java.lang.reflect.Field searchBar;

    @javax.annotation.Nullable
    public static GuiTextField searchBox(net.minecraft.client.gui.recipebook.GuiRecipeBook book) {
        try {
            if (searchBar == null) {
                searchBar = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(net.minecraft.client.gui.recipebook.GuiRecipeBook.class,
                        "searchBar", "field_193962_q");
            }
            return (GuiTextField) searchBar.get(book);
        } catch (Exception e) {
            return null;
        }
    }

    public static final class Events {
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void onMouse(net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent.Pre event) {
            if (!org.lwjgl.input.Mouse.getEventButtonState() || org.lwjgl.input.Mouse.getEventButton() != 0
                    || !(event.getGui() instanceof net.minecraft.client.gui.recipebook.IRecipeShownListener)) {
                return;
            }
            net.minecraft.client.gui.recipebook.GuiRecipeBook book = ((net.minecraft.client.gui.recipebook.IRecipeShownListener) event.getGui()).func_194310_f();
            if (book == null || !book.isVisible()) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            net.minecraft.client.gui.GuiScreen gui = event.getGui();
            int x = org.lwjgl.input.Mouse.getEventX() * gui.width / mc.displayWidth;
            int y = gui.height - org.lwjgl.input.Mouse.getEventY() * gui.height / mc.displayHeight - 1;
            if (magnifierClick(searchBox(book), x, y)) {
                event.setCanceled(true);
            }
        }
    }
}
