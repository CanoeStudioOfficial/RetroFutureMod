package com.canoestudio.retrofuturecore.presentation.versions.look121.client;

import com.canoestudio.retrofuturecore.presentation.versions.look121.Rarities;

import net.minecraft.item.EnumRarity;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ItemRarityTooltips {

    @SubscribeEvent(priority = EventPriority.LOW)
    public void tooltip(ItemTooltipEvent event) {
        if (event.getToolTip().isEmpty() || !com.canoestudio.retrofuturecore.presentation.Features.on(com.canoestudio.retrofuturecore.presentation.Feature.ITEM_RARITY_TOOLTIPS)) {
            return;
        }
        EnumRarity rarity = Rarities.of(event.getItemStack());
        if (rarity == null || rarity == event.getItemStack().getRarity()) {
            return;
        }
        event.getToolTip().set(0, rarity.color + event.getToolTip().get(0));
    }
}
