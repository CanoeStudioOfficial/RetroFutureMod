package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.option.CycleOption;
import com.canoestudio.retrofuturecore.presentation.option.PresentationOption;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import com.canoestudio.retrofuturecore.presentation.option.ToggleOption;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class OptionWidgets {

    public static final int FIRST_ID = 0x5BC000;
    private static int nextId = FIRST_ID;

    private OptionWidgets() {
    }

    static synchronized int nextId() {
        return nextId++;
    }

    public static GuiButton create(PresentationOption option, int x, int y) {
        GuiButton b;
        if (option instanceof SliderOption) {
            b = new Slider((SliderOption) option, x, y);
        } else if (option instanceof CycleOption) {
            b = new Cycle((CycleOption) option, x, y);
        } else if (option instanceof ToggleOption) {
            b = new Toggle((ToggleOption) option, x, y);
        } else {
            throw new IllegalArgumentException("no button for " + option.getClass().getName());
        }
        // Greyed out, as vanilla's inactive widgets (PresentationOption.activeWhen).
        b.enabled = option.isActive();
        return b;
    }

    public interface OptionButton {
        PresentationOption option();

        void refresh();
    }

    public static String label(SliderOption option) {
        if (option.wholeKey() != null) {
            if (option.isZero() && option.wholeZeroKey() != null) {
                return I18n.format(option.wholeZeroKey());
            }
            return I18n.format(option.wholeKey(), option.valueText());
        }
        String value;
        if (option.isZero() && option.zeroKey() != null) {
            value = I18n.format(option.zeroKey());
        } else {
            value = option.valueKey() != null ? I18n.format(option.valueKey(), option.valueText()) : option.valueText();
        }
        return I18n.format(option.labelKey()) + ": " + value;
    }

    public static class Action extends GuiButton {
        final Runnable action;

        public Action(int x, int y, int width, String text, Runnable action) {
            super(nextId(), x, y, width, 20, text);
            this.action = action;
        }

        void press() {
            this.action.run();
        }
    }

    static final class Toggle extends GuiButton implements OptionButton {
        private final ToggleOption option;

        Toggle(ToggleOption option, int x, int y) {
            super(nextId(), x, y, 150, 20, "");
            this.option = option;
            refresh();
        }

        @Override
        public PresentationOption option() {
            return this.option;
        }

        @Override
        public void refresh() {
            this.displayString = I18n.format(this.option.labelKey()) + ": " + I18n.format(this.option.get() ? "options.on" : "options.off");
        }

        @Override
        public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
            if (super.mousePressed(mc, mouseX, mouseY)) {
                this.option.set(!this.option.get());
                refresh();
                return true;
            }
            return false;
        }
    }

    static final class Cycle extends GuiButton implements OptionButton {
        private final CycleOption option;

        Cycle(CycleOption option, int x, int y) {
            super(nextId(), x, y, 150, 20, "");
            this.option = option;
            refresh();
        }

        @Override
        public PresentationOption option() {
            return this.option;
        }

        @Override
        public void refresh() {
            this.displayString = I18n.format(this.option.labelKey()) + ": " + I18n.format(this.option.valueKey());
        }

        @Override
        public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
            if (super.mousePressed(mc, mouseX, mouseY)) {
                this.option.cycle(GuiScreen.isShiftKeyDown());
                refresh();
                return true;
            }
            return false;
        }
    }

    static final class Slider extends GuiButton implements OptionButton {
        private final SliderOption option;
        private boolean dragging;
        private double dragFraction;

        Slider(SliderOption option, int x, int y) {
            super(nextId(), x, y, 150, 20, "");
            this.option = option;
            refresh();
        }

        @Override
        public PresentationOption option() {
            return this.option;
        }

        @Override
        public void refresh() {
            this.displayString = label(this.option);
        }

        @Override
        protected int getHoverState(boolean mouseOver) {
            return 0;
        }

        @Override
        protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
            if (this.visible) {
                if (this.dragging) {
                    this.dragFraction = Math.max(0.0, Math.min(1.0, (double) (mouseX - (this.x + 4)) / (double) (this.width - 8)));
                    this.option.setFraction(this.dragFraction);
                    refresh();
                }
                mc.getTextureManager().bindTexture(BUTTON_TEXTURES);
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                double at = this.dragging && snapsOnRelease() ? this.dragFraction : this.option.fraction();
                int knob = this.x + (int) (at * (double) (this.width - 8));
                drawTexturedModalRect(knob, this.y, 0, PresentationHooks.sliderHandleRow(this, 66), 4, 20);
                drawTexturedModalRect(knob + 4, this.y, 196, PresentationHooks.sliderHandleRow(this, 66), 4, 20);
            }
        }

        @Override
        public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
            if (super.mousePressed(mc, mouseX, mouseY)) {
                this.dragFraction = Math.max(0.0, Math.min(1.0, (double) (mouseX - (this.x + 4)) / (double) (this.width - 8)));
                this.option.setFraction(this.dragFraction);
                refresh();
                this.dragging = true;
                return true;
            }
            return false;
        }

        @Override
        public void mouseReleased(int mouseX, int mouseY) {
            this.dragging = false;
        }

        static boolean snapsOnRelease() {
            return com.canoestudio.retrofuturecore.presentation.Presentation.isAtLeast(com.canoestudio.retrofuturecore.presentation.LookArea.OPTIONS, "1.21.11");
        }
    }
}
