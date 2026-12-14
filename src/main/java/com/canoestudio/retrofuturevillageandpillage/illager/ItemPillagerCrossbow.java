package com.canoestudio.retrofuturevillageandpillage.illager;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;

public final class ItemPillagerCrossbow extends Item {

    public ItemPillagerCrossbow() {
        setMaxStackSize(1);
        // Drawn with an arrow in it while loaded, as 1.14's crossbow is.
        addPropertyOverride(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "charged"),
                (stack, world, entity) -> Crossbows.isCharged(stack) ? 1.0F : 0.0F);
    }
}
