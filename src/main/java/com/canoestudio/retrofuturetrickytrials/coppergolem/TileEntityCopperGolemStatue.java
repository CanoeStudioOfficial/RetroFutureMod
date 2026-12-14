package com.canoestudio.retrofuturetrickytrials.coppergolem;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class TileEntityCopperGolemStatue extends net.minecraft.tileentity.TileEntity {

    @Nullable
    String customName;

    @Nullable
    public String getCustomName() {
        return this.customName;
    }

    void createStatue(EntityCopperGolem golem) {
        this.customName = golem.hasCustomName() ? golem.getCustomNameTag() : null;
        markDirty();
    }

    EntityCopperGolem removeStatue(IBlockState state) {
        EntityCopperGolem golem = new EntityCopperGolem(this.world);
        if (this.customName != null) {
            golem.setCustomNameTag(this.customName);
        }
        BlockPos p = getPos();
        float yaw = state.getValue(BlockCopperGolemStatue.FACING).getHorizontalAngle();
        golem.setLocationAndAngles(p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D, yaw, 0.0F);
        golem.rotationYawHead = yaw;
        golem.renderYawOffset = yaw;
        golem.playSpawnSound();
        return golem;
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return !(newState.getBlock() instanceof BlockCopperGolemStatue);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.customName = tag.hasKey("CustomName", 8) ? tag.getString("CustomName") : null;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (this.customName != null) {
            tag.setString("CustomName", this.customName);
        }
        return tag;
    }
}
