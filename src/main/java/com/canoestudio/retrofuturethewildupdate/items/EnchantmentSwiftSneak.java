package com.canoestudio.retrofuturethewildupdate.items;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;

public class EnchantmentSwiftSneak extends Enchantment {

    public static final float PER_LEVEL = 0.15F;
    public static final float BASE = 0.3F;

    public EnchantmentSwiftSneak() {
        super(Rarity.VERY_RARE, EnumEnchantmentType.ARMOR_LEGS, new EntityEquipmentSlot[] {EntityEquipmentSlot.LEGS});
    }

    @Override
    public int getMinEnchantability(int level) {
        return level * 25;
    }

    @Override
    public int getMaxEnchantability(int level) {
        return this.getMinEnchantability(level) + 50;
    }

    @Override
    public int getMaxLevel() {
        return 3;
    }

    @Override
    public boolean isTreasureEnchantment() {
        return true;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canApply(ItemStack stack) {
        return stack.getItem().canApplyAtEnchantingTable(stack, this);
    }

    @Override
    public boolean isAllowedOnBooks() {
        return false;
    }

    public static float sneakSpeed(Enchantment swiftSneak, EntityLivingBase entity) {
        int level = EnchantmentHelper.getMaxEnchantmentLevel(swiftSneak, entity);
        return Math.max(0.0F, Math.min(1.0F, BASE + PER_LEVEL * level));
    }
}
