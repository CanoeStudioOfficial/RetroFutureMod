package com.canoestudio.retrofuturecore.migrate;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

public abstract class StandInItem extends Item {

    private static final Map<String, StandInItem> BY_OLD_NAME = new HashMap<String, StandInItem>();

    private final String oldModId;
    private final String oldName;

    protected StandInItem(String oldModId, String oldName) {
        this.oldModId = oldModId;
        this.oldName = oldName;
        this.setHasSubtypes(true);
        this.setMaxDamage(0);
        synchronized (BY_OLD_NAME) {
            BY_OLD_NAME.put(oldModId + ":" + oldName, this);
        }
    }

    @Nullable
    public static StandInItem forOldName(String oldModId, String oldName) {
        synchronized (BY_OLD_NAME) {
            return BY_OLD_NAME.get(oldModId + ":" + oldName);
        }
    }

    public abstract ItemStack real(int damage, int count);

    public final ItemStack real(ItemStack stack) {
        return real(stack.getMetadata(), stack.getCount());
    }

    public final String oldModId() {
        return this.oldModId;
    }

    public final String oldName() {
        return this.oldName;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        ItemStack real = real(stack);
        return real.isEmpty() ? super.getItemStackDisplayName(stack) : real.getDisplayName();
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isRemote || !(entity instanceof EntityPlayer)) {
            return;
        }
        ItemStack real = real(stack);
        EntityPlayer player = (EntityPlayer) entity;
        if (!real.isEmpty() && player.inventory.getStackInSlot(slot) == stack) {
            player.inventory.setInventorySlotContents(slot, real);
        }
    }
}
