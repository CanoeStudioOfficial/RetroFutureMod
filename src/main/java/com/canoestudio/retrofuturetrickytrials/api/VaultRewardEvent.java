package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.util.List;

public class VaultRewardEvent extends Event {

    private final WorldServer world;
    private final BlockPos vault;
    private final EntityPlayer player;
    private final boolean ominous;
    private final String lootTable;
    private final List<ItemStack> items;

    public VaultRewardEvent(WorldServer world, BlockPos vault, EntityPlayer player, boolean ominous, String lootTable, List<ItemStack> items) {
        this.world = world;
        this.vault = vault;
        this.player = player;
        this.ominous = ominous;
        this.lootTable = lootTable;
        this.items = items;
    }

    public WorldServer getWorld() {
        return this.world;
    }

    public BlockPos getVaultPos() {
        return this.vault;
    }

    public EntityPlayer getPlayer() {
        return this.player;
    }

    public boolean isOminous() {
        return this.ominous;
    }

    public String getLootTable() {
        return this.lootTable;
    }

    public List<ItemStack> getItems() {
        return this.items;
    }
}
