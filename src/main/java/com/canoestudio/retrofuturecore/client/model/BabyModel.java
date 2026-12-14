package com.canoestudio.retrofuturecore.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public abstract class BabyModel<T extends EntityLivingBase> extends ModelBase {

    protected static final float AGE_SCALE = 0.5F;
    protected static final float RAD = (float) (Math.PI / 180.0D);

    protected final ModelPart root;
    protected float partialTicks;

    protected BabyModel(LayerDefinition layer) {
        this.root = layer.bakeRoot();
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks) {
        this.partialTicks = partialTicks;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        root.render(scale);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch, float scale, Entity entity) {
        root.resetPoseAll();
        setupAnim((T) entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }

    protected abstract void setupAnim(T entity, float pos, float speed, float ageInTicks, float yRot, float xRot);

    protected static void quadruped(ModelPart head, ModelPart rightHindLeg, ModelPart leftHindLeg, ModelPart rightFrontLeg,
            ModelPart leftFrontLeg, float pos, float speed, float yRot, float xRot) {
        head.xRot = xRot * RAD;
        head.yRot = yRot * RAD;
        rightHindLeg.xRot = cos(pos * 0.6662F) * 1.4F * speed;
        leftHindLeg.xRot = cos(pos * 0.6662F + (float) Math.PI) * 1.4F * speed;
        rightFrontLeg.xRot = cos(pos * 0.6662F + (float) Math.PI) * 1.4F * speed;
        leftFrontLeg.xRot = cos(pos * 0.6662F) * 1.4F * speed;
    }

    protected static float cos(float f) {
        return MathHelper.cos(f);
    }

    protected static float sin(float f) {
        return MathHelper.sin(f);
    }

    protected static float lerp(float delta, float a, float b) {
        return a + delta * (b - a);
    }

    protected static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }
}
