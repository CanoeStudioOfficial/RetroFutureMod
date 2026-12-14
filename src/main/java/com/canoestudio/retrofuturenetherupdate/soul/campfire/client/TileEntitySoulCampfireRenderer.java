package com.canoestudio.retrofuturenetherupdate.soul.campfire.client;

import com.canoestudio.retrofuturenetherupdate.soul.campfire.BlockSoulCampfire;
import com.canoestudio.retrofuturenetherupdate.soul.campfire.TileEntitySoulCampfire;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class TileEntitySoulCampfireRenderer extends TileEntitySpecialRenderer<TileEntitySoulCampfire> {

    @Override
    public void render(TileEntitySoulCampfire tile, double x, double y, double z, float partialTicks, int destroyStage,
                       float alpha) {
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (!(state.getBlock() instanceof BlockSoulCampfire)) {
            return;
        }
        EnumFacing facing = state.getValue(BlockSoulCampfire.FACING);
        NonNullList<ItemStack> items = tile.items();
        RenderHelper.enableStandardItemLighting();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            EnumFacing side = TileEntitySoulCampfire.slotDirection(facing, i);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5D, y + 0.44921875D, z + 0.5D);
            GlStateManager.rotate(-side.getHorizontalAngle(), 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.translate(-0.3125D, -0.3125D, 0.0D);
            GlStateManager.scale(0.375F, 0.375F, 0.375F);
            Minecraft.getMinecraft().getRenderItem().renderItem(stack, ItemCameraTransforms.TransformType.FIXED);
            GlStateManager.popMatrix();
        }
    }
}
