package com.canoestudio.retrofuturebuzzybees.honey;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

public class BlockHoneycomb extends Block {

    public BlockHoneycomb() {
        super(Material.CLAY, MapColor.ADOBE);
        setHardness(0.6F);
        setSoundType(HoneyContent.CORAL);
    }
}
