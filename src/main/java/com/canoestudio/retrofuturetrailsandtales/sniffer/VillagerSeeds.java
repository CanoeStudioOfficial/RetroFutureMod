package com.canoestudio.retrofuturetrailsandtales.sniffer;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;

public final class VillagerSeeds {

    private static MethodHandle own;
    private static boolean broken;
    private static Boolean farmers;

    public static Boolean forceFarmers;

    private VillagerSeeds() {
    }

    public static boolean enabled() {
        if (SnifferContent.torchflowerSeeds == null || SnifferContent.pitcherPod == null) {
            return false;
        }
        if (forceFarmers != null) {
            return forceFarmers;
        }
        if (farmers == null) {
            farmers = Loader.isModLoaded(Owners.VILLAGE_AND_PILLAGE);
        }
        return farmers;
    }

    public static boolean isSeed(Item item) {
        return item != null && (item == SnifferContent.torchflowerSeeds || item == SnifferContent.pitcherPod);
    }

    public static boolean canPickUp(EntityVillager villager, Item item) {
        return (enabled() && isSeed(item)) || callOwn(villager, item);
    }

    public static boolean hasSeeds(boolean vanilla, EntityVillager villager) {
        if (vanilla || !enabled()) {
            return vanilla;
        }
        InventoryBasic inventory = villager.getVillagerInventory();
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && isSeed(stack.getItem())) {
                return true;
            }
        }
        return false;
    }

    private static boolean callOwn(EntityVillager villager, Item item) {
        try {
            if (own == null && !broken) {
                Method m = ReflectionHelper.findMethod(EntityVillager.class, "canVillagerPickupItem", "func_175558_a", Item.class);
                own = MethodHandles.lookup().unreflect(m);
            }
            if (own != null) {
                return (boolean) own.invoke(villager, item);
            }
        } catch (Throwable e) {
            if (!broken) {
                broken = true;
                RetroFutureTrailsAndTales.LOGGER.error("Villager seeds: EntityVillager.canVillagerPickupItem could not be called; villagers pick up nothing.", e);
            }
        }
        return false;
    }
}
