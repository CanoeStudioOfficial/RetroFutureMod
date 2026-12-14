package com.canoestudio.retrofutureupdateaquatic.turtle;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class ItemScute extends Item {

    public static final String RENAMED_IN = "1.20.5";

    @Override
    public String getTranslationKey(ItemStack stack) {
        return Presentation.isAtLeast(RENAMED_IN) ? "item.retrofutureupdateaquatic.turtle_scute" : super.getTranslationKey(stack);
    }
}
