package com.canoestudio.retrofuturevillageandpillage.migrate;

import com.canoestudio.retrofuturecore.migrate.StandInItem;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class ItemOminousBottleStandIn extends StandInItem {

    ItemOminousBottleStandIn() {
        super(RetroFutureVillageAndPillage.MOD_ID, "ominous_bottle");
        // "Ominous Bottle", already in every language file.
        this.setTranslationKey(RetroFutureVillageAndPillage.MOD_ID + ".ominous_bottle");
        this.setMaxStackSize(64);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.UNCOMMON;
    }

    @Override
    public ItemStack real(int damage, int count) {
        Item real = OminousBottles.bottle();
        return real == null || real == this ? ItemStack.EMPTY : new ItemStack(real, count, damage);
    }
}
