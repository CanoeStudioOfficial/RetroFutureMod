package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class TileEntityLectern extends TileEntity {

    private ItemStack book = ItemStack.EMPTY;
    private int page;
    private int pages;

    public ItemStack getBook() {
        return this.book;
    }

    public boolean hasBook() {
        Item item = this.book.getItem();
        return item == Items.WRITABLE_BOOK || item == Items.WRITTEN_BOOK;
    }

    public int getPage() {
        return this.page;
    }

    public int getPages() {
        return this.pages;
    }

    public void setBook(ItemStack stack) {
        setBook(stack, 0);
    }

    public void setBook(ItemStack stack, int openAt) {
        this.book = stack;
        this.pages = pagesIn(stack);
        this.page = MathHelper.clamp(openAt, 0, Math.max(this.pages - 1, 0));
        sync();
    }

    public ItemStack removeBook() {
        ItemStack taken = this.book;

        this.book = ItemStack.EMPTY;
        this.page = 0;
        this.pages = 0;
        sync();

        return taken;
    }

    public void setPage(int wanted) {
        int clamped = MathHelper.clamp(wanted, 0, Math.max(this.pages - 1, 0));

        if (clamped == this.page) {
            return;
        }

        this.page = clamped;
        sync();

        if (this.world != null && !this.world.isRemote) {
            BlockLectern.pulse(this.world, this.pos, this.world.getBlockState(this.pos));
        }
    }

    public int comparatorLevel() {
        float progress = this.pages > 1 ? this.page / (float) (this.pages - 1) : 1.0F;
        return MathHelper.floor(progress * 14.0F) + (hasBook() ? 1 : 0);
    }

    private static int pagesIn(ItemStack stack) {
        Item item = stack.getItem();

        if (item != Items.WRITABLE_BOOK && item != Items.WRITTEN_BOOK) {
            return 0;
        }

        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return 0;
        }

        // Both kinds keep their text in a list of strings under the same key; a written book's are
        // JSON components and a draft's are plain, but either way the count is the page count.
        return tag.getTagList("pages", 8).tagCount();
    }

    private void sync() {
        markDirty();

        if (this.world != null && !this.world.isRemote) {
            IBlockState state = this.world.getBlockState(this.pos);
            this.world.notifyBlockUpdate(this.pos, state, state, 3);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);

        this.book = compound.hasKey("Book", 10)
                ? new ItemStack(compound.getCompoundTag("Book"))
                : ItemStack.EMPTY;

        this.pages = pagesIn(this.book);
        this.page = MathHelper.clamp(compound.getInteger("Page"), 0, Math.max(this.pages - 1, 0));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);

        if (!this.book.isEmpty()) {
            compound.setTag("Book", this.book.writeToNBT(new NBTTagCompound()));
            compound.setInteger("Page", this.page);
        }

        return compound;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox() {
        return new net.minecraft.util.math.AxisAlignedBB(this.pos).grow(1.0D);
    }

    public boolean isUsableBy(EntityPlayer player) {
        return this.world.getTileEntity(this.pos) == this
                && hasBook()
                && player.getDistanceSq(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D,
                        this.pos.getZ() + 0.5D) <= 64.0D;
    }
}
