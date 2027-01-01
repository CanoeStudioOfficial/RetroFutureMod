package com.canoestudio.retrofuturetrailsandtales.sniffer;

import com.canoestudio.retrofuturecore.util.ModIds;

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

/**
 * Patch P21: 1.20's farmers plant torchflower seeds and pitcher pods. 1.20.6's {@code Villager.WANTED_ITEMS} adds both
 * to the items a villager picks up, and its {@code hasFarmSeeds} and {@code HarvestFarmland} plant anything in
 * {@code #villager_plantable_seeds} (wheat seeds, potatoes, carrots, beetroot seeds, torchflower seeds and pitcher pods)
 * on empty farmland. They never harvest either: a torchflower crop turns into a torchflower instead of ripening and
 * the pitcher crop is not a {@code CropBlock}, so {@code HarvestFarmland} leaves both alone.
 *
 * <p>Only with Village &amp; Pillage Backport, whose farmers farm by 1.14's rules: its farming goal plants any seed
 * that grows on farmland as a crop, which both items are, once {@code isFarmItemInInventory} says the farmer has some.
 * 1.12.2's farmers are left as they are without it.
 */
public final class VillagerSeeds {

    private static MethodHandle own;
    private static boolean broken;
    private static Boolean farmers;

    /** For the self-test: pretend Village &amp; Pillage is there (null: ask the loader). */
    public static Boolean forceFarmers;

    private VillagerSeeds() {
    }

    /** @return true while villagers take and plant the sniffer's seeds */
    public static boolean enabled() {
        if (SnifferContent.torchflowerSeeds == null || SnifferContent.pitcherPod == null) {
            return false;
        }
        if (forceFarmers != null) {
            return forceFarmers;
        }
        if (farmers == null) {
            farmers = ModIds.loaded(Owners.VILLAGE_AND_PILLAGE);
        }
        return farmers;
    }

    public static boolean isSeed(Item item) {
        return item != null && (item == SnifferContent.torchflowerSeeds || item == SnifferContent.pitcherPod);
    }

    /** P21: {@code EntityVillager.updateEquipmentIfNeeded}'s {@code canVillagerPickupItem(item)}. */
    public static boolean canPickUp(EntityVillager villager, Item item) {
        return (enabled() && isSeed(item)) || callOwn(villager, item);
    }

    /** P21: what {@code EntityVillager.isFarmItemInInventory} returns. */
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
