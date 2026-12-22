package com.canoestudio.retrofuturevillageandpillage.crossbow;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/**
 * 1.14's {@code LivingEntity.isDamageSourceBlocked}: a shield never stops a piercing arrow. 1.12.2 decides that inside
 * {@code attackEntityFrom}, from how long the shield has been up, so for the one hit the target's shield counts as
 * only just raised (under the five ticks blocking needs) and is put back as it was straight after.
 */
final class ShieldPass {

    /** {@code EntityLivingBase.activeItemStackUseCount}, protected. */
    private static final String USE_COUNT = "field_184628_bn";

    private static final ShieldPass NONE = new ShieldPass(null, 0);

    private final EntityLivingBase target;
    private final int count;

    private ShieldPass(EntityLivingBase target, int count) {
        this.target = target;
        this.count = count;
    }

    /** Lowers the target's shield for one hit, if it has one up. */
    static ShieldPass lower(Entity entity) {
        if (!(entity instanceof EntityLivingBase) || !((EntityLivingBase) entity).isActiveItemStackBlocking()) {
            return NONE;
        }
        EntityLivingBase target = (EntityLivingBase) entity;
        Integer count = ObfuscationReflectionHelper.getPrivateValue(EntityLivingBase.class, target, USE_COUNT);
        ShieldPass pass = new ShieldPass(target, count == null ? 0 : count);
        ObfuscationReflectionHelper.setPrivateValue(EntityLivingBase.class, target,
                target.getActiveItemStack().getMaxItemUseDuration(), USE_COUNT);
        return pass;
    }

    void restore() {
        if (this.target != null) {
            ObfuscationReflectionHelper.setPrivateValue(EntityLivingBase.class, this.target, this.count, USE_COUNT);
        }
    }
}
