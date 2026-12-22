package com.canoestudio.retrofuturecore.worldgen.pack.feature;

import com.canoestudio.retrofuturecore.worldgen.pack.block.Pos;
import com.canoestudio.retrofuturecore.worldgen.pack.noise.Rng;

/** Something put into the world after its terrain: a tree, an ore, a patch of flowers. */
public abstract class Feature {
    /** @return whether anything was placed */
    public abstract boolean place(Region r, Rng random, Pos at);
}
