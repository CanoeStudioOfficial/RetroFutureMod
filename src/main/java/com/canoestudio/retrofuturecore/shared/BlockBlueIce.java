package com.canoestudio.retrofuturecore.shared;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

import java.util.Random;

public class BlockBlueIce extends Block {

    public BlockBlueIce() {
        super(Material.PACKED_ICE, MapColor.ICE);
        this.setHardness(2.8F);
        this.setSoundType(SoundType.GLASS);
        this.slipperiness = 0.989F;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }
}
