package com.canoestudio.retrofuturevillageandpillage.crossbow;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

final class ShieldPass {

    private static final String USE_COUNT = "field_184628_bn";

    private static final ShieldPass NONE = new ShieldPass(null, 0);

    private final EntityLivingBase target;
    private final int count;

    private ShieldPass(EntityLivingBase target, int count) {
        this.target = target;
        this.count = count;
    }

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
