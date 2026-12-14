package com.canoestudio.retrofuturetrailsandtales.lookfeel.client;

import com.canoestudio.retrofuturecore.pose.client.PlayerModelHook;
import com.canoestudio.retrofuturecore.pose.client.PoseClient;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ItemBrush;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class BrushPose implements PlayerModelHook {

    private static final float PI = (float) Math.PI;

    public static volatile int brushPosed;

    public static void register() {
        PoseClient.addModelHook(new BrushPose());
    }

    @Override
    public void apply(ModelBiped model, EntityPlayer player) {
        if (player.isHandActive() && player.getActiveItemStack().getItem() instanceof ItemBrush) {
            EnumHandSide side = player.getActiveHand() == EnumHand.MAIN_HAND ? player.getPrimaryHand() : player.getPrimaryHand().opposite();
            ModelRenderer arm = side == EnumHandSide.RIGHT ? model.bipedRightArm : model.bipedLeftArm;
            ModelBiped.ArmPose pose = side == EnumHandSide.RIGHT ? model.rightArmPose : model.leftArmPose;
            if (pose == ModelBiped.ArmPose.ITEM) {
                arm.rotateAngleX += -PI / 5.0F + PI / 10.0F;
                arm.rotateAngleY = 0.0F;
                brushPosed++;
            }
        }
    }
}
