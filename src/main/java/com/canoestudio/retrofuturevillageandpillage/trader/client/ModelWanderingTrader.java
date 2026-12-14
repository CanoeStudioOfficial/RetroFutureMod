package com.canoestudio.retrofuturevillageandpillage.trader.client;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelVillager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ModelWanderingTrader extends ModelVillager {

    public ModelWanderingTrader() {
        super(0.0F, 0.0F, 64, 64);

        ModelRenderer hat = new ModelRenderer(this).setTextureSize(64, 64);
        hat.setTextureOffset(32, 0).addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8, 0.5F);

        ModelRenderer rim = new ModelRenderer(this).setTextureSize(64, 64);
        rim.setTextureOffset(30, 47).addBox(-8.0F, -8.0F, -6.0F, 16, 16, 1, 0.0F);
        rim.rotateAngleX = (float) -Math.PI / 2.0F;
        hat.addChild(rim);

        this.villagerHead.addChild(hat);
    }
}
