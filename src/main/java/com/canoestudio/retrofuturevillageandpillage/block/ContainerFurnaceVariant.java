package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerFurnace;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerFurnaceVariant extends ContainerFurnace {

    private static final int INPUT_SLOT = 0;

    private final FurnaceKind kind;

    public ContainerFurnaceVariant(InventoryPlayer playerInventory, IInventory furnace) {
        super(playerInventory, furnace);
        this.kind = furnace instanceof TileEntityFurnaceVariant ? ((TileEntityFurnaceVariant) furnace).kind() : FurnaceKind.SMOKER;

        Slot original = this.inventorySlots.get(INPUT_SLOT);
        Slot filtered = new FilteredInput(furnace, original.getSlotIndex(), original.xPos, original.yPos,
                this.kind);

        filtered.slotNumber = INPUT_SLOT;
        this.inventorySlots.set(INPUT_SLOT, filtered);
    }

    public FurnaceKind kind() {
        return this.kind;
    }

    private static class FilteredInput extends Slot {

        private final FurnaceKind kind;

        FilteredInput(IInventory inventory, int index, int x, int y, FurnaceKind kind) {
            super(inventory, index, x, y);
            this.kind = kind;
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return this.kind.accepts(stack);
        }
    }
}
