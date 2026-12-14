package com.canoestudio.retrofuturetrailsandtales.misc;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockWall;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class StepSounds {

    private static final Set<String> COMBINATION = new HashSet<String>(Arrays.asList("moss_carpet",
            "nether_sprouts", "warped_roots", "crimson_roots"));
    private static final Set<String> INSIDE = new HashSet<String>(Arrays.asList("powder_snow", "sculk_vein", "glow_lichen",
            "waterlily", "lily_pad", "small_amethyst_bud", "pink_petals"));

    private static MethodHandle own;
    private static boolean broken;

    public static volatile String lastCombination;

    private StepSounds() {
    }

    public static boolean enabled() {
        return ModConfig.misc.enabled && ModConfig.misc.stepSounds && Presentation.isAtLeast("1.20");
    }

    public static boolean isCombination(Block block) {
        return block instanceof BlockCarpet || block == Blocks.SNOW_LAYER || tagged(COMBINATION, block);
    }

    public static boolean isInside(Block block) {
        return block == Blocks.WATERLILY || tagged(INSIDE, block);
    }

    private static boolean tagged(Set<String> set, Block block) {
        ResourceLocation id = block.getRegistryName();
        return id != null && set.contains(id.getPath());
    }

    public static void playStepSound(Entity entity, BlockPos pos, Block block) {
        if (entity instanceof EntityPlayer && enabled()) {
            BlockPos above = pos.up();
            IBlockState top = entity.world.getBlockState(above);
            Block topBlock = top.getBlock();
            if (isCombination(topBlock)) {
                IBlockState below = entity.world.getBlockState(pos);
                SoundType t = topBlock.getSoundType(top, entity.world, above, entity);
                entity.playSound(t.getStepSound(), t.getVolume() * 0.15F, t.getPitch());
                SoundType b = block.getSoundType(below, entity.world, pos, entity);
                entity.playSound(b.getStepSound(), b.getVolume() * 0.05F, b.getPitch() * 0.8F);
                lastCombination = topBlock.getRegistryName() + ">" + block.getRegistryName();
                return;
            }
            if (isInside(topBlock)) {
                SoundType t = topBlock.getSoundType(top, entity.world, above, entity);
                entity.playSound(t.getStepSound(), t.getVolume() * 0.15F, t.getPitch());
                return;
            }
        }
        callOwn(entity, pos, block);
    }

    public static volatile Block lastUnderwater;

    public static void swimSound(Entity entity, SoundEvent sound, float volume, float pitch) {
        entity.playSound(sound, volume, pitch);
        if (!(entity instanceof EntityPlayer) || !enabled()) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entity;
        if (!player.onGround && !player.isOnLadder()) {
            return;
        }
        // Entity.move's step block: 0.2 below the feet, or the fence, wall or gate a block lower.
        BlockPos pos = new BlockPos(MathHelper.floor(entity.posX), MathHelper.floor(entity.posY - 0.2D), MathHelper.floor(entity.posZ));
        IBlockState state = entity.world.getBlockState(pos);
        if (state.getMaterial() == Material.AIR) {
            IBlockState below = entity.world.getBlockState(pos.down());
            Block b = below.getBlock();
            if (b instanceof BlockFence || b instanceof BlockWall || b instanceof BlockFenceGate) {
                pos = pos.down();
                state = below;
            }
        }
        if (state.getMaterial() == Material.AIR || state.getMaterial().isLiquid()) {
            return;
        }
        SoundType t = state.getBlock().getSoundType(state, entity.world, pos, entity);
        entity.playSound(t.getStepSound(), t.getVolume() * 0.05F, t.getPitch() * 0.8F);
        lastUnderwater = state.getBlock();
    }

    private static void callOwn(Entity entity, BlockPos pos, Block block) {
        try {
            if (own == null && !broken) {
                Method m = ReflectionHelper.findMethod(Entity.class, "playStepSound", "func_180429_a", BlockPos.class, Block.class);
                own = MethodHandles.lookup().unreflect(m);
            }
            if (own != null) {
                own.invoke(entity, pos, block);
            }
        } catch (Throwable e) {
            if (!broken) {
                broken = true;
                RetroFutureTrailsAndTales.LOGGER.error("Step sounds: Entity.playStepSound could not be called; entities walk silently.", e);
            }
        }
    }
}
