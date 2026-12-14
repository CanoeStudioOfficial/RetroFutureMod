package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.village.Village;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class VillageWatch {

    private static final int CHECK_INTERVAL = 200;

    private static final double TELL_RANGE = 128.0D;

    private static final Map<Integer, Set<BlockPos>> KNOWN = new HashMap<Integer, Set<BlockPos>>();

    private int ticks;

    @SubscribeEvent
    public void onServerTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }

        if (!ModConfig.homes.enabled || !ModConfig.homes.debugMessages) {
            return;
        }

        if (++this.ticks % CHECK_INTERVAL != 0) {
            return;
        }

        check(event.world);
    }

    private void check(World world) {
        if (world.getVillageCollection() == null) {
            return;
        }

        Set<BlockPos> known = knownIn(world);

        for (Village village : world.getVillageCollection().getVillageList()) {
            BlockPos centre = village.getCenter();

            if (known.add(centre)) {
                announce(world, village, centre);
            }
        }
    }

    private void announce(World world, Village village, BlockPos centre) {
        int beds = VillageOutline.bedsAround(world, centre, village.getVillageRadius()).size();

        String message = "village found at " + centre.getX() + ", " + centre.getY() + ", "
                + centre.getZ() + " - radius " + village.getVillageRadius()
                + ", " + village.getNumVillagers() + " villagers, "
                + village.getNumVillageDoors() + " doors, " + beds + " beds";

        TextComponentString line = new TextComponentString("[village] " + message);
        line.getStyle().setColor(TextFormatting.DARK_AQUA);

        for (EntityPlayer player : world.playerEntities) {
            if (player.getDistanceSq(centre) <= TELL_RANGE * TELL_RANGE) {
                player.sendMessage(line);
            }
        }
    }

    private static Set<BlockPos> knownIn(World world) {
        int dimension = world.provider.getDimension();
        Set<BlockPos> known = KNOWN.get(dimension);

        if (known == null) {
            known = new HashSet<BlockPos>();
            KNOWN.put(dimension, known);
        }

        return known;
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            KNOWN.remove(event.getWorld().provider.getDimension());
        }
    }
}
