package com.canoestudio.retrofutureupdateaquatic.mechanics;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The text shown when hovering an advancement's name in chat ("has made the advancement [...]") is all in the
 * advancement's color, its description included: green, or dark purple for a challenge (1.13-pre7; 1.14.4's
 * {@code Advancement} constructor applies the frame's color to the title and appends the description to it, where
 * 1.12.2 colored the title only).
 *
 * <p>Each loaded advancement's name keeps its hover event object's place; its text is replaced. Advancements load
 * again on {@code /reload}, so each server tick checks whether the root of the story tab is still the one edited.
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class AdvancementHover {

    static final ResourceLocation PROBE = new ResourceLocation("minecraft", "story/root");

    private static Advancement edited;

    private AdvancementHover() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !ModConfig.mechanics.advancementColors) {
            return;
        }
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null || server.getAdvancementManager() == null) {
            return;
        }
        Advancement probe = server.getAdvancementManager().getAdvancement(PROBE);
        if (probe == null || probe == edited) {
            return;
        }
        edited = probe;
        for (Advancement a : server.getAdvancementManager().getAdvancements()) {
            recolor(a);
        }
    }

    /** @return the 1.13 hover text of an advancement with a display, or null */
    public static ITextComponent hover(DisplayInfo display) {
        ITextComponent text = display.getTitle().createCopy();
        text.getStyle().setColor(display.getFrame().getFormat());
        text.appendText("\n");
        text.appendSibling(display.getDescription());
        return text;
    }

    static void recolor(Advancement advancement) {
        DisplayInfo display = advancement.getDisplay();
        if (display == null) {
            return;
        }
        set(advancement.getDisplayText(), display);
    }

    /** Walks the parts themselves (a text component's iterator gives copies). */
    private static boolean set(ITextComponent part, DisplayInfo display) {
        HoverEvent hover = part.getStyle().getHoverEvent();
        if (hover != null && hover.getAction() == HoverEvent.Action.SHOW_TEXT) {
            part.getStyle().setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover(display)));
            return true;
        }
        for (ITextComponent sibling : part.getSiblings()) {
            if (set(sibling, display)) {
                return true;
            }
        }
        return false;
    }
}
