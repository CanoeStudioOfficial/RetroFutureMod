package com.canoestudio.retrofuturebuzzybees.nestgen;

import com.canoestudio.retrofuturecore.terrain.DecorationSource;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;

import net.minecraft.world.World;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;

public final class GeneratorNests {

    private GeneratorNests() {
    }

    public static boolean scans(World world, @Nullable IChunkGenerator generator) {
        return FlatWorlds.decoration(world) && !DecorationSource.places(world, generator, "bee_nest");
    }
}
