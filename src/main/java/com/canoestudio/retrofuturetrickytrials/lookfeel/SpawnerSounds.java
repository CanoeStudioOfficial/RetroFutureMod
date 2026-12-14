package com.canoestudio.retrofuturetrickytrials.lookfeel;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;

import net.minecraft.block.SoundType;
import net.minecraft.init.Blocks;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

public final class SpawnerSounds {

    public static final SoundType SPAWNER = Content.soundType("spawner", 1.0F, 1.0F);

    private SpawnerSounds() {
    }

    static void apply() {
        try {
            ObfuscationReflectionHelper.setPrivateValue(net.minecraft.block.Block.class, Blocks.MOB_SPAWNER, SPAWNER, "field_149762_H");
        } catch (RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("Look and feel: could not give the spawner its 1.21.2 sounds.", e);
        }
    }
}
