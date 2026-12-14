package com.canoestudio.retrofutureupdateaquatic.trident.client;

import com.canoestudio.retrofutureupdateaquatic.trident.ItemTrident;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;

public final class TridentPoses {

    public static boolean playersRaiseArm;

    private TridentPoses() {
    }

    public static EnumHandSide throwingSide(EntityLivingBase entity) {
        if (!entity.isHandActive() || !(entity.getActiveItemStack().getItem() instanceof ItemTrident)) {
            return null;
        }
        EnumHandSide main = entity.getPrimaryHand();
        return entity.getActiveHand() == EnumHand.MAIN_HAND ? main : main.opposite();
    }

    public static void apply(ModelBiped model, EntityLivingBase entity) {
        EnumHandSide side = throwingSide(entity);
        if (side != null) {
            raise(side == EnumHandSide.RIGHT ? model.bipedRightArm : model.bipedLeftArm);
        }
    }

    static void raise(ModelRenderer arm) {
        arm.rotateAngleX = arm.rotateAngleX * 0.5F - (float) Math.PI;
        arm.rotateAngleY = 0.0F;
    }
}
