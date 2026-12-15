package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundEvent;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;

public class TileEntityBarrel extends TileEntityLockableLoot {

    private static final int SIZE = 27;

    private NonNullList<ItemStack> contents = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    private int viewers;

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.contents) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.contents;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    private static final String NAME_KEY = "container.retrofuturevillageandpillage.barrel";

    @Override
    public String getName() {
        return hasCustomName() ? this.customName : NAME_KEY;
    }

    @Override
    public net.minecraft.util.text.ITextComponent getDisplayName() {
        return new net.minecraft.util.text.TextComponentString(
                hasCustomName() ? this.customName : Names.translateOr(NAME_KEY, "Barrel"));
    }

    @Override
    public Container createContainer(InventoryPlayer playerInventory, EntityPlayer player) {
        fillWithLoot(player);
        return new ContainerChest(playerInventory, this, player);
    }

    @Override
    public String getGuiID() {
        return "minecraft:chest";
    }

    // ------------------------------------------------------------- open state

    @Override
    public void openInventory(EntityPlayer player) {
        if (player.isSpectator()) {
            return;
        }

        if (this.viewers < 0) {
            this.viewers = 0;
        }

        this.viewers++;
        if (this.viewers == 1) {
            setOpen(true, ModSounds.barrelOpen);
        }
    }

    @Override
    public void closeInventory(EntityPlayer player) {
        if (player.isSpectator()) {
            return;
        }

        this.viewers--;
        if (this.viewers <= 0) {
            this.viewers = 0;
            setOpen(false, ModSounds.barrelClose);
        }
    }

    private void setOpen(boolean open, SoundEvent sound) {
        IBlockState state = this.world.getBlockState(this.pos);
        if (!(state.getBlock() instanceof BlockBarrel) || state.getValue(BlockBarrel.OPEN) == open) {
            return;
        }

        this.world.setBlockState(this.pos, state.withProperty(BlockBarrel.OPEN, open), 3);
        this.world.playSound(null, this.pos, sound, SoundCategory.BLOCKS,
                0.5F, this.world.rand.nextFloat() * 0.1F + 0.9F);
    }

    @Override
    public boolean shouldRefresh(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
                                 IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    // -------------------------------------------------------------------- nbt

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.contents = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        // TileEntityLockableLoot keeps the name in a field but leaves saving it to each block, as the chest does.
        if (compound.hasKey("CustomName", 8)) {
            this.customName = compound.getString("CustomName");
        }

        if (!checkLootAndRead(compound)) {
            ItemStackHelper.loadAllItems(compound, this.contents);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        if (hasCustomName()) {
            compound.setString("CustomName", this.customName);
        }

        if (!checkLootAndWrite(compound)) {
            ItemStackHelper.saveAllItems(compound, this.contents);
        }

        return compound;
    }
}
