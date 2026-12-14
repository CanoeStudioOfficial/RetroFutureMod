package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.block.TileEntityBell;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class TileEntityBellRenderer extends TileEntitySpecialRenderer<TileEntityBell> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("retrofuturevillageandpillage", "textures/blocks/bell_body.png");

    private final BellModel model = new BellModel();

    @Override
    public void render(TileEntityBell bell, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        float swing = bell.isRinging() ? bell.ringTicks() + partialTicks : 0.0F;

        // Decaying sine: quick at first, settling toward nothing. Zero while at rest, so a still
        // bell hangs exactly straight rather than a hair off.
        float amount = swing > 0.0F
                ? MathHelper.sin(swing / (float) Math.PI) / (4.0F + swing / 3.0F)
                : 0.0F;

        // A bell struck from the north swings north-south, one struck from the east swings
        // east-west - so the axis is the one the strike came along.
        EnumFacing struck = bell.struckFrom();
        float rotateX = 0.0F;
        float rotateZ = 0.0F;

        switch (struck) {
            case NORTH: rotateX = -amount; break;
            case SOUTH: rotateX = amount; break;
            case EAST: rotateZ = -amount; break;
            case WEST: rotateZ = amount; break;
            default: break;
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        bindTexture(TEXTURE);

        this.model.render(rotateX, rotateZ);

        GlStateManager.popMatrix();
    }

    private static class BellModel extends ModelBase {

        private final ModelRenderer body;

        BellModel() {
            this.textureWidth = 32;
            this.textureHeight = 32;

            this.body = new ModelRenderer(this, 0, 0);
            this.body.addBox(-3.0F, -6.0F, -3.0F, 6, 7, 6);
            this.body.setRotationPoint(8.0F, 12.0F, 8.0F);

            ModelRenderer lip = new ModelRenderer(this, 0, 13);
            lip.addBox(4.0F, 4.0F, 4.0F, 8, 2, 8);
            lip.setRotationPoint(-8.0F, -12.0F, -8.0F);

            this.body.addChild(lip);
        }

        void render(float rotateX, float rotateZ) {
            this.body.rotateAngleX = rotateX;
            this.body.rotateAngleZ = rotateZ;
            this.body.render(0.0625F);
        }
    }
}
