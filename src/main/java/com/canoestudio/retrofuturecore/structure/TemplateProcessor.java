package com.canoestudio.retrofuturecore.structure;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Random;

@FunctionalInterface
public interface TemplateProcessor {

    @Nullable
    TemplateBlock process(World world, BlockPos pos, TemplateBlock block, Random random);
}
