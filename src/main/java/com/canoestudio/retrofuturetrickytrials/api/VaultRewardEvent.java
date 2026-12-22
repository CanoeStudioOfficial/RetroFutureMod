package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.util.List;

/**
 * A player unlocked a vault with its key and its loot table was rolled. The list is what the vault will eject, one item
 * per second; add, remove or change stacks. An empty list keeps the key and lets the player try again, as a vault does
 * when its table gives nothing. Fired on {@code MinecraftForge.EVENT_BUS}, server side.
 */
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

    /** @return the loot table rolled */
    public String getLootTable() {
        return this.lootTable;
    }

    /** @return the items to eject, a list you may change */
    public List<ItemStack> getItems() {
        return this.items;
    }
}
