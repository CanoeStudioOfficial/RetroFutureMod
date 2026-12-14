package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.OrderedSteps;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

@SideOnly(Side.CLIENT)
public final class DebugText {

    public interface Step {
        void edit(Lines lines);
    }

    public static final class Lines {
        public final List<String> left;
        public final List<String> right;
        public final Minecraft mc;
        public final float partialTicks;

        public Lines(List<String> left, List<String> right, Minecraft mc, float partialTicks) {
            this.left = left;
            this.right = right;
            this.mc = mc;
            this.partialTicks = partialTicks;
        }

        public static int find(List<String> column, String prefix) {
            for (int i = 0; i < column.size(); i++) {
                String s = column.get(i);
                if (s != null && s.startsWith(prefix)) {
                    return i;
                }
            }
            return -1;
        }

        public void replaceLeft(int i, java.util.function.UnaryOperator<String> change) {
            if (i >= 0 && i < this.left.size() && this.left.get(i) != null) {
                this.left.set(i, change.apply(this.left.get(i)));
            }
        }
    }

    private static final OrderedSteps<Step> STEPS = new OrderedSteps<Step>(com.canoestudio.retrofuturecore.presentation.LookArea.DEBUG);
    public static volatile int frames;

    private DebugText() {
    }

    public static void add(String version, String name, Step step) {
        STEPS.add(version, name, step);
    }

    public static OrderedSteps<Step> steps() {
        return STEPS;
    }

    public static void apply(Lines lines) {
        for (Step s : STEPS.steps()) {
            s.edit(lines);
        }
    }

    public static final class Events {
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onText(RenderGameOverlayEvent.Text event) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.gameSettings.showDebugInfo && !STEPS.steps().isEmpty()) {
                apply(new Lines(event.getLeft(), event.getRight(), mc, event.getPartialTicks()));
                frames++;
            }
            // 1.21.9: only the parts that are on (and the Always ones with F3 hidden), before other mods add theirs.
            if (DebugEntries.active()) {
                DebugScreen.text(event);
            }
        }
    }
}
