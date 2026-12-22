package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatBasic;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * 1.14's new statistics (1.14-pre2 named them), on the General tab of the statistics screen: the workstations
 * opened, the bell rung, the campfire used, raids triggered and won. Each counts where 1.14 awards it - a
 * workstation when its screen opens, the rest from where it happens - under 1.14's names.
 */
@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class ModStats {

    public static StatBase blastFurnace;
    public static StatBase smoker;
    public static StatBase lectern;
    public static StatBase campfire;
    public static StatBase cartographyTable;
    public static StatBase loom;
    public static StatBase stonecutter;
    public static StatBase grindstone;
    public static StatBase anvil;
    public static StatBase bellRing;
    public static StatBase raidTrigger;
    public static StatBase raidWin;

    private ModStats() {
    }

    /** From preInit, before any player's statistics are read. */
    public static void register() {
        blastFurnace = stat("interact_with_blast_furnace");
        smoker = stat("interact_with_smoker");
        lectern = stat("interact_with_lectern");
        campfire = stat("interact_with_campfire");
        cartographyTable = stat("interact_with_cartography_table");
        loom = stat("interact_with_loom");
        stonecutter = stat("interact_with_stonecutter");
        grindstone = stat("interact_with_grindstone");
        anvil = stat("interact_with_anvil");
        bellRing = stat("bell_ring");
        raidTrigger = stat("raid_trigger");
        raidWin = stat("raid_win");
    }

    /** Saved as {@code stat.retrofuturevillageandpillage.<1.14's name>}; shown with current Java's own translation. */
    private static StatBase stat(String name) {
        return new StatBasic("stat." + RetroFutureVillageAndPillage.MOD_ID + "." + name,
                new TextComponentTranslation("stat.minecraft." + name)).registerStat();
    }

    public static void award(@Nullable EntityPlayer player, @Nullable StatBase stat) {
        if (player != null && stat != null && !player.world.isRemote) {
            player.addStat(stat);
        }
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        award(event.getEntityPlayer(), forContainer(event.getContainer()));
    }

    /** @return the statistic opening this screen counts toward, or null */
    @Nullable
    public static StatBase forContainer(Container container) {
        if (container instanceof ContainerFurnaceVariant) {
            return ((ContainerFurnaceVariant) container).kind() == FurnaceKind.SMOKER ? smoker : blastFurnace;
        }
        if (container instanceof ContainerLectern) {
            return lectern;
        }
        if (container instanceof ContainerCartographyTable) {
            return cartographyTable;
        }
        if (container instanceof ContainerLoom) {
            return loom;
        }
        // Vanilla has no fletching table stat; the table's container is the stonecutter's with a second tab.
        if (container instanceof ContainerFletchingTable) {
            return null;
        }
        if (container instanceof ContainerStonecutter) {
            return stonecutter;
        }
        if (container instanceof ContainerGrindstone) {
            return grindstone;
        }
        if (container instanceof ContainerRepair) {
            return anvil;
        }
        return null;
    }
}
