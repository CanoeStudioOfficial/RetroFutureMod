package com.canoestudio.retrofuturevillageandpillage.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelVillager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class VillagerHat {

    private static final ModelBase OWNER = new ModelBase() {
    };

    private static final ModelRenderer HAT;

    static {
        OWNER.textureWidth = 64;
        OWNER.textureHeight = 64;

        HAT = new ModelRenderer(OWNER).setTextureSize(64, 64);
        HAT.setTextureOffset(32, 0).addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8, 0.5F);

        ModelRenderer rim = new ModelRenderer(OWNER).setTextureSize(64, 64);
        rim.setTextureOffset(30, 47).addBox(-8.0F, -8.0F, -6.0F, 16, 16, 1, 0.0F);
        rim.rotateAngleX = (float) -Math.PI / 2.0F;
        HAT.addChild(rim);
    }

    private VillagerHat() {
    }

    static void render(ModelBase model, float scale) {
        if (!(model instanceof ModelVillager)) {
            return;
        }
        ModelRenderer head = ((ModelVillager) model).villagerHead;
        if (head == null || !head.showModel || head.isHidden) {
            return;
        }
        HAT.rotationPointX = head.rotationPointX;
        HAT.rotationPointY = head.rotationPointY;
        HAT.rotationPointZ = head.rotationPointZ;
        HAT.rotateAngleX = head.rotateAngleX;
        HAT.rotateAngleY = head.rotateAngleY;
        HAT.rotateAngleZ = head.rotateAngleZ;
        HAT.offsetX = head.offsetX;
        HAT.offsetY = head.offsetY;
        HAT.offsetZ = head.offsetZ;
        HAT.render(scale);
    }
}
