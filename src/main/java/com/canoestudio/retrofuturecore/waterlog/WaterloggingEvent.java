package com.canoestudio.retrofuturecore.waterlog;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import net.minecraftforge.fml.common.eventhandler.Event;

import javax.annotation.Nullable;

public abstract class WaterloggingEvent extends Event {

    public enum Cause {
        BUCKET,
        DISPENSER,
        SPONGE
    }

    private final World world;
    private final BlockPos pos;
    private final IBlockState state;
    private final Cause cause;
    @Nullable
    private final EntityPlayer player;

    protected WaterloggingEvent(World world, BlockPos pos, IBlockState state, Cause cause, @Nullable EntityPlayer player) {
        this.world = world;
        this.pos = pos.toImmutable();
        this.state = state;
        this.cause = cause;
        this.player = player;
    }

    public World getWorld() {
        return this.world;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public IBlockState getState() {
        return this.state;
    }

    public Cause getCause() {
        return this.cause;
    }

    @Nullable
    public EntityPlayer getPlayer() {
        return this.player;
    }

    @Cancelable
    public static class Fill extends WaterloggingEvent {
        public Fill(World world, BlockPos pos, IBlockState state, Cause cause, @Nullable EntityPlayer player) {
            super(world, pos, state, cause, player);
        }
    }

    @Cancelable
    public static class Drain extends WaterloggingEvent {
        public Drain(World world, BlockPos pos, IBlockState state, Cause cause, @Nullable EntityPlayer player) {
            super(world, pos, state, cause, player);
        }
    }

    public static boolean fill(World world, BlockPos pos, IBlockState state, Cause cause, @Nullable EntityPlayer player) {
        return !MinecraftForge.EVENT_BUS.post(new Fill(world, pos, state, cause, player));
    }

    public static boolean drain(World world, BlockPos pos, IBlockState state, Cause cause, @Nullable EntityPlayer player) {
        return !MinecraftForge.EVENT_BUS.post(new Drain(world, pos, state, cause, player));
    }
}
