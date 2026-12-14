package com.canoestudio.retrofuturevillageandpillage.mechanics;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.google.common.base.Predicate;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import javax.annotation.Nullable;

public final class Targeting {

    private static final String TARGET_CLASS = "field_75307_b";
    private static final String SELECTOR = "field_82643_g";

    private Targeting() {
    }

    public static boolean sparesBaby(@Nullable EntityLivingBase target) {
        return !(ModConfig.mechanics.illagersSpareBabies && target instanceof EntityVillager && target.isChild());
    }

    public static boolean noticed(EntityLiving looker, @Nullable EntityLivingBase target) {
        if (target == null || !ModConfig.mechanics.invisibilityHides || !target.isInvisible()) {
            return true;
        }
        IAttributeInstance follow = looker.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE);
        double range = follow == null ? 16.0D : follow.getAttributeValue();
        double reach = Math.max(range * visibility(looker, target), 2.0D);
        return looker.getDistanceSq(target) <= reach * reach;
    }

    public static double visibility(@Nullable EntityLiving looker, EntityLivingBase target) {
        double d = 1.0D;
        if (target.isSneaking()) {
            d *= 0.8D;
        }
        if (target.isInvisible()) {
            float cover = armorCover(target);
            if (cover < 0.1F) {
                cover = 0.1F;
            }
            d *= 0.7D * cover;
        }
        if (looker != null) {
            ItemStack head = target.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
            if (head.getItem() == Items.SKULL) {
                int type = head.getMetadata();
                if (looker instanceof EntitySkeleton && type == 0 || looker instanceof EntityZombie && type == 2
                        || looker instanceof EntityCreeper && type == 4) {
                    d *= 0.5D;
                }
            }
        }
        return d;
    }

    static float armorCover(EntityLivingBase target) {
        int worn = 0;
        int slots = 0;
        for (ItemStack stack : target.getArmorInventoryList()) {
            slots++;
            if (!stack.isEmpty()) {
                worn++;
            }
        }
        return slots == 0 ? 0.0F : (float) worn / slots;
    }

    public static int restrict(final EntityLiving owner, Class<?> targetClass, final TargetTest test) {
        int changed = 0;
        for (EntityAITasks.EntityAITaskEntry entry : owner.targetTasks.taskEntries) {
            if (!(entry.action instanceof EntityAINearestAttackableTarget)) {
                continue;
            }
            EntityAINearestAttackableTarget<?> task = (EntityAINearestAttackableTarget<?>) entry.action;
            Class<?> cls = ObfuscationReflectionHelper.getPrivateValue(EntityAINearestAttackableTarget.class, task, TARGET_CLASS);
            if (cls == null || !cls.isAssignableFrom(targetClass) && !targetClass.isAssignableFrom(cls)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            final Predicate<Object> old = (Predicate<Object>) ObfuscationReflectionHelper.getPrivateValue(
                    EntityAINearestAttackableTarget.class, task, SELECTOR);
            if (old instanceof Restricted) {
                continue; // already done (an entity joining a world twice)
            }
            ObfuscationReflectionHelper.setPrivateValue(EntityAINearestAttackableTarget.class, task,
                    new Restricted(old, owner, test), SELECTOR);
            changed++;
        }
        return changed;
    }

    public interface TargetTest {
        boolean allows(EntityLiving looker, EntityLivingBase target);
    }

    static final class Restricted implements Predicate<Object> {
        private final Predicate<Object> vanilla;
        private final EntityLiving owner;
        private final TargetTest test;

        Restricted(Predicate<Object> vanilla, EntityLiving owner, TargetTest test) {
            this.vanilla = vanilla;
            this.owner = owner;
            this.test = test;
        }

        @Override
        public boolean apply(@Nullable Object target) {
            return (this.vanilla == null || this.vanilla.apply(target))
                    && (!(target instanceof EntityLivingBase) || this.test.allows(this.owner, (EntityLivingBase) target));
        }
    }
}
