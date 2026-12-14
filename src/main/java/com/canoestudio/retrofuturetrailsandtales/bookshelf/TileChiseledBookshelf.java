package com.canoestudio.retrofuturetrailsandtales.bookshelf;

import com.canoestudio.retrofuturecore.gameevent.GameEvent;
import com.canoestudio.retrofuturetrailsandtales.common.Vibrations;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class TileChiseledBookshelf extends TileEntity {

    public static final int SLOTS = 6;

    private int lastSlot = -1;

    private final ItemStackHandler books = new ItemStackHandler(SLOTS) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return isBook(stack);
        }

        @Override
        @Nonnull
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (!isBook(stack)) {
                return stack;
            }
            return super.insertItem(slot, stack.copy(), simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            TileChiseledBookshelf.this.changed(slot);
        }
    };

    public static boolean isBook(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.BOOK || item == Items.WRITTEN_BOOK || item == Items.WRITABLE_BOOK
                || item == Items.ENCHANTED_BOOK || item == Items.KNOWLEDGE_BOOK) {
            return true;
        }
        for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(stack)) {
            if ("bookshelfBook".equals(net.minecraftforge.oredict.OreDictionary.getOreName(id))) {
                return true;
            }
        }
        return false;
    }

    public ItemStack book(int slot) {
        return this.books.getStackInSlot(slot);
    }

    public boolean occupied(int slot) {
        return !this.books.getStackInSlot(slot).isEmpty();
    }

    public void put(int slot, ItemStack stack) {
        ItemStack one = stack.copy();
        one.setCount(1);
        this.books.setStackInSlot(slot, one);
    }

    public ItemStack take(int slot) {
        ItemStack out = this.books.getStackInSlot(slot);
        this.books.setStackInSlot(slot, ItemStack.EMPTY);
        return out;
    }

    public int signal() {
        return this.lastSlot + 1;
    }

    private void changed(int slot) {
        this.lastSlot = slot;
        markDirty();
        World world = getWorld();
        if (world != null) {
            IBlockState state = world.getBlockState(this.pos);
            world.notifyBlockUpdate(this.pos, state, state, 3);
            world.updateComparatorOutputLevel(this.pos, state.getBlock());
            // 1.20's updateState: block_change for any change of the books (players, hoppers), the new state as context.
            Vibrations.block(world, GameEvent.BLOCK_CHANGE, this.pos, null, state.getActualState(world, this.pos));
        }
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    // ---------------------------------------------------------------------------------------------

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.books.deserializeNBT(tag.getCompoundTag("Items"));
        this.lastSlot = tag.hasKey("last_interacted_slot") ? tag.getInteger("last_interacted_slot") : -1;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Items", this.books.serializeNBT());
        tag.setInteger("last_interacted_slot", this.lastSlot);
        return tag;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
        if (this.world != null) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, facing);
    }

    @Override
    @Nullable
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast((IItemHandler) this.books);
        }
        return super.getCapability(capability, facing);
    }
}
