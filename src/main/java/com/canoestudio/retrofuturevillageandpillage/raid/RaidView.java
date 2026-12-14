package com.canoestudio.retrofuturevillageandpillage.raid;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public interface RaidView {

    @Nullable
    Raid raidAt(World world, BlockPos pos);

    boolean inRaid(Entity entity);

    interface Raid {

        boolean isActive();

        boolean isVictory();

        boolean isLoss();

        boolean isStopped();

        boolean hasFirstWaveSpawned();
    }

    RaidView NONE = new RaidView() {
        @Nullable
        @Override
        public Raid raidAt(World world, BlockPos pos) {
            return null;
        }

        @Override
        public boolean inRaid(Entity entity) {
            return false;
        }
    };
}
