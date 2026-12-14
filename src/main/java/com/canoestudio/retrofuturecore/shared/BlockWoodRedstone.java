package com.canoestudio.retrofuturecore.shared;

import net.minecraft.block.BlockButtonWood;
import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public final class BlockWoodRedstone {

    private BlockWoodRedstone() {
    }

    public static class Trapdoor extends BlockTrapDoor implements com.canoestudio.retrofuturecore.waterlog.Waterloggable {

        public final Wood wood;

        public Trapdoor(Wood wood) {
            super(Material.WOOD);
            this.wood = wood;
            this.setHardness(3.0F);
            this.setSoundType(SoundType.WOOD);
            this.disableStats();
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.wood.planks.getMapColor();
        }
    }

    public static class Button extends BlockButtonWood {

        public final Wood wood;

        public Button(Wood wood) {
            this.wood = wood;
            this.setHardness(0.5F);
            this.setSoundType(SoundType.WOOD);
        }
    }

    public static class PressurePlate extends BlockPressurePlate {

        public final Wood wood;

        public PressurePlate(Wood wood) {
            super(Material.WOOD, Sensitivity.EVERYTHING);
            this.wood = wood;
            this.setHardness(0.5F);
            this.setSoundType(SoundType.WOOD);
        }

        @Override
        @SuppressWarnings("deprecation")
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.wood.planks.getMapColor();
        }
    }
}
