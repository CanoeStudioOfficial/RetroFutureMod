package com.canoestudio.retrofuturevillageandpillage.flora;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;

public class ItemModernDye extends Item {

    private final EnumDyeColor color;

    public ItemModernDye(EnumDyeColor color) {
        this.color = color;
    }

    public EnumDyeColor getColor() {
        return this.color;
    }

    public String oreName() {
        switch (this.color) {
            case WHITE:
                return "dyeWhite";
            case BLACK:
                return "dyeBlack";
            case BROWN:
                return "dyeBrown";
            case BLUE:
                return "dyeBlue";
            default:
                throw new IllegalStateException("Not one of 1.14's new dyes: " + this.color);
        }
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target,
                                            EnumHand hand) {
        if (!(target instanceof EntitySheep)) {
            return false;
        }

        EntitySheep sheep = (EntitySheep) target;
        if (!sheep.getSheared() && sheep.getFleeceColor() != this.color) {
            sheep.setFleeceColor(this.color);
            stack.shrink(1);
        }
        return true;
    }
}
