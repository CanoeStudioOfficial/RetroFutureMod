package com.canoestudio.retrofuturetrickytrials.breeze;

import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.WindBurst;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

public class EntityWindCharge extends EntityAbstractWindCharge {

    static final WindBurst.Settings BURST = new WindBurst.Settings(1.2F, 1.22F, false,
            Content.sound("entity.wind_charge.wind_burst"), true, e -> e instanceof EntityBreeze);

    public EntityWindCharge(World world) {
        super(world);
    }

    public EntityWindCharge(World world, EntityLivingBase owner) {
        super(world, owner);
    }

    public EntityWindCharge(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    protected WindBurst.Settings burst() {
        return BURST;
    }
}
