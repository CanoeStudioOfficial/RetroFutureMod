package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturecore.pose.client.PlayerModelHook;
import com.canoestudio.retrofuturecore.pose.client.PoseClient;
import com.canoestudio.retrofuturevillageandpillage.crossbow.ItemCrossbow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Current Java's two crossbow poses for players, {@code HumanoidModel.ArmPose.CROSSBOW_CHARGE} and {@code CROSSBOW_HOLD}
 * ({@code AnimationUtils.animateCrossbowCharge} and {@code animateCrossbowHold}), on RetroFutureCore's player model hook
 * (Core's patch P3, run after 1.12.2's own angles for the player model and its armor). 1.12.2 has only the bow's pose,
 * which this mod used before.
 *
 * <p>Which pose is current Java's {@code AvatarRenderer.getArmPose}: a loaded crossbow in either hand is held up
 * (unless the arm is swinging), one being drawn is charged; the main hand's pose wins over the off hand's, and either
 * pose sets both arms. The crouch's 0.4 and the idle bob are added after, as {@code HumanoidModel.setupAnim} does.
 * Where Core's hook does not run (Mo' Bends draws players its own way), {@link CrossbowClient} keeps the bow's pose.
 */
@SideOnly(Side.CLIENT)
public final class CrossbowPose implements PlayerModelHook {

    public enum Pose { NONE, CHARGE, HOLD }

    private static final float PI = (float) Math.PI;

    /** For the client self-test: how many times a crossbow pose was put on a model. */
    public static volatile int posed;

    public static void register() {
        PoseClient.addModelHook(new CrossbowPose());
    }

    /** @return true if this pose is drawn on players (Core's hook runs); false means the bow's pose stands in */
    public static boolean active() {
        return PoseClient.modelHooksWork();
    }

    @Override
    public void apply(ModelBiped model, EntityPlayer player) {
        float partial = Minecraft.getMinecraft().getRenderPartialTicks();
        EnumHandSide mainSide = player.getPrimaryHand();
        Pose main = pose(player, EnumHand.MAIN_HAND, partial);
        Pose off = main == Pose.NONE ? pose(player, EnumHand.OFF_HAND, partial) : Pose.NONE;
        Pose pose = main != Pose.NONE ? main : off;
        if (pose == Pose.NONE) {
            return;
        }
        EnumHand hand = main != Pose.NONE ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        boolean right = (hand == EnumHand.MAIN_HAND ? mainSide : mainSide.opposite()) == EnumHandSide.RIGHT;
        ItemStack stack = player.getHeldItem(hand);
        float used = player.isHandActive() && player.getActiveHand() == hand
                ? stack.getMaxItemUseDuration() - player.getItemInUseCount() + partial : 0.0F;
        arms(model, pose, right, used, ItemCrossbow.chargeTicks(stack), player.ticksExisted + partial);
        posed++;
    }

    /** {@code AvatarRenderer.getArmPose} for one hand, as far as the crossbow goes. */
    public static Pose pose(EntityPlayer player, EnumHand hand, float partial) {
        ItemStack stack = player.getHeldItem(hand);
        return pose(stack, player.isSwingInProgress,
                player.isHandActive() && player.getActiveHand() == hand && player.getItemInUseCount() > 0);
    }

    public static Pose pose(ItemStack stack, boolean swinging, boolean usingThisHand) {
        if (!(stack.getItem() instanceof ItemCrossbow)) {
            return Pose.NONE;
        }
        if (!swinging && ItemCrossbow.isCharged(stack)) {
            return Pose.HOLD;
        }
        return usingThisHand ? Pose.CHARGE : Pose.NONE;
    }

    /**
     * Puts a pose on the arms, over 1.12.2's: {@code animateCrossbowCharge} or {@code animateCrossbowHold}, then the
     * crouch and the X half of the idle bob (1.12.2 already added the Z half, and its X half is overwritten here).
     */
    public static void arms(ModelBiped model, Pose pose, boolean holdingInRightArm, float ticksUsing, float maxCharge, float age) {
        ModelRenderer rightArm = model.bipedRightArm;
        ModelRenderer leftArm = model.bipedLeftArm;
        ModelRenderer holding = holdingInRightArm ? rightArm : leftArm;
        ModelRenderer other = holdingInRightArm ? leftArm : rightArm;
        if (pose == Pose.HOLD) {
            holding.rotateAngleY = (holdingInRightArm ? -0.3F : 0.3F) + model.bipedHead.rotateAngleY;
            other.rotateAngleY = (holdingInRightArm ? 0.6F : -0.6F) + model.bipedHead.rotateAngleY;
            holding.rotateAngleX = -PI / 2.0F + model.bipedHead.rotateAngleX + 0.1F;
            other.rotateAngleX = -1.5F + model.bipedHead.rotateAngleX;
        } else if (pose == Pose.CHARGE) {
            holding.rotateAngleY = holdingInRightArm ? -0.8F : 0.8F;
            holding.rotateAngleX = -0.97079635F;
            float max = Math.max(1.0F, maxCharge);
            float alpha = MathHelper.clamp(ticksUsing, 0.0F, max) / max;
            other.rotateAngleY = (0.4F + (0.85F - 0.4F) * alpha) * (holdingInRightArm ? 1 : -1);
            other.rotateAngleX = holding.rotateAngleX + (-PI / 2.0F - holding.rotateAngleX) * alpha;
        } else {
            return;
        }
        if (model.isSneak) {
            rightArm.rotateAngleX += 0.4F;
            leftArm.rotateAngleX += 0.4F;
        }
        float bob = MathHelper.sin(age * 0.067F) * 0.05F;
        rightArm.rotateAngleX += bob;
        leftArm.rotateAngleX -= bob;
    }
}
