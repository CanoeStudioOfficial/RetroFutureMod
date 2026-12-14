package com.canoestudio.retrofuturebuzzybees.honey;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ItemHoneyBottle extends ItemFood {

    public ItemHoneyBottle() {
        super(6, 0.1F, false);
        setAlwaysEdible();
        setMaxStackSize(16);
        setContainerItem(Items.GLASS_BOTTLE);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 40;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.DRINK;
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        boolean creative = entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isCreativeMode;
        ItemStack kept = creative ? stack.copy() : null;
        ItemStack rest = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote) {
            entity.removePotionEffect(MobEffects.POISON);
        }
        if (creative) {
            // ItemFood always uses one up; Creative keeps it, as 1.15 does.
            return kept;
        }
        if (rest.isEmpty()) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.inventory.addItemStackToInventory(bottle)) {
                player.dropItem(bottle, false);
            }
        }
        return rest;
    }
}
