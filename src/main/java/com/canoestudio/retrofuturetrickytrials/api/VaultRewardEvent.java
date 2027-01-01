package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import java.util.List;

/**
 * @deprecated use {@link com.canoestudio.retrofuturecore.api.trial.VaultRewardEvent}; kept as a subclass so
 * listeners registered for either class receive it.
 */
@Deprecated
public class VaultRewardEvent extends com.canoestudio.retrofuturecore.api.trial.VaultRewardEvent {

    public VaultRewardEvent(WorldServer world, BlockPos vault, EntityPlayer player, boolean ominous, String lootTable, List<ItemStack> items) {
        super(world, vault, player, ominous, lootTable, items);
    }
}
