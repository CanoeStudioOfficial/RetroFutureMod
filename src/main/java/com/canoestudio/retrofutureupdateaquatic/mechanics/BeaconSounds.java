package com.canoestudio.retrofutureupdateaquatic.mechanics;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Content;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ContainerBeacon;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.13's beacon sounds (18w19a; 1.14.4's {@code BeaconTileEntity}): a working beacon hums every 80 ticks when it
 * applies its effects, sounds when it starts and stops working (its pyramid or beam completed or broken, or the beacon
 * broken), and when a player picks its powers. The sounds are 1.13's files.
 *
 * <p>1.12.2's beacon updates its level every 80 ticks of world time; after the world's tick on those ticks each loaded
 * beacon's level ({@code getField(0)}) is compared with the one seen before. A beacon seen for the first time (loaded)
 * makes no start sound. Powers: a beacon screen whose primary or secondary power changed (1.12.2 sets them when the
 * player confirms) plays the select sound.
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class BeaconSounds {

    public static SoundEvent ambient;
    public static SoundEvent activate;
    public static SoundEvent deactivate;
    public static SoundEvent powerSelect;

    private static final Map<TileEntityBeacon, Integer> LEVELS = new WeakHashMap<>();
    private static final Map<EntityPlayer, int[]> POWERS = new WeakHashMap<>();

    private BeaconSounds() {
    }

    private static SoundEvent sound(String name) {
        SoundEvent event = new SoundEvent(Content.id(name));
        event.setRegistryName(Content.id(name));
        return event;
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        ambient = sound("block.beacon.ambient");
        activate = sound("block.beacon.activate");
        deactivate = sound("block.beacon.deactivate");
        powerSelect = sound("block.beacon.power_select");
        event.getRegistry().registerAll(ambient, activate, deactivate, powerSelect);
    }

    static void play(TileEntity beacon, SoundEvent sound) {
        beacon.getWorld().playSound(null, beacon.getPos(), sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (event.phase != TickEvent.Phase.END || world.isRemote || world.getTotalWorldTime() % 80L != 0L || !ModConfig.mechanics.beaconSounds) {
            return;
        }
        for (TileEntity tile : new ArrayList<>(world.loadedTileEntityList)) {
            if (tile instanceof TileEntityBeacon && !tile.isInvalid()) {
                update((TileEntityBeacon) tile);
            }
        }
    }

    /** One beacon at its 80-tick update. @return the start or stop sound played, or null */
    public static SoundEvent update(TileEntityBeacon beacon) {
        int levels = beacon.getField(0);
        Integer before = LEVELS.put(beacon, levels);
        if (levels > 0) {
            play(beacon, ambient);
        }
        SoundEvent change = null;
        if (before != null) {
            if (before == 0 && levels > 0) {
                change = activate;
            } else if (before > 0 && levels == 0) {
                change = deactivate;
            }
        }
        if (change != null) {
            play(beacon, change);
        }
        return change;
    }

    @SubscribeEvent
    public static void broken(BlockEvent.BreakEvent event) {
        if (!ModConfig.mechanics.beaconSounds || event.getState().getBlock() != Blocks.BEACON) {
            return;
        }
        TileEntity tile = event.getWorld().getTileEntity(event.getPos());
        if (tile instanceof TileEntityBeacon && ((TileEntityBeacon) tile).getField(0) > 0) {
            play(tile, deactivate);
        }
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote || !(player.openContainer instanceof ContainerBeacon)) {
            POWERS.remove(player);
            return;
        }
        IInventory beacon = ((ContainerBeacon) player.openContainer).getTileEntity();
        int[] now = {beacon.getField(1), beacon.getField(2)};
        int[] before = POWERS.put(player, now);
        if (before != null && (before[0] != now[0] || before[1] != now[1]) && (now[0] != 0 || now[1] != 0)
                && ModConfig.mechanics.beaconSounds && beacon instanceof TileEntity) {
            play((TileEntity) beacon, powerSelect);
        }
    }
}
