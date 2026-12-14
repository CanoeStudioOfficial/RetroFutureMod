package com.canoestudio.retrofuturetrailsandtales.presentation1205.client;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.presentation1205.DiskSpace;
import com.canoestudio.retrofuturetrailsandtales.presentation1205.Presentation1205;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.storage.WorldSummary;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.File;

@SideOnly(Side.CLIENT)
public final class WorldOpening {

    private WorldOpening() {
    }

    public static void open(WorldEntry entry) {
        Minecraft mc = Minecraft.getMinecraft();
        final File folder = new File(WorldListHandler.savesDir(), entry.folder());
        if (Presentation1205.recoverWorld() && LevelData.issue(folder, false) != null) {
            mc.displayGuiScreen(new RecoverWorldDataScreen(yes -> {
                if (yes) {
                    reopen(entry);
                } else {
                    back(entry);
                }
            }, entry.folder(), folder));
            return;
        }
        if (Presentation1205.lowDiskSpace() && DiskSpace.isLow(folder)) {
            mc.displayGuiScreen(new Screens1206.Confirm(yes -> {
                if (yes) {
                    entry.joinVanilla();
                } else {
                    back(entry);
                }
            }, lowDiskTitle(), Screens1206.text("selectWorld.warning.lowDiskSpace.description"),
                    I18n.format("gui.continue"), I18n.format("gui.back")));
            return;
        }
        entry.joinVanilla();
    }

    public static String lowDiskTitle() {
        return TextFormatting.RED + I18n.format("selectWorld.warning.lowDiskSpace.title");
    }

    static void back(WorldEntry entry) {
        Minecraft.getMinecraft().displayGuiScreen(entry.screen());
    }

    private static void reopen(WorldEntry entry) {
        Minecraft mc = Minecraft.getMinecraft();
        WorldSummary found = null;
        try {
            mc.getSaveLoader().flushCache();
            for (WorldSummary s : mc.getSaveLoader().getSaveList()) {
                if (s.getFileName().equals(entry.folder())) {
                    found = s;
                }
            }
        } catch (Exception e) {
            RetroFutureTrailsAndTales.LOGGER.error("Couldn't load level list", e);
        }
        if (found == null) {
            back(entry);
            return;
        }
        open(WorldListHandler.entry(entry.list, found, false));
    }
}
