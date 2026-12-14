package com.canoestudio.retrofuturecore.terrain;

import net.minecraft.world.World;

import javax.annotation.Nullable;

public interface TerrainSource {

    @Nullable
    ColumnTerrain columnTerrain(World world);
}
