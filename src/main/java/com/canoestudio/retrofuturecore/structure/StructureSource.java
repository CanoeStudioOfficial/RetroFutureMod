package com.canoestudio.retrofuturecore.structure;

import net.minecraft.world.World;

import javax.annotation.Nullable;

public interface StructureSource {

    @Nullable
    StartRule startRule(World world, String kind);
}
