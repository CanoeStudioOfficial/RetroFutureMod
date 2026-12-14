package com.canoestudio.retrofuturetrailsandtales.migrate;

import com.canoestudio.retrofuturecore.duplicate.DuplicateBlocks;
import com.canoestudio.retrofuturecore.migrate.FutureMcTable;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.wood.AxeStripping;

import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class FutureMcPairs {

    static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};

    static final List<String> SAME_BLOCKS;

    static {
        List<String> same = new ArrayList<String>();
        for (String wood : WOODS) {
            same.add("stripped_" + wood + "_log");
            same.add("stripped_" + wood + "_wood");
        }
        same.addAll(Arrays.asList("bamboo", "chain", "smithing_table"));
        SAME_BLOCKS = Collections.unmodifiableList(same);
    }

    private FutureMcPairs() {
    }

    public static List<String[]> blockPairs() {
        List<String[]> pairs = new ArrayList<String[]>();
        for (String name : SAME_BLOCKS) {
            pairs.add(new String[] {name, name});
        }
        return pairs;
    }

    public static void preInit() {
        FutureMcTable.Contributor table = FutureMcTable.contributor(RetroFutureTrailsAndTales.MOD_ID, () -> ModConfig.compat.convertRemoved);
        // Village & Pillage's bamboo, which ours copies, counts thickness as age 0/1 and maturity as stage 0/1.
        table.renameProperty("bamboo", "thick", "age", true);
        table.renameProperty("bamboo", "mature", "stage", true);
        // Village & Pillage's smithing table, which the smithing stream copies, does not turn.
        table.ignoreProperty("smithing_table", "facing");
        table.recordedStates("/assets/retrofuturetrailsandtales/migration/futuremc_states.json");
        // The stripped logs and woods are Backport Core's from Core 1.5.1 (its shared blocks): theirs become Core's.
        for (String wood : WOODS) {
            table.rename("stripped_" + wood + "_log", "retrofuturecore:stripped_" + wood + "_log");
            table.rename("stripped_" + wood + "_wood", "retrofuturecore:stripped_" + wood + "_wood");
        }

        DuplicateBlocks.register(RetroFutureTrailsAndTales.MOD_ID, FutureMcTable.FUTURE_MC, () -> ModConfig.compat.duplicates,
                FutureMcPairs::blockPairs);
        // Village & Pillage pairs Core's stripped logs with Future MC's by its own setting; without it, this mod does.
        if (!Loader.isModLoaded("villagerbackport")) {
            DuplicateBlocks.register("retrofuturecore", FutureMcTable.FUTURE_MC, () -> ModConfig.compat.duplicates,
                    FutureMcPairs::corePairs);
        }
    }

    public static List<String[]> corePairs() {
        List<String[]> pairs = new ArrayList<String[]>();
        for (String wood : WOODS) {
            for (String kind : new String[] {"_log", "_wood"}) {
                String path = "stripped_" + wood + kind;
                if (com.canoestudio.retrofuturecore.shared.SharedBlocks.registers(path)) {
                    pairs.add(new String[] {path, path});
                }
            }
        }
        return pairs;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void stripFirst(PlayerInteractEvent.RightClickBlock event) {
        if (!event.isCanceled() && ModConfig.compat.duplicates == DuplicateBlocks.Keep.OURS
                && Loader.isModLoaded(FutureMcTable.FUTURE_MC)) {
            AxeStripping.onRightClickBlock(event);
        }
    }
}
