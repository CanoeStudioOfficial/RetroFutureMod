package com.canoestudio.retrofuturevillageandpillage.building;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

public final class BlockSmoothStone extends Block {

    BlockSmoothStone(BuildingTable.MapTint tint) {
        super(Material.ROCK, mapColor(tint));
        setHardness(2.0F);
        setResistance(10.0F);
        setSoundType(SoundType.STONE);
        setHarvestLevel("pickaxe", 0);
    }

    private static MapColor mapColor(BuildingTable.MapTint tint) {
        switch (tint) {
            case SAND:
                return MapColor.SAND;
            case ADOBE:
                return MapColor.ADOBE;
            case QUARTZ:
                return MapColor.QUARTZ;
            default:
                return MapColor.STONE;
        }
    }
}
