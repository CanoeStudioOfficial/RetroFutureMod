package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

import java.util.Locale;

public abstract class TileEntityFurnaceVariant extends TileEntityFurnace {

    private static final int BURN_TIME = 0;
    private static final int CURRENT_ITEM_BURN_TIME = 1;
    private static final int COOK_TIME = 2;
    private static final int TOTAL_COOK_TIME = 3;

    private static final int INPUT = 0;
    private static final int FUEL = 1;
    private static final int OUTPUT = 2;

    public abstract FurnaceKind kind();

    protected abstract String plainName();

    @Override
    public int getCookTime(ItemStack stack) {
        return FurnaceKind.COOK_TIME;
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        if (index == INPUT) {
            return kind().accepts(stack) && super.isItemValidForSlot(index, stack);
        }
        return super.isItemValidForSlot(index, stack);
    }

    // ------------------------------------------------------------------- tick

    @Override
    public void update() {
        boolean wasBurning = isBurning();
        boolean changed = false;

        if (isBurning()) {
            setField(BURN_TIME, getField(BURN_TIME) - 1);
        }

        if (!this.world.isRemote) {
            ItemStack fuel = getStackInSlot(FUEL);

            if (isBurning() || (!fuel.isEmpty() && !getStackInSlot(INPUT).isEmpty())) {
                changed |= tryLight(fuel);
                changed |= cook();
            } else if (getField(COOK_TIME) > 0) {
                // Progress unwinds when the fire goes out rather than being lost outright, as it does
                // in vanilla, so briefly running dry costs some of the cook and not all of it.
                setField(COOK_TIME,
                        MathHelper.clamp(getField(COOK_TIME) - 2, 0, getField(TOTAL_COOK_TIME)));
            }

            if (wasBurning != isBurning()) {
                changed = true;
                setLit(isBurning());
            }
        }

        if (changed) {
            markDirty();
        }
    }

    private boolean tryLight(ItemStack fuel) {
        if (isBurning() || !canSmelt()) {
            return false;
        }

        int burnTime = getItemBurnTime(fuel);
        if (burnTime <= 0) {
            return false;
        }

        setField(BURN_TIME, burnTime);
        setField(CURRENT_ITEM_BURN_TIME, burnTime);

        Item item = fuel.getItem();
        fuel.shrink(1);

        // Buckets and the like leave something behind rather than vanishing.
        if (fuel.isEmpty()) {
            setInventorySlotContents(FUEL, item.getContainerItem(fuel));
        }

        return true;
    }

    private boolean cook() {
        if (!isBurning() || !canSmelt()) {
            setField(COOK_TIME, 0);
            return false;
        }

        setField(COOK_TIME, getField(COOK_TIME) + 1);

        if (getField(COOK_TIME) < getField(TOTAL_COOK_TIME)) {
            return false;
        }

        setField(COOK_TIME, 0);
        setField(TOTAL_COOK_TIME, getCookTime(getStackInSlot(INPUT)));
        smelt();
        return true;
    }

    private boolean canSmelt() {
        ItemStack input = getStackInSlot(INPUT);
        if (input.isEmpty()) {
            return false;
        }

        ItemStack result = kind().result(input);
        if (result.isEmpty()) {
            return false;
        }

        ItemStack output = getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            return true;
        }

        if (!output.isItemEqual(result)) {
            return false;
        }

        int total = output.getCount() + result.getCount();
        return total <= getInventoryStackLimit() && total <= output.getMaxStackSize();
    }

    private void smelt() {
        if (!canSmelt()) {
            return;
        }

        ItemStack input = getStackInSlot(INPUT);
        ItemStack result = kind().result(input);
        ItemStack output = getStackInSlot(OUTPUT);

        if (output.isEmpty()) {
            setInventorySlotContents(OUTPUT, result.copy());
        } else if (output.isItemEqual(result)) {
            output.grow(result.getCount());
        }

        input.shrink(1);
    }

    private void setLit(boolean lit) {
        IBlockState state = this.world.getBlockState(this.pos);

        if (state.getBlock() instanceof BlockFurnaceVariant
                && state.getValue(BlockFurnaceVariant.LIT) != lit) {
            this.world.setBlockState(this.pos, state.withProperty(BlockFurnaceVariant.LIT, lit), 3);
        }
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    // ------------------------------------------------------------------ names

    @Override
    public Container createContainer(InventoryPlayer playerInventory, EntityPlayer player) {
        return new ContainerFurnaceVariant(playerInventory, this);
    }

    @Override
    public String getName() {
        return hasCustomName() ? super.getName() : nameKey();
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentString(
                hasCustomName() ? super.getName() : Names.translateOr(nameKey(), plainName()));
    }

    private String nameKey() {
        return "container.retrofuturevillageandpillage."
                + plainName().toLowerCase(Locale.ENGLISH).replace(' ', '_');
    }

    public static class Smoker extends TileEntityFurnaceVariant {
        @Override
        public FurnaceKind kind() {
            return FurnaceKind.SMOKER;
        }

        @Override
        protected String plainName() {
            return "Smoker";
        }
    }

    public static class Blast extends TileEntityFurnaceVariant {
        @Override
        public FurnaceKind kind() {
            return FurnaceKind.BLAST_FURNACE;
        }

        @Override
        protected String plainName() {
            return "Blast Furnace";
        }
    }
}
