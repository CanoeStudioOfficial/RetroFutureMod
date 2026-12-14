package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class ContainerLectern extends Container {

    public static final int BUTTON_PREVIOUS_PAGE = 1;
    public static final int BUTTON_NEXT_PAGE = 2;
    public static final int BUTTON_TAKE_BOOK = 3;

    public static final int BUTTON_GOTO_PAGE = 100;

    private static final int PROPERTY_PAGE = 0;

    private final TileEntityLectern lectern;

    private int page;
    private int lastSentPage = Integer.MIN_VALUE;

    public ContainerLectern(TileEntityLectern lectern) {
        this.lectern = lectern;
        this.page = lectern.getPage();
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int id) {
        if (id >= BUTTON_GOTO_PAGE) {
            turnTo(id - BUTTON_GOTO_PAGE);
            return true;
        }

        switch (id) {
            case BUTTON_PREVIOUS_PAGE:
                turnTo(this.page - 1);
                return true;

            case BUTTON_NEXT_PAGE:
                turnTo(this.page + 1);
                return true;

            case BUTTON_TAKE_BOOK:
                return takeBook(player);

            default:
                return false;
        }
    }

    private void turnTo(int wanted) {
        if (this.lectern.getWorld() != null && this.lectern.getWorld().isRemote) {
            this.page = Math.max(wanted, 0);
            return;
        }

        this.lectern.setPage(wanted);
        this.page = this.lectern.getPage();
        detectAndSendChanges();
    }

    private boolean takeBook(EntityPlayer player) {
        if (player.world.isRemote) {
            return true;
        }

        if (!player.capabilities.allowEdit) {
            return false;
        }

        ItemStack book = this.lectern.removeBook();
        BlockLectern.setHasBook(player.world, this.lectern.getPos(),
                player.world.getBlockState(this.lectern.getPos()), false);

        if (!book.isEmpty() && !player.inventory.addItemStackToInventory(book)) {
            player.dropItem(book, false);
        }

        player.closeScreen();
        return true;
    }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        listener.sendWindowProperty(this, PROPERTY_PAGE, this.page);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();

        if (this.page != this.lastSentPage) {
            for (IContainerListener listener : this.listeners) {
                listener.sendWindowProperty(this, PROPERTY_PAGE, this.page);
            }
            this.lastSentPage = this.page;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int data) {
        if (id == PROPERTY_PAGE) {
            this.page = data;
        }
    }

    @SideOnly(Side.CLIENT)
    public int getPage() {
        return this.page;
    }

    @SideOnly(Side.CLIENT)
    public ItemStack getBook() {
        return this.lectern.getBook();
    }

    @SideOnly(Side.CLIENT)
    public net.minecraft.util.math.BlockPos getLecternPos() {
        return this.lectern.getPos();
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return this.lectern.isUsableBy(player);
    }
}
