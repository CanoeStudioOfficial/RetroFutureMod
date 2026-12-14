package com.canoestudio.retrofuturenetherupdate.owned;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.ResourceLocation;

final class CrossbowEnchantment extends Enchantment {

    private final int maxLevel;
    private final int base;
    private final int perLevel;

    CrossbowEnchantment(String name, Rarity rarity, EnumEnchantmentType type, int maxLevel, int base, int perLevel) {
        super(rarity, type, new EntityEquipmentSlot[]{EntityEquipmentSlot.MAINHAND});
        this.maxLevel = maxLevel;
        this.base = base;
        this.perLevel = perLevel;
        setRegistryName(new ResourceLocation("minecraft", name));
        setName(RetroFutureNetherUpdate.MOD_ID + "." + name);
    }

    @Override
    public int getMinEnchantability(int level) {
        return this.base + this.perLevel * (level - 1);
    }

    @Override
    public int getMaxEnchantability(int level) {
        return 50;
    }

    @Override
    public int getMaxLevel() {
        return this.maxLevel;
    }

    @Override
    protected boolean canApplyTogether(Enchantment other) {
        boolean exclusive = (this == OwnedContent.multishot && other == OwnedContent.piercing)
                || (this == OwnedContent.piercing && other == OwnedContent.multishot);
        return !exclusive && super.canApplyTogether(other);
    }
}
