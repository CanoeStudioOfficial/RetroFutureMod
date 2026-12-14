package com.canoestudio.retrofuturegamedrops.softblocks;

import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class StrawBedSleep {

    static final double SLEEP_HEIGHT = 0.25D + 0.125D;

    private static final List<Object[]> TO_BREAK = new ArrayList<Object[]>();

    private StrawBedSleep() {
    }

    static boolean isStrawBed(World world, BlockPos pos) {
        return pos != null && SoftBlocks.strawBed != null && world.isBlockLoaded(pos)
                && world.getBlockState(pos).getBlock() == SoftBlocks.strawBed;
    }

    @SubscribeEvent
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (!event.isForced() && isStrawBed(event.getEntityPlayer().world, event.getNewSpawn())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!player.world.isRemote && isStrawBed(player.world, player.bedLocation)) {
            synchronized (TO_BREAK) {
                TO_BREAK.add(new Object[]{player.world, player.bedLocation});
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        synchronized (TO_BREAK) {
            for (Iterator<Object[]> it = TO_BREAK.iterator(); it.hasNext(); ) {
                Object[] entry = it.next();
                if (entry[0] != event.world) {
                    continue;
                }
                it.remove();
                BlockPos pos = (BlockPos) entry[1];
                if (isStrawBed(event.world, pos)) {
                    SoftBlocks.strawBed.breakBed(event.world, pos);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || !player.isPlayerSleeping() || !isStrawBed(player.world, player.bedLocation)) {
            return;
        }
        double y = player.bedLocation.getY() + SLEEP_HEIGHT;
        if (Math.abs(player.posY - y) > 1.0E-4D) {
            player.setPosition(player.posX, y, player.posZ);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        IBlockState state = event.getState();
        if (state.getBlock() instanceof BlockStrawBed) {
            float hoe = hoeSpeed(event.getEntityPlayer().getHeldItemMainhand());
            if (hoe > 1.0F) {
                event.setNewSpeed(event.getOriginalSpeed() * hoe);
            }
            return;
        }
        if (!(state.getBlock() instanceof BlockSoftStairs || state.getBlock() instanceof BlockSoftSlab)
                || state.getMaterial() != net.minecraft.block.material.Material.CLOTH) {
            return;
        }
        ItemStack held = event.getEntityPlayer().getHeldItemMainhand();
        if (!(held.getItem() instanceof ItemShears)) {
            return;
        }
        // The original speed is 1.0 times the player's multipliers (haste, water, air); efficiency only adds to a
        // speed above 1, as EntityPlayer.getDigSpeed.
        float speed = 5.0F;
        int efficiency = EnchantmentHelper.getEnchantmentLevel(Enchantments.EFFICIENCY, held);
        if (efficiency > 0) {
            speed += efficiency * efficiency + 1;
        }
        event.setNewSpeed(event.getOriginalSpeed() * speed);
    }

    public static float hoeSpeed(ItemStack held) {
        if (!(held.getItem() instanceof net.minecraft.item.ItemHoe)) {
            return 1.0F;
        }
        float speed;
        try {
            speed = net.minecraft.item.Item.ToolMaterial.valueOf(((net.minecraft.item.ItemHoe) held.getItem()).getMaterialName()).getEfficiency();
        } catch (IllegalArgumentException e) {
            return 1.0F;
        }
        int efficiency = EnchantmentHelper.getEnchantmentLevel(Enchantments.EFFICIENCY, held);
        if (efficiency > 0 && speed > 1.0F) {
            speed += efficiency * efficiency + 1;
        }
        return speed;
    }
}
