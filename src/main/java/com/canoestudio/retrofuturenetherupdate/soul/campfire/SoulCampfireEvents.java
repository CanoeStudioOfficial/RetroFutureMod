package com.canoestudio.retrofuturenetherupdate.soul.campfire;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.PotionTypes;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class SoulCampfireEvents {

    private SoulCampfireEvents() {
    }

    @SubscribeEvent
    public static void onArrow(ProjectileImpactEvent.Arrow event) {
        EntityArrow arrow = event.getArrow();
        RayTraceResult hit = event.getRayTraceResult();
        if (arrow.world.isRemote || !arrow.isBurning() || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        light(arrow.world, hit.getBlockPos());
    }

    @SubscribeEvent
    public static void onFireball(ProjectileImpactEvent.Fireball event) {
        EntityFireball ball = event.getFireball();
        RayTraceResult hit = event.getRayTraceResult();
        if (ball.world.isRemote || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || !(ball instanceof net.minecraft.entity.projectile.EntitySmallFireball)) {
            return;
        }
        if (!(ball.shootingEntity instanceof EntityPlayer)
                && !ball.world.getGameRules().getBoolean("mobGriefing")) {
            return;
        }
        light(ball.world, hit.getBlockPos());
    }

    @SubscribeEvent
    public static void onThrowable(ProjectileImpactEvent.Throwable event) {
        if (!(event.getThrowable() instanceof EntityPotion)) {
            return;
        }
        EntityPotion potion = (EntityPotion) event.getThrowable();
        RayTraceResult hit = event.getRayTraceResult();
        if (potion.world.isRemote || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || PotionUtils.getPotionFromItem(potion.getPotion()) != PotionTypes.WATER
                || !PotionUtils.getEffectsFromStack(potion.getPotion()).isEmpty()) {
            return;
        }
        World world = potion.world;
        BlockPos front = hit.getBlockPos().offset(hit.sideHit);
        douse(world, hit.getBlockPos());
        douse(world, front);
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            douse(world, front.offset(side));
        }
    }

    private static void light(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockSoulCampfire) {
            BlockSoulCampfire.ignite(world, pos, state);
        }
    }

    private static void douse(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (BlockSoulCampfire.isLit(state)) {
            BlockSoulCampfire.extinguish(world, pos, state, true);
        }
    }
}
