package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@SideOnly(Side.CLIENT)
final class ModOutfits {

    static final String NONE = "none";

    static final Set<String> OUTFITS = new HashSet<String>(Arrays.asList("armorer", "butcher", "cartographer",
            "cleric", "farmer", "fisherman", "fletcher", "leatherworker", "librarian", "mason", "nitwit", "shepherd",
            "toolsmith", "weaponsmith", NONE));

    private static String[] parsedFrom;
    private static final Map<String, String> MAP = new HashMap<String, String>();

    private ModOutfits() {
    }

    @Nullable
    static String outfitFor(VillagerRegistry.VillagerProfession profession,
                            @Nullable VillagerRegistry.VillagerCareer career) {
        parse();
        if (profession == null || profession.getRegistryName() == null) {
            return null;
        }
        String key = profession.getRegistryName().toString();
        if (career != null) {
            String byCareer = MAP.get(key + "/" + career.getName().toLowerCase(Locale.ROOT));
            if (byCareer != null) {
                return byCareer;
            }
        }
        return MAP.get(key);
    }

    static boolean mentions(VillagerRegistry.VillagerProfession profession) {
        parse();
        if (profession == null || profession.getRegistryName() == null) {
            return false;
        }
        String key = profession.getRegistryName().toString();
        for (String entry : MAP.keySet()) {
            if (entry.equals(key) || entry.startsWith(key + "/")) {
                return true;
            }
        }
        return false;
    }

    private static synchronized void parse() {
        String[] lines = ModConfig.display.modOutfits;
        if (lines == parsedFrom) {
            return;
        }
        parsedFrom = lines;
        MAP.clear();
        for (String line : lines) {
            int equals = line.lastIndexOf('=');
            if (equals <= 0) {
                continue;
            }
            String key = line.substring(0, equals).trim().toLowerCase(Locale.ROOT);
            String outfit = line.substring(equals + 1).trim().toLowerCase(Locale.ROOT);
            if (!OUTFITS.contains(outfit)) {
                RetroFutureVillageAndPillage.LOGGER.warn("display.modOutfits: '{}' is not one of 1.14's outfits ({}); ignoring '{}'.",
                        outfit, OUTFITS, line);
                continue;
            }
            MAP.put(key, outfit);
        }
        // A changed mapping changes the composed skins; the old ones are stale.
        VillagerSkinComposer.clear();
    }
}
