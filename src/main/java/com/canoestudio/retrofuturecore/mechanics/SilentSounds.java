package com.canoestudio.retrofuturecore.mechanics;

import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public final class SilentSounds {

    private static Entity doorMob;
    private static Entity wither;
    private static Entity chorusEater;
    private static Boolean on;

    private SilentSounds() {
    }

    public static boolean on() {
        if (on == null) {
            on = Presentation.installedNewest().isAtLeast("26.4");
        }
        return on;
    }

    static boolean silent(Entity e) {
        return e != null && e.isSilent() && on();
    }

    // --- EntityAIBreakDoor.updateTask ------------------------------------------------------------

    public static void door(Entity mob) {
        doorMob = mob;
    }

    public static void doorEvent(World world, int type, BlockPos pos, int data) {
        if (silent(doorMob) && (type == 1021 || type == 2001)) {
            if (type == 2001 && world instanceof WorldServer) {
                // 26.4's LevelEvent 2014: the break particles only.
                IBlockState state = Block.getBlockById(data).getDefaultState();
                ((WorldServer) world).spawnParticle(EnumParticleTypes.BLOCK_CRACK, pos.getX() + 0.5D, pos.getY() + 0.5D,
                        pos.getZ() + 0.5D, 40, 0.25D, 0.25D, 0.25D, 0.0D, Block.getStateId(state));
            }
            return;
        }
        world.playEvent(type, pos, data);
    }

    // --- EntityWither.updateAITasks --------------------------------------------------------------

    public static void wither(Entity boss) {
        wither = boss;
    }

    public static void witherEvent(World world, EntityPlayer player, int type, BlockPos pos, int data) {
        if (type == 1022 && silent(wither)) {
            return;
        }
        world.playEvent(player, type, pos, data);
    }

    // --- ItemChorusFruit.onItemUseFinish ---------------------------------------------------------

    public static void chorus(Entity eater) {
        chorusEater = eater;
    }

    public static void chorusSound(World world, EntityPlayer player, double x, double y, double z, SoundEvent sound,
            SoundCategory category, float volume, float pitch) {
        if (silent(chorusEater)) {
            return;
        }
        world.playSound(player, x, y, z, sound, category, volume, pitch);
    }
}
