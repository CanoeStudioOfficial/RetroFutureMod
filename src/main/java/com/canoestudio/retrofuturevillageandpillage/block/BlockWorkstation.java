package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class BlockWorkstation extends Block {

    public static final PropertyDirection FACING =
            PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    private final boolean cutout;

    public BlockWorkstation(Material material, SoundType sound, float hardness) {
        this(material, sound, hardness, false);
    }

    public BlockWorkstation(Material material, SoundType sound, float hardness, boolean cutout) {
        super(material);

        this.cutout = cutout;

        setHardness(hardness);
        setResistance(hardness * 5.0F);
        setSoundType(sound);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return this.cutout ? BlockRenderLayer.CUTOUT : BlockRenderLayer.SOLID;
    }
}
