package com.canoestudio.retrofuturegamedrops.sulfur;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

public class BlockSulfurStone extends Block {

    public BlockSulfurStone(MapColor color, SoundType sound) {
        super(Material.ROCK, color);
        setHardness(1.5F);
        // 1.12.2 stores resistance tripled and reports it fifthed: 10 here is a modern 6.
        setResistance(10.0F);
        setSoundType(sound);
        setHarvestLevel("pickaxe", 0);
    }
}
