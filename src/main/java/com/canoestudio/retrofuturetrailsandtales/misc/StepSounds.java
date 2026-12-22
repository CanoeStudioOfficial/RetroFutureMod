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

/**
 * 1.20's step sounds for players (patch P2, 1.20.6's {@code Player.playStepSound} and {@code Entity}'s
 * {@code getPrimaryStepSoundBlockPos}, {@code playCombinationStepSounds}, {@code playMuffledStepSound}): with a
 * {@code #combination_step_sound_blocks} block on top of the one walked on (carpets, moss carpet, snow, nether sprouts
 * and the roots) both play, the top one at 0.15 of its volume and the one below muffled (0.05, pitch 0.8); with an
 * {@code #inside_step_sound_blocks} block there (powder snow, sculk vein, glow lichen, lily pad, small amethyst bud,
 * pink petals) only that one plays. 1.12.2 played the block below a carpet, and only snow layers on top.
 *
 * <p>Other mods' copies of the tagged blocks match by their modern id as the registry path (Caves &amp; Cliffs' moss
 * carpet, Nether Update's sprouts and roots ...). Every entity that is not a player goes to its own
 * {@code playStepSound}, as in 1.20.6.
 */
public final class StepSounds {

    private static final Set<String> COMBINATION = new HashSet<String>(Arrays.asList("moss_carpet",
            "nether_sprouts", "warped_roots", "crimson_roots"));
    private static final Set<String> INSIDE = new HashSet<String>(Arrays.asList("powder_snow", "sculk_vein", "glow_lichen",
            "waterlily", "lily_pad", "small_amethyst_bud", "pink_petals"));

    private static MethodHandle own;
    private static boolean broken;

    /** For the self-test: the last combination played ({@code top>below}), or null. */
    public static volatile String lastCombination;

    private StepSounds() {
    }

    /** @return true while 1.20's step sounds are on */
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

    /** P2: {@code Entity.move}'s step sound. */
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

    /** For the self-test: the block of the last muffled underwater step, or null. */
    public static volatile Block lastUnderwater;

    /**
     * P2, {@code Entity.move}'s swim sound, which 1.12.2 plays in water instead of a step. 1.20.6's
     * {@code Player.playStepSound} plays the swim sound and the block's step muffled (0.05 of its volume, pitch 0.8),
     * reached only while the player walks on the bottom ({@code Entity.vibrationAndSoundEffectsFromBlock}: on the
     * ground or a ladder). Swimming above the bottom plays the swim sound alone, as before.
     */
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
