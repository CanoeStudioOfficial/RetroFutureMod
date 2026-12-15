package com.canoestudio.retrofuturetrickytrials.spear;

import com.canoestudio.retrofuturetrickytrials.common.Content;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.inventory.EntityEquipmentSlot;

public final class EnchantmentLunge extends Enchantment {

    EnchantmentLunge(EnumEnchantmentType type) {
        super(Rarity.UNCOMMON, type, new EntityEquipmentSlot[] {EntityEquipmentSlot.MAINHAND});
        setRegistryName(new net.minecraft.util.ResourceLocation("minecraft", "lunge"));
        setName(Content.MOD_ID + ".lunge");
    }

    @Override
    public int getMaxLevel() {
        return 3;
    }

    @Override
    public int getMinEnchantability(int level) {
        return 5 + (level - 1) * 8;
    }

    @Override
    public int getMaxEnchantability(int level) {
        return 25 + (level - 1) * 8;
    }
}
