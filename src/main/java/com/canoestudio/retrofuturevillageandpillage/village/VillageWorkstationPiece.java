package com.canoestudio.retrofuturevillageandpillage.village;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraft.world.gen.structure.template.TemplateManager;

import javax.annotation.Nullable;

import java.util.Random;

public abstract class VillageWorkstationPiece extends StructureVillagePieces.Village {

    private static final String WORKSTATION = "Workstation";

    private String workstation = "";

    public VillageWorkstationPiece() {
    }

    protected VillageWorkstationPiece(StructureVillagePieces.Start start, int type, Random random,
                                      StructureBoundingBox box, EnumFacing facing) {
        super(start, type);

        setCoordBaseMode(facing);
        this.boundingBox = box;
        this.workstation = WorkstationPool.nameOf(WorkstationPool.pick(random));
    }

    @Override
    protected void writeStructureToNBT(NBTTagCompound tag) {
        super.writeStructureToNBT(tag);
        tag.setString(WORKSTATION, this.workstation);
    }

    @Override
    protected void readStructureFromNBT(NBTTagCompound tag, TemplateManager templates) {
        super.readStructureFromNBT(tag, templates);
        this.workstation = tag.getString(WORKSTATION);
    }

    @Nullable
    protected Block workstation() {
        return WorkstationPool.byName(this.workstation);
    }

    protected boolean placeWorkstation(World world, StructureBoundingBox box, int x, int y, int z,
                                       EnumFacing facing) {
        Block block = workstation();
        if (block == null) {
            return false;
        }

        IBlockState state = block.getDefaultState();

        // Only the directional workstations carry a facing; asking the rest for one would throw.
        if (state.getPropertyKeys().contains(com.canoestudio.retrofuturevillageandpillage.block.BlockWorkstation.FACING)) {
            state = state.withProperty(
                    com.canoestudio.retrofuturevillageandpillage.block.BlockWorkstation.FACING, facing);
        }

        setBlockState(world, state, x, y, z, box);
        return true;
    }
}
