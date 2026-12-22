package com.canoestudio.retrofuturetrickytrials.spear;

import net.minecraft.entity.EntityLiving;

/**
 * A mount that finds its own way where its rider sends it. In 1.21.11 a mob that steers uses its vehicle's navigation as
 * its own. 1.12.2's rider has one of its own, which starts from its seat: it never arrives where the mount stops short,
 * and finds nothing at all from a mount standing on an edge. {@link EntityAISpearUse} asks the mount instead.
 */
public interface SteeredMount {

    /** @return true if this mob steers */
    boolean isSteeredBy(EntityLiving rider);

    /** Asked every tick: sets off, or goes on if already on the way there. */
    void steerTo(double x, double y, double z, double speed);

    /** @return true when it is as near as it gets, or found no way */
    boolean hasArrived();

    void stopSteering();
}
