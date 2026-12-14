package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class VillagerFood {

    private static final String LEFT_OVER = "FoodLevel";

    public static final int TO_BREED = 12;

    private static final Map<Item, Integer> NUTRITION = new HashMap<Item, Integer>();

    static {
        NUTRITION.put(Items.BREAD, Integer.valueOf(4));
        NUTRITION.put(Items.CARROT, Integer.valueOf(1));
        NUTRITION.put(Items.POTATO, Integer.valueOf(1));
        NUTRITION.put(Items.BEETROOT, Integer.valueOf(1));
    }

    private VillagerFood() {
    }

    public static boolean isWilling(EntityVillager villager) {
        return leftOver(villager) + inInventory(villager) >= TO_BREED;
    }

    public static void eatForBreeding(EntityVillager villager) {
        int level = leftOver(villager);
        InventoryBasic inventory = villager.getVillagerInventory();

        for (int slot = 0; slot < inventory.getSizeInventory() && level < TO_BREED; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            Integer value = NUTRITION.get(stack.getItem());
            if (value == null) {
                continue;
            }

            while (!stack.isEmpty() && level < TO_BREED) {
                stack.shrink(1);
                level += value.intValue();
            }

            if (stack.isEmpty()) {
                inventory.setInventorySlotContents(slot, ItemStack.EMPTY);
            }
        }

        VillagerTradeData.root(villager).setInteger(LEFT_OVER, Math.max(0, level - TO_BREED));
    }

    private static int leftOver(EntityVillager villager) {
        return VillagerTradeData.root(villager).getInteger(LEFT_OVER);
    }

    private static int inInventory(EntityVillager villager) {
        InventoryBasic inventory = villager.getVillagerInventory();
        int total = 0;

        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            Integer value = NUTRITION.get(stack.getItem());
            if (value != null) {
                total += value.intValue() * stack.getCount();
            }
        }

        return total;
    }
}
