package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VersionedDefaults;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@SideOnly(Side.CLIENT)
public final class ClientDefaults {

    private static boolean done;
    public static int applied = -1;

    private ClientDefaults() {
    }

    static void applyOnce(Minecraft mc) {
        if (done) {
            return;
        }
        done = true;
        applied = VersionedDefaults.apply(Presentation.installed(), values -> write(mc, values));
    }

    static boolean write(Minecraft mc, Map<String, String> values) {
        GameSettings settings = mc.gameSettings;
        File file = new File(mc.gameDir, "options.txt");
        try {
            if (!file.isFile()) {
                settings.saveOptions();
            }
            List<String> lines = file.isFile() ? Files.readAllLines(file.toPath(), StandardCharsets.UTF_8) : new ArrayList<String>();
            Set<String> written = new HashSet<String>();
            List<String> out = new ArrayList<String>();
            for (String line : lines) {
                int colon = line.indexOf(':');
                String key = colon < 0 ? line : line.substring(0, colon);
                if (values.containsKey(key)) {
                    out.add(key + ":" + values.get(key));
                    written.add(key);
                } else {
                    out.add(line);
                }
            }
            for (Map.Entry<String, String> e : values.entrySet()) {
                if (!written.contains(e.getKey())) {
                    out.add(e.getKey() + ":" + e.getValue());
                }
            }
            Files.write(file.toPath(), out, StandardCharsets.UTF_8);
            settings.loadOptions();
            settings.saveOptions();
            return true;
        } catch (IOException | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Presentation: could not write versioned defaults into options.txt: {}", e.toString());
            return false;
        }
    }
}
