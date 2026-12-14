package com.canoestudio.retrofutureupdateaquatic.blocks.client;

import com.canoestudio.retrofutureupdateaquatic.blocks.TileEntityUndyedShulkerBox;

import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.item.ItemStack;

public final class UndyedShulkerBoxItemRenderer extends TileEntityItemStackRenderer {

    private final TileEntityUndyedShulkerBox box = new TileEntityUndyedShulkerBox();

    @Override
    public void renderByItem(ItemStack stack) {
        renderByItem(stack, 1.0F);
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        TileEntityRendererDispatcher.instance.render(this.box, 0.0D, 0.0D, 0.0D, 0.0F, partialTicks);
    }
}
