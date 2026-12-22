package com.canoestudio.retrofuturetrickytrials.tweaks;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.util.FoodStats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;

/**
 * 1.21.2-1.21.11's smaller changes to things 1.12.2 has, under the tweaks' master switch:
 * <ul>
 * <li><b>Peaceful saturation</b> ({@code ServerPlayer.tickRegeneration}): with {@code naturalRegeneration} on, Peaceful
 * also gives one saturation a second, up to 20, besides 1.12.2's health and food.</li>
 * <li><b>Redstone lamps on maps</b>: {@code MapColor.TERRACOTTA_ORANGE} (1.12.2: none, they were invisible).</li>
 * <li><b>Blindness stops sprinting</b> (1.21.4).</li>
 * <li><b>Bats</b> spawn at any depth below the surface when dark, with no Halloween boost (1.21.2, 1.21.11).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class SmallChanges {

    private static final Field SATURATION = ReflectionHelper.findField(FoodStats.class, "foodSaturationLevel", "field_75125_b");
    private static final Field MAP_COLOR = ReflectionHelper.findField(Block.class, "blockMapColor", "field_181083_K");

    private SmallChanges() {
    }

    /** From init. */
    public static void init() {
        if (!ModConfig.tweaks.enabled) {
            return;
        }
        try {
            MAP_COLOR.set(Blocks.REDSTONE_LAMP, MapColor.ORANGE_STAINED_HARDENED_CLAY);
            MAP_COLOR.set(Blocks.LIT_REDSTONE_LAMP, MapColor.ORANGE_STAINED_HARDENED_CLAY);
        } catch (IllegalAccessException | RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("Could not give redstone lamps 1.21.2's map color.", e);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote || !ModConfig.tweaks.enabled
                || player.world.getDifficulty() != EnumDifficulty.PEACEFUL || player.ticksExisted % 20 != 0
                || !player.world.getGameRules().getBoolean("naturalRegeneration")) {
            return;
        }
        peacefulSaturation(player.getFoodStats());
    }

    /** 1.21.4: a blind player cannot sprint (the client decides sprinting, so its own tick stops it). */
    @SubscribeEvent
    public static void onBlindTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase == TickEvent.Phase.START && player.world.isRemote && player.isUser() && ModConfig.tweaks.enabled
                && player.isSprinting() && player.isPotionActive(MobEffects.BLINDNESS)) {
            player.setSprinting(false);
        }
    }

    /**
     * 1.21.11's {@code Bat.checkBatSpawnRules} for a natural bat spawn: anywhere below the surface (1.12.2: below sea
     * level), half the time, light at most a random 0-3 (no Halloween boost), on overworld stone, deepslate or tuff,
     * where 1.12.2's block-below and room rules allow.
     */
    @SubscribeEvent
    public static void onBatSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (!(event.getEntityLiving() instanceof EntityBat) || event.isSpawner() || !ModConfig.tweaks.enabled) {
            return;
        }
        EntityBat bat = (EntityBat) event.getEntityLiving();
        event.setResult(batMaySpawn(bat) ? Event.Result.ALLOW : Event.Result.DENY);
    }

    /** Public for the self-test. */
    public static boolean batMaySpawn(EntityBat bat) {
        World world = bat.world;
        BlockPos pos = new BlockPos(bat.posX, bat.getEntityBoundingBox().minY, bat.posZ);
        if (pos.getY() >= world.getHeight(pos.getX(), pos.getZ()) || bat.getRNG().nextBoolean()
                || world.getLightFromNeighbors(pos) > bat.getRNG().nextInt(4)) {
            return false;
        }
        IBlockState below = world.getBlockState(pos.down());
        return batsSpawnOn(below) && below.canEntitySpawn(bat) && bat.isNotColliding();
    }

    /** {@code #bats_spawnable_on}: {@code #base_stone_overworld}, stone (granite, diorite, andesite), deepslate, tuff. */
    static boolean batsSpawnOn(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.STONE) {
            return true;
        }
        String path = block.getRegistryName() == null ? "" : block.getRegistryName().getPath();
        return "tuff".equals(path) || "deepslate".equals(path);
    }

    /** One saturation more, up to 20; public for the self-test. */
    public static void peacefulSaturation(FoodStats food) {
        float s = food.getSaturationLevel();
        if (s < 20.0F) {
            try {
                SATURATION.setFloat(food, s + 1.0F);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
