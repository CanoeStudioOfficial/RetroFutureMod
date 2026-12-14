package com.canoestudio.retrofuturethewildupdate.frog;

import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

public class BlockFroglight extends BlockRotatedPillar {

    public static final Material MATERIAL = new Material(MapColor.SAND);

    public BlockFroglight(MapColor color) {
        super(MATERIAL, color);
        this.setHardness(0.3F);
        this.setLightLevel(1.0F);
        this.setSoundType(FrogSounds.FROGLIGHT);
    }
}
