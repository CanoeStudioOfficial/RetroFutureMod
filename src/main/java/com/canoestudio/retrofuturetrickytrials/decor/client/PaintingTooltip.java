package com.canoestudio.retrofuturetrickytrials.decor.client;

import com.canoestudio.retrofuturecore.mcfunction.text.Texts;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.decor.DecorContent;
import com.canoestudio.retrofuturetrickytrials.decor.PaintingItems;

import com.google.gson.JsonElement;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 1.19.4's painting tooltip ({@code HangingEntityItem.appendHoverText}): a painting with a variant shows its title in
 * yellow, its author in gray and its size; a random one shows "Random variant" in gray, in creative only.
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID, value = Side.CLIENT)
public final class PaintingTooltip {

    private PaintingTooltip() {
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (!DecorContent.enabled() || event.getItemStack().getItem() != Items.PAINTING) {
            return;
        }
        List<String> lines = event.getToolTip();
        int at = Math.min(1, lines.size());
        PaintingItems.Entry entry = PaintingItems.of(event.getItemStack());
        if (entry == null) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player != null && mc.player.capabilities.isCreativeMode) {
                lines.add(at, TextFormatting.GRAY + I18n.format("painting.random"));
            }
            return;
        }
        String title = text(entry, true);
        String author = text(entry, false);
        if (title != null) {
            lines.add(at++, title);
        }
        if (author != null) {
            lines.add(at++, author);
        }
        lines.add(at, I18n.format("painting.dimensions", entry.width, entry.height));
    }

    /**
     * A painting's title or author line. A data pack's file writes its own as a text component (1.21.5), colors and
     * all; one that writes none has the key of its id ({@code painting.<namespace>.<path>.title}, 1.19.4 to 1.21.4).
     *
     * @return the line, or null for a pack's painting that names none
     */
    @Nullable
    public static String text(PaintingItems.Entry entry, boolean title) {
        JsonElement written = entry.variant == null ? null : title ? entry.variant.title : entry.variant.author;
        if (written != null) {
            String s = Texts.build(written).getFormattedText();
            return s.isEmpty() ? null : s;
        }
        String id = entry.name.indexOf(':') < 0 ? "minecraft:" + entry.name : entry.name;
        String key = "painting." + id.replace(':', '.').replace('/', '.') + (title ? ".title" : ".author");
        if (!id.startsWith("minecraft:") && !I18n.hasKey(key)) {
            return null;
        }
        return (title ? TextFormatting.YELLOW : TextFormatting.GRAY) + I18n.format(key);
    }
}
