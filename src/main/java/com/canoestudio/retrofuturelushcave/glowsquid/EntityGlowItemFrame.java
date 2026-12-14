package com.canoestudio.retrofuturelushcave.glowsquid;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

public class EntityGlowItemFrame extends EntityItemFrame implements IEntityAdditionalSpawnData {

    public EntityGlowItemFrame(World world) {
        super(world);
    }

    public EntityGlowItemFrame(World world, BlockPos pos, EnumFacing facing) {
        super(world, pos, facing);
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (sound == SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM) {
            sound = GlowSquidContent.frameAddItem;
        } else if (sound == SoundEvents.ENTITY_ITEMFRAME_BREAK) {
            sound = GlowSquidContent.frameBreak;
        } else if (sound == SoundEvents.ENTITY_ITEMFRAME_PLACE) {
            sound = GlowSquidContent.framePlace;
        } else if (sound == SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM) {
            sound = GlowSquidContent.frameRemoveItem;
        } else if (sound == SoundEvents.ENTITY_ITEMFRAME_ROTATE_ITEM) {
            sound = GlowSquidContent.frameRotateItem;
        }
        super.playSound(sound, volume, pitch);
    }

    @Override
    public void dropItemOrSelf(@Nullable Entity breaker, boolean dropSelf) {
        boolean creative = breaker instanceof EntityPlayer && ((EntityPlayer) breaker).capabilities.isCreativeMode;
        if (dropSelf && !creative && this.world.getGameRules().getBoolean("doEntityDrops")) {
            this.entityDropItem(new ItemStack(GlowSquidContent.glowItemFrame), 0.0F);
        }
        super.dropItemOrSelf(breaker, false);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        ItemStack held = this.getDisplayedItem();
        return held.isEmpty() ? new ItemStack(GlowSquidContent.glowItemFrame) : held.copy();
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(this.hangingPosition.toLong());
        buffer.writeByte(this.facingDirection == null ? 0 : this.facingDirection.getHorizontalIndex());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        this.hangingPosition = BlockPos.fromLong(buffer.readLong());
        this.updateFacingWithBoundingBox(EnumFacing.byHorizontalIndex(buffer.readByte()));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getBrightnessForRender() {
        int light = super.getBrightnessForRender();
        int block = Math.max(light >> 4 & 15, 5);
        return light & 0xFFFF0000 | block << 4;
    }
}
