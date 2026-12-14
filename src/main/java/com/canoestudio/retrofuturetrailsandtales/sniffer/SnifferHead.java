package com.canoestudio.retrofuturetrailsandtales.sniffer;

import net.minecraft.entity.EntityBodyHelper;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.util.math.MathHelper;

public final class SnifferHead {

    public static final float MAX_HEAD_YAW = 50.0F;

    private SnifferHead() {
    }

    static float within(float from, float to, float max) {
        float f = MathHelper.wrapDegrees(from - to);
        if (f < -max) {
            f = -max;
        }
        if (f >= max) {
            f = max;
        }
        return from - f;
    }

    static final class Look extends EntityLookHelper {
        private final EntityLiving sniffer;

        Look(EntityLiving sniffer) {
            super(sniffer);
            this.sniffer = sniffer;
        }

        @Override
        public void onUpdateLook() {
            super.onUpdateLook();
            if (!this.sniffer.getNavigator().noPath()) {
                this.sniffer.rotationYawHead = within(this.sniffer.renderYawOffset, this.sniffer.rotationYawHead, MAX_HEAD_YAW);
            }
        }
    }

    static final class Body extends EntityBodyHelper {
        private final EntityLivingBase living;
        private int stableTicks;
        private float lastStableHead;

        Body(EntityLivingBase living) {
            super(living);
            this.living = living;
        }

        @Override
        public void updateRenderAngles() {
            double dx = this.living.posX - this.living.prevPosX;
            double dz = this.living.posZ - this.living.prevPosZ;
            if (dx * dx + dz * dz > 2.500000277905201E-7D) {
                this.living.renderYawOffset = this.living.rotationYaw;
                this.living.rotationYawHead = within(this.living.renderYawOffset, this.living.rotationYawHead, MAX_HEAD_YAW);
                this.lastStableHead = this.living.rotationYawHead;
                this.stableTicks = 0;
                return;
            }
            if (this.living.getPassengers().isEmpty() || !(this.living.getPassengers().get(0) instanceof EntityLiving)) {
                float max = MAX_HEAD_YAW;
                if (Math.abs(this.living.rotationYawHead - this.lastStableHead) > 15.0F) {
                    this.stableTicks = 0;
                    this.lastStableHead = this.living.rotationYawHead;
                } else if (++this.stableTicks > 10) {
                    max = Math.max(1.0F - (this.stableTicks - 10) / 10.0F, 0.0F) * MAX_HEAD_YAW;
                }
                this.living.renderYawOffset = within(this.living.rotationYawHead, this.living.renderYawOffset, max);
            }
        }
    }
}
