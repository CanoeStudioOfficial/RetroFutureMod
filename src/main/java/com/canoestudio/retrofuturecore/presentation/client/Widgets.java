package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class Widgets {

    static final String CHECKBOX = "textures/gui/sprites/widget/checkbox.png";
    static final String CHECKBOX_SELECTED = "textures/gui/sprites/widget/checkbox_selected.png";
    static final String CHECKBOX_HIGHLIGHTED = "textures/gui/sprites/widget/checkbox_highlighted.png";
    static final String CHECKBOX_SELECTED_HIGHLIGHTED = "textures/gui/sprites/widget/checkbox_selected_highlighted.png";

    public static final int BOX = 9 + 8;

    public static volatile int checkboxFrames;

    private Widgets() {
    }

    public static boolean spriteCheckbox() {
        return VanillaRevisions.checkboxSprites() && Presentation.asset(CHECKBOX) != null && Presentation.asset(CHECKBOX_SELECTED) != null
                && Presentation.asset(CHECKBOX_HIGHLIGHTED) != null && Presentation.asset(CHECKBOX_SELECTED_HIGHLIGHTED) != null;
    }

    static boolean drawCheckbox(GuiButton b, Minecraft mc, int mouseX, int mouseY, boolean selected, boolean focused) {
        if (!spriteCheckbox()) {
            return false;
        }
        b.height = BOX;
        b.width = BOX + 4 + mc.fontRenderer.getStringWidth(b.displayString);
        String sprite = selected ? (focused ? CHECKBOX_SELECTED_HIGHLIGHTED : CHECKBOX_SELECTED) : (focused ? CHECKBOX_HIGHLIGHTED : CHECKBOX);
        mc.getTextureManager().bindTexture(new ResourceLocation(sprite));
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        Gui.drawScaledCustomSizeModalRect(b.x, b.y, 0.0F, 0.0F, 20, 20, BOX, BOX, 20.0F, 20.0F);
        mc.fontRenderer.drawStringWithShadow(b.displayString, b.x + BOX + 4, b.y + BOX / 2 - 9 / 2, 0xFFFFFF);
        checkboxFrames++;
        return true;
    }
}
