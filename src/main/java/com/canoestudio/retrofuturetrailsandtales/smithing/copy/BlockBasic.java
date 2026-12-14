// Copied from CavesAndCliffsBackport/src/main/java/com/canoestudio/cavesandcliffsbackport/common/BlockBasic.java by tools/smithing/copy_from_owner.py; edit the owner's file, not this one.
package com.canoestudio.retrofuturetrailsandtales.smithing.copy;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

public class BlockBasic extends Block {

    public BlockBasic(Material material, MapColor color, SoundType sound, float hardness, float resistance) {
        super(material, color);
        setSoundType(sound);
        setHardness(hardness);
        resistance(this, resistance);
    }

    public static <B extends Block> B resistance(B block, float javaResistance) {
        block.setResistance(javaResistance * 5.0F / 3.0F);
        return block;
    }
}
