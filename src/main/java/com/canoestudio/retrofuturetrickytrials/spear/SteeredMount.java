package com.canoestudio.retrofuturetrickytrials.spear;

import net.minecraft.entity.EntityLiving;

public interface SteeredMount {

    boolean isSteeredBy(EntityLiving rider);

    void steerTo(double x, double y, double z, double speed);

    boolean hasArrived();

    void stopSteering();
}
