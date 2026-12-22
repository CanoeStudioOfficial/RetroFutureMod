package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The fletching table: a Saw tab (the stonecutter's machine, for wood) and an Arrows tab (tip, shaft and feather).
 *
 * <p>Vanilla's fletching table has no screen, so both tabs are this mod's own. The saw is
 * {@link ContainerStonecutter} unchanged; the arrow slots come after the player's inventory and are put away while
 * the Saw tab shows, and the saw's while the Arrows tab shows.
 *
 * <p>The tab travels the same way the saw's choice does: a click is a button press of the open window (ids from
 * {@link #BUTTON_TAB}), and the open tab comes back as a window property. Switching gives the old tab's items back.
 */
public class ContainerFletchingTable extends ContainerStonecutter {

    public static final int TAB_SAW = 0;
    public static final int TAB_ARROWS = 1;

    /** Button id of the first tab; the saw's choices are numbered from 0 and never get this far. */
    public static final int BUTTON_TAB = 1000;

    private static final int PROPERTY_TAB = 1;
    private static final int PROPERTY_TABS = 2;

    /** Where the arrow slots are on screen: tip, shaft and feather in a row on the saw's input line, then the result. */
    public static final int ARROW_SLOT_X = 29;
    public static final int ARROW_SLOT_Y = 33;
    public static final int ARROW_RESULT_X = 127;
    public static final int ARROW_RESULT_Y = 33;

    private final int tipIndex;
    private final int resultIndex;
    private final Slot[] arrowSlots = new Slot[3];

    private final IInventory arrows = new InventoryBasic("Fletching", true, 3) {
        @Override
        public void markDirty() {
            super.markDirty();
            ContainerFletchingTable.this.onCraftMatrixChanged(this);
        }
    };

    private final IInventory arrowResult = new InventoryCraftResult();

    private int tab;
    /** Bit 0: the Saw tab is on; bit 1: the Arrows tab. */
    private int tabs;
    private int lastSentTab = Integer.MIN_VALUE;
    private int lastSentTabs = Integer.MIN_VALUE;
    private long lastFletch = -1L;

    private FletchingArrowRecipes.Match match;

    public ContainerFletchingTable(InventoryPlayer playerInventory, World world, BlockPos pos, Block block) {
        super(playerInventory, world, pos, CutterKind.WOOD, block);

        this.tabs = (ModConfig.workstations.fletchingSawTab ? 1 : 0)
                | (ModConfig.workstations.fletchingArrowTab ? 2 : 0);
        this.tab = (this.tabs & 1) != 0 ? TAB_SAW : TAB_ARROWS;

        this.tipIndex = this.inventorySlots.size();
        for (int i = 0; i < 3; i++) {
            this.arrowSlots[i] = addSlotToContainer(new ArrowSlot(this.arrows, i, ARROW_SLOT_X + i * 18, ARROW_SLOT_Y));
        }
        this.resultIndex = this.inventorySlots.size();
        addSlotToContainer(new ArrowResultSlot(this.arrowResult, 0, ARROW_RESULT_X, ARROW_RESULT_Y));
    }

    /** @return the tip, shaft or feather slot ({@link FletchingArrowRecipes#TIP} and so on) */
    public Slot arrowSlot(int which) {
        return this.arrowSlots[which];
    }

    /** @return the Arrows tab's result slot's index in this container */
    public int arrowResultIndex() {
        return this.resultIndex;
    }

    public int getTab() {
        return this.tab;
    }

    /** @return true if this tab is on in the server's config */
    public boolean hasTab(int tab) {
        return (this.tabs & (1 << tab)) != 0;
    }

    @Override
    protected boolean sawActive() {
        return this.tab == TAB_SAW;
    }

    private boolean arrowsActive() {
        return this.tab == TAB_ARROWS;
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int id) {
        if (id >= BUTTON_TAB) {
            int wanted = id - BUTTON_TAB;
            if ((wanted == TAB_SAW || wanted == TAB_ARROWS) && hasTab(wanted) && wanted != this.tab) {
                if (this.tab == TAB_SAW) {
                    returnSawInput(player);
                } else {
                    returnArrowInputs(player);
                }
                this.tab = wanted;
                detectAndSendChanges();
            }
            return true;
        }
        return super.enchantItem(player, id);
    }

    private void returnArrowInputs(EntityPlayer player) {
        if (!world().isRemote) {
            clearContainer(player, world(), this.arrows);
            onCraftMatrixChanged(this.arrows);
        }
    }

    @Override
    public void onCraftMatrixChanged(IInventory inventory) {
        if (inventory == this.arrows) {
            updateArrowResult();
            return;
        }
        super.onCraftMatrixChanged(inventory);
    }

    private void updateArrowResult() {
        this.match = FletchingArrowRecipes.match(this.arrows.getStackInSlot(FletchingArrowRecipes.TIP),
                this.arrows.getStackInSlot(FletchingArrowRecipes.SHAFT),
                this.arrows.getStackInSlot(FletchingArrowRecipes.FEATHER));
        this.arrowResult.setInventorySlotContents(0, this.match == null ? ItemStack.EMPTY : this.match.output.copy());
    }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        listener.sendWindowProperty(this, PROPERTY_TABS, this.tabs);
        listener.sendWindowProperty(this, PROPERTY_TAB, this.tab);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (this.tabs != this.lastSentTabs || this.tab != this.lastSentTab) {
            for (IContainerListener listener : this.listeners) {
                listener.sendWindowProperty(this, PROPERTY_TABS, this.tabs);
                listener.sendWindowProperty(this, PROPERTY_TAB, this.tab);
            }
            this.lastSentTabs = this.tabs;
            this.lastSentTab = this.tab;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int data) {
        if (id == PROPERTY_TAB) {
            this.tab = data;
        } else if (id == PROPERTY_TABS) {
            this.tabs = data;
        } else {
            super.updateProgressBar(id, data);
        }
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        this.arrowResult.removeStackFromSlot(0);
        if (!world().isRemote) {
            clearContainer(player, world(), this.arrows);
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (index < this.tipIndex && !(arrowsActive() && index >= 2)) {
            return super.transferStackInSlot(player, index);
        }

        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        int playerStart = 2;
        int hotbarStart = this.playerEnd - 9;

        if (index == this.resultIndex) {
            if (!mergeItemStack(stack, playerStart, this.playerEnd, true)) {
                return ItemStack.EMPTY;
            }
            slot.onSlotChange(stack, original);
        } else if (index >= this.tipIndex) {
            if (!mergeItemStack(stack, playerStart, this.playerEnd, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            int target = FletchingArrowRecipes.slotFor(stack);
            if (target >= 0) {
                if (!mergeItemStack(stack, this.tipIndex + target, this.tipIndex + target + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index < hotbarStart) {
                if (!mergeItemStack(stack, hotbarStart, this.playerEnd, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!mergeItemStack(stack, playerStart, hotbarStart, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        if (index == this.resultIndex && !stack.isEmpty()) {
            // Only part of the craft fitted; its inputs are used up and the slot holds the next craft, so the rest
            // is dropped, as vanilla's crafting table does.
            player.dropItem(stack, false);
        }
        detectAndSendChanges();
        return original;
    }

    @Override
    public boolean canMergeSlot(ItemStack stack, Slot slot) {
        return slot.inventory != this.arrowResult && super.canMergeSlot(stack, slot);
    }

    /** Tip, shaft or feather. Takes anything, as a crafting grid does; only the Arrows tab shows them. */
    private class ArrowSlot extends Slot {

        ArrowSlot(IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return ContainerFletchingTable.this.arrowsActive();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean isEnabled() {
            return ContainerFletchingTable.this.arrowsActive();
        }
    }

    /** Taking the arrows uses up one craft's inputs and makes the next, so holding the mouse or shift-click goes on. */
    private class ArrowResultSlot extends Slot {

        ArrowResultSlot(IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return false;
        }

        @Override
        public boolean canTakeStack(EntityPlayer player) {
            return ContainerFletchingTable.this.arrowsActive() && ContainerFletchingTable.this.match != null;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean isEnabled() {
            return ContainerFletchingTable.this.arrowsActive();
        }

        @Override
        public ItemStack onTake(EntityPlayer player, ItemStack stack) {
            ContainerFletchingTable table = ContainerFletchingTable.this;
            FletchingArrowRecipes.Match used = table.match;
            if (used != null) {
                stack.onCrafting(table.world(), player, stack.getCount());
                ItemStack tip = table.arrows.getStackInSlot(FletchingArrowRecipes.TIP);
                ItemStack leftover = FletchingArrowRecipes.leftover(tip);
                table.arrows.decrStackSize(FletchingArrowRecipes.TIP, used.tip);
                table.arrows.decrStackSize(FletchingArrowRecipes.SHAFT, used.shaft);
                if (used.feather > 0) {
                    table.arrows.decrStackSize(FletchingArrowRecipes.FEATHER, used.feather);
                }
                if (!leftover.isEmpty()) {
                    if (table.arrows.getStackInSlot(FletchingArrowRecipes.TIP).isEmpty()) {
                        table.arrows.setInventorySlotContents(FletchingArrowRecipes.TIP, leftover);
                    } else if (!player.inventory.addItemStackToInventory(leftover)) {
                        player.dropItem(leftover, false);
                    }
                }

                long now = table.world().getTotalWorldTime();
                SoundEvent sound = ModSounds.WORK.get("fletcher");
                if (!table.world().isRemote && table.lastFletch != now && sound != null) {
                    table.lastFletch = now;
                    table.world().playSound(null, table.pos(), sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
                }
                table.updateArrowResult();
            }
            return super.onTake(player, stack);
        }
    }
}
