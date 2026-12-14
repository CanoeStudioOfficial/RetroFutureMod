package com.canoestudio.retrofuturevillageandpillage.cat;

import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import java.util.Collections;

public class EntityAICatTempt extends EntityAITempt {

    private final EntityCat cat;

    public EntityAICatTempt(EntityCat cat, double speed, boolean scared) {
        super(cat, speed, scared, Collections.singleton(Items.FISH));
        this.cat = cat;
    }

    @Override
    protected boolean isTempting(ItemStack stack) {
        return CatContent.isFish(stack);
    }

    @Override
    public boolean shouldExecute() {
        return !this.cat.isTamed() && super.shouldExecute();
    }
}
