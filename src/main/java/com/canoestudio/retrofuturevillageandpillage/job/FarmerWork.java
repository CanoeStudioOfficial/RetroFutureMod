package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.block.BlockComposter;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class FarmerWork {

    private static final Item[] SEEDS = {Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS};

    private static final int KEEP = 10;

    private static final int PER_VISIT = 20;

    private static final int BREAD_CAP = 36;

    private static final int LOAVES_PER_VISIT = 3;

    private FarmerWork() {
    }

    public static void atWorkstation(EntityVillager villager, BlockPos site) {
        if (villager.world.isRemote || !FarmWork.isFarmer(villager)) {
            return;
        }

        IBlockState state = villager.world.getBlockState(site);
        if (!(state.getBlock() instanceof BlockComposter)) {
            return;
        }

        if (ModConfig.jobs.farmersBakeBread) {
            bakeBread(villager);
        }
        if (ModConfig.jobs.farmersCompost) {
            compost(villager.world, site, villager.getVillagerInventory());
        }
    }

    static void bakeBread(EntityVillager villager) {
        InventoryBasic inventory = villager.getVillagerInventory();
        if (count(inventory, Items.BREAD) > BREAD_CAP) {
            return;
        }

        int loaves = Math.min(LOAVES_PER_VISIT, count(inventory, Items.WHEAT) / 3);
        if (loaves == 0) {
            return;
        }

        remove(inventory, Items.WHEAT, loaves * 3);
        ItemStack left = inventory.addItem(new ItemStack(Items.BREAD, loaves));
        if (!left.isEmpty()) {
            villager.entityDropItem(left, 0.5F);
        }
    }

    private static void compost(World world, BlockPos pos, InventoryBasic inventory) {
        if (BlockComposter.isReady(world, pos)) {
            BlockComposter.takeBoneMeal(world, pos);
        }

        int budget = PER_VISIT;
        int[] seen = new int[SEEDS.length];
        boolean any = false;
        boolean rose = false;

        // Last slot first, as current Java does, so the seeds kept are the ones nearest the front.
        for (int slot = inventory.getSizeInventory() - 1; slot >= 0 && budget > 0; slot--) {
            ItemStack stack = inventory.getStackInSlot(slot);
            int kind = indexOf(stack.getItem());
            if (stack.isEmpty() || kind < 0) {
                continue;
            }

            seen[kind] += stack.getCount();
            int spare = Math.min(Math.min(seen[kind] - KEEP, budget), stack.getCount());
            for (int i = 0; i < spare; i++) {
                if (BlockComposter.isFull(world, pos)) {
                    break;
                }
                rose |= BlockComposter.compostOne(world, pos, stack, false);
                stack.shrink(1);
                budget--;
                any = true;
            }
            if (stack.isEmpty()) {
                inventory.setInventorySlotContents(slot, ItemStack.EMPTY);
            }
            if (BlockComposter.isFull(world, pos)) {
                break;
            }
        }

        if (any) {
            BlockComposter.fillEffects(world, pos, rose);
        }
    }

    private static int indexOf(Item item) {
        for (int i = 0; i < SEEDS.length; i++) {
            if (SEEDS[i] == item) {
                return i;
            }
        }
        return -1;
    }

    private static int count(InventoryBasic inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.getItem() == item) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void remove(InventoryBasic inventory, Item item, int amount) {
        for (int i = 0; i < inventory.getSizeInventory() && amount > 0; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.getItem() == item) {
                int take = Math.min(amount, stack.getCount());
                stack.shrink(take);
                amount -= take;
                if (stack.isEmpty()) {
                    inventory.setInventorySlotContents(i, ItemStack.EMPTY);
                }
            }
        }
    }
}
