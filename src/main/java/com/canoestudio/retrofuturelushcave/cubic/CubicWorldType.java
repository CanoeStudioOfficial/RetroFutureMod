package com.canoestudio.retrofuturelushcave.cubic;

import com.canoestudio.retrofuturelushcave.height.WorldTypeCavesAndCliffs;
import com.canoestudio.retrofuturelushcave.terrain.ModernGenerator;
import com.canoestudio.retrofuturelushcave.terrain.ModernTerrain;
import io.github.opencubicchunks.cubicchunks.api.util.IntRange;
import io.github.opencubicchunks.cubicchunks.api.world.ICubicWorldType;
import io.github.opencubicchunks.cubicchunks.api.worldgen.ICubeGenerator;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;

public final class CubicWorldType extends WorldTypeCavesAndCliffs implements ICubicWorldType {

    CubicWorldType() {
    }

    @Nullable
    @Override
    public ICubeGenerator createCubeGenerator(World world) {
        ModernGenerator generator = ModernTerrain.generator(world);
        return generator == null ? null : new CubicGenerator((WorldServer) world, generator);
    }

    @Override
    public IntRange calculateGenerationHeightRange(WorldServer world) {
        return new IntRange(CubicSupport.MIN_Y, CubicSupport.MAX_Y);
    }

    @Override
    public boolean hasCubicGeneratorForWorld(World world) {
        return world instanceof WorldServer && ModernTerrain.of(world) != null;
    }
}
