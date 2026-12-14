package com.canoestudio.retrofutureupdateaquatic.fish;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import javax.annotation.Nullable;

final class EntityAIFishSwim extends EntityAIWander {

    private final EntityAbstractFish fish;

    EntityAIFishSwim(EntityAbstractFish fish) {
        super(fish, 1.0D, 40);
        this.fish = fish;
    }

    @Override
    public boolean shouldExecute() {
        return this.fish.canRandomSwim() && super.shouldExecute();
    }

    @Override
    @Nullable
    protected Vec3d getPosition() {
        Vec3d target = RandomPositionGenerator.findRandomTarget(this.entity, 10, 7);
        for (int i = 0; target != null && !Waterlogging.hasWater(this.entity.world, new BlockPos(target)) && i++ < 10; ) {
            target = RandomPositionGenerator.findRandomTarget(this.entity, 10, 7);
        }
        return target;
    }
}
