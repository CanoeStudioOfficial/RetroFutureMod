package com.canoestudio.retrofuturetrickytrials.api;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * @deprecated use {@link com.canoestudio.retrofuturecore.api.trial.ChamberVaultEvent}; kept as a subclass so
 * listeners registered for either class receive it.
 */
@Deprecated
public class ChamberVaultEvent extends com.canoestudio.retrofuturecore.api.trial.ChamberVaultEvent {

    public ChamberVaultEvent(World world, BlockPos pos, long chamber, boolean ominous, String lootTable, ItemStack keyItem) {
        super(world, pos, chamber, ominous, lootTable, keyItem);
    }
}
