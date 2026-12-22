package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * A trial chamber is placing a vault, after the pack's {@code chambers.json} rules and those added through
 * {@link TrialChambersApi}. Set another loot table or key. Fired on {@code MinecraftForge.EVENT_BUS} during world
 * generation: read the world only around {@link #getPos()}.
 */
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

    /** @return the chamber's start chunk, packed as {@code ChunkPos.asLong} */
    public long getChamber() {
        return this.chamber;
    }

    /** @return true for the ominous vault */
    public boolean isOminous() {
        return this.ominous;
    }

    /** @return the loot table it gives: a 1.21 file's name, or any 1.12.2 loot table */
    public String getLootTable() {
        return this.lootTable;
    }

    public void setLootTable(String lootTable) {
        this.lootTable = lootTable;
    }

    /** @return the key it takes (its count is how many one unlock uses) */
    public ItemStack getKeyItem() {
        return this.keyItem;
    }

    public void setKeyItem(ItemStack keyItem) {
        this.keyItem = keyItem.copy();
    }
}
