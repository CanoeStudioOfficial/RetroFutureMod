package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.Event;

public class ChamberVaultEvent extends Event {

    private final World world;
    private final BlockPos pos;
    private final long chamber;
    private final boolean ominous;
    private String lootTable;
    private ItemStack keyItem;

    public ChamberVaultEvent(World world, BlockPos pos, long chamber, boolean ominous, String lootTable, ItemStack keyItem) {
        this.world = world;
        this.pos = pos;
        this.chamber = chamber;
        this.ominous = ominous;
        this.lootTable = lootTable;
        this.keyItem = keyItem;
    }

    public World getWorld() {
        return this.world;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public long getChamber() {
        return this.chamber;
    }

    public boolean isOminous() {
        return this.ominous;
    }

    public String getLootTable() {
        return this.lootTable;
    }

    public void setLootTable(String lootTable) {
        this.lootTable = lootTable;
    }

    public ItemStack getKeyItem() {
        return this.keyItem;
    }

    public void setKeyItem(ItemStack keyItem) {
        this.keyItem = keyItem.copy();
    }
}
