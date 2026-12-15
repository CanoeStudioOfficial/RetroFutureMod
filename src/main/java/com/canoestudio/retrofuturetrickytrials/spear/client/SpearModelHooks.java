package com.canoestudio.retrofuturetrickytrials.spear.client;

import com.canoestudio.retrofuturetrickytrials.spear.ItemSpear;
import com.canoestudio.retrofuturetrickytrials.spear.SpearContent;
import com.canoestudio.retrofuturetrickytrials.spear.SpearPoseMath;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.model.ModelZombieVillager;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;

public final class SpearModelHooks {

    private static ModelBiped stashedModel;
    private static float stashedSwing;
    private static ModelBiped entityModel;
    private static Entity entityStash;
    private static ModelBiped zombieModel;
    private static final float[] zombieArms = new float[6];

    private SpearModelHooks() {
    }

    private static boolean active() {
        return SpearContent.enabled();
    }

    public static void pre(ModelBiped model, Entity entity) {
        entityModel = model;
        entityStash = entity;
        stashedModel = null;
        if (!active() || !(entity instanceof EntityLivingBase) || model.swingProgress <= 0.0F) {
            return;
        }
        EntityLivingBase living = (EntityLivingBase) entity;
        EnumHand hand = living.swingingHand == null ? EnumHand.MAIN_HAND : living.swingingHand;
        if (living.getHeldItem(hand).getItem() instanceof ItemSpear) {
            stashedModel = model;
            stashedSwing = model.swingProgress;
            model.swingProgress = 0.0F;
        }
    }

    public static void post(ModelBiped model) {
        Entity entity = entityModel == model ? entityStash : null;
        entityModel = null;
        entityStash = null;
        if (!active() || !(entity instanceof EntityLivingBase)) {
            return;
        }
        EntityLivingBase living = (EntityLivingBase) entity;
        boolean player = living instanceof EntityPlayer;
        boolean zombie = model instanceof ModelZombie || model instanceof ModelZombieVillager;
        boolean any = false;
        boolean posedRight = false;
        boolean posedLeft = false;
        for (EnumHand hand : EnumHand.values()) {
            ItemStack stack = living.getHeldItem(hand);
            ItemStack other = living.getHeldItem(hand == EnumHand.MAIN_HAND ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND);
            boolean charging = living.isHandActive() && living.getActiveHand() == hand && stack.getItem() instanceof ItemSpear;
            if (!SpearPoseMath.spearArm(player, stack.getItem() instanceof ItemSpear, zombie, other.getItem() instanceof ItemSpear)) {
                continue;
            }
            ItemStack spear = stack.getItem() instanceof ItemSpear ? stack : other;
            boolean right = side(living, hand) == EnumHandSide.RIGHT;
            SpearPoses.thirdPersonHandUse(right ? model.bipedRightArm : model.bipedLeftArm, model.bipedHead, right,
                    ((ItemSpear) spear.getItem()).getTier(), charging ? living.getItemInUseMaxCount() : 0.0F, living.isElytraFlying());
            any = true;
            posedRight |= right;
            posedLeft |= !right;
        }
        if (stashedModel == model) {
            stashedModel = null;
            model.swingProgress = stashedSwing;
            EnumHand hand = living.swingingHand == null ? EnumHand.MAIN_HAND : living.swingingHand;
            boolean right = side(living, hand) == EnumHandSide.RIGHT;
            ModelRenderer arm = right ? model.bipedRightArm : model.bipedLeftArm;
            SpearPoses.thirdPersonAttackHand(arm, stashedSwing);
            posedRight |= right;
            posedLeft |= !right;
        }
        if (posedRight || posedLeft) {
            // Mo' Bends draws its own parts from quaternions, not these angles.
            MoBendsCompat.pose(model, living, posedRight, posedLeft);
        }
        if (zombie && any) {
            // 1.21.11's zombies skip their arms-out pose while holding a spear; 1.12.2's set it after this returns.
            zombieModel = model;
            zombieArms[0] = model.bipedRightArm.rotateAngleX;
            zombieArms[1] = model.bipedRightArm.rotateAngleY;
            zombieArms[2] = model.bipedRightArm.rotateAngleZ;
            zombieArms[3] = model.bipedLeftArm.rotateAngleX;
            zombieArms[4] = model.bipedLeftArm.rotateAngleY;
            zombieArms[5] = model.bipedLeftArm.rotateAngleZ;
        }
    }

    public static void zombieArms(ModelBiped model) {
        if (zombieModel != model) {
            return;
        }
        zombieModel = null;
        model.bipedRightArm.rotateAngleX = zombieArms[0];
        model.bipedRightArm.rotateAngleY = zombieArms[1];
        model.bipedRightArm.rotateAngleZ = zombieArms[2];
        model.bipedLeftArm.rotateAngleX = zombieArms[3];
        model.bipedLeftArm.rotateAngleY = zombieArms[4];
        model.bipedLeftArm.rotateAngleZ = zombieArms[5];
    }

    public static void heldItem(EntityLivingBase living, ItemStack stack, ItemCameraTransforms.TransformType type) {
        if (!active() || living == null || !(stack.getItem() instanceof ItemSpear)) {
            return;
        }
        EnumHandSide side = type == ItemCameraTransforms.TransformType.THIRD_PERSON_LEFT_HAND ? EnumHandSide.LEFT : EnumHandSide.RIGHT;
        float partial = net.minecraft.client.Minecraft.getMinecraft().getRenderPartialTicks();
        EnumHand swingHand = living.swingingHand == null ? EnumHand.MAIN_HAND : living.swingingHand;
        float attack = 0.0F;
        if (side(living, swingHand) == side && living.getHeldItem(swingHand).getItem() instanceof ItemSpear) {
            attack = living.getSwingProgress(partial);
            SpearPoses.thirdPersonAttackItem(attack);
        }
        if (living.isHandActive() && side(living, living.getActiveHand()) == side
                && living.getActiveItemStack().getItem() instanceof ItemSpear) {
            float ticks = living.getItemInUseMaxCount() + partial;
            SpearPoses.thirdPersonUseItem(((ItemSpear) stack.getItem()).getTier(), ticks, attack, side == EnumHandSide.RIGHT ? 1 : -1,
                    SpearClient.feedbackTicks(living, partial));
        }
    }

    private static EnumHandSide side(EntityLivingBase e, EnumHand hand) {
        return hand == EnumHand.MAIN_HAND ? e.getPrimaryHand() : e.getPrimaryHand().opposite();
    }
}
