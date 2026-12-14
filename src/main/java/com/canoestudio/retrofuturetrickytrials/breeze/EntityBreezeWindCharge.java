package com.canoestudio.retrofuturetrickytrials.breeze;

import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.WindBurst;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

public class EntityBreezeWindCharge extends EntityAbstractWindCharge {

    static final WindBurst.Settings BURST = new WindBurst.Settings(3.0F, 1.0F, true,
            Content.sound("entity.breeze.wind_burst"), true, e -> e instanceof EntityBreeze);

    public EntityBreezeWindCharge(World world) {
        super(world);
    }

    public EntityBreezeWindCharge(World world, EntityLivingBase owner) {
        super(world, owner);
    }

    @Override
    protected WindBurst.Settings burst() {
        return BURST;
    }
}
