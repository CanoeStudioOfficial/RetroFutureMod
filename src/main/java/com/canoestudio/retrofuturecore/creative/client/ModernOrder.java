package com.canoestudio.retrofuturecore.creative.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.creative.VanillaOrder;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class ModernOrder {

    public static final String VERSION = "26.3";

    private static final String[] VERSIONS = {"26.3", "26.4"};

    private static final Map<String, Table> TABLES = new HashMap<String, Table>();

    private ModernOrder() {
    }

    public static boolean active() {
        return Presentation.isAtLeast(LookArea.INVENTORY, VERSION);
    }

    public static boolean installed() {
        return Presentation.installedNewest().isAtLeast(VERSION);
    }

    public static String version() {
        for (int i = VERSIONS.length - 1; i > 0; i--) {
            if (Presentation.isAtLeast(LookArea.INVENTORY, VERSIONS[i])) {
                return VERSIONS[i];
            }
        }
        return VERSIONS[0];
    }

    public static int rank(CreativeTabs tab, String modernId) {
        return rank(version(), tab, modernId);
    }

    public static int rank(String version, CreativeTabs tab, String modernId) {
        Table t = table(version);
        Map<String, Integer> order = t.ranks.get(VanillaOrder.nameOf(tab));
        if (order == null) {
            return -1;
        }
        Integer r = order.get(t.alias(modernId));
        return r == null ? -1 : r;
    }

    public static int tabRank(String tab26, String modernId) {
        Table t = table(version());
        Map<String, Integer> order = t.ownTabs.get(tab26);
        if (order == null) {
            return -1;
        }
        Integer r = order.get(t.alias(modernId));
        return r == null ? -1 : r;
    }

    public static String alias(String modernId) {
        return table(version()).alias(modernId);
    }

    private static synchronized Table table(String version) {
        Table t = TABLES.get(version);
        if (t == null) {
            t = new Table(version);
            TABLES.put(version, t);
        }
        return t;
    }

    private static final class Table {

        final Map<String, Map<String, Integer>> ranks;
        final Map<String, Map<String, Integer>> ownTabs;
        final Map<String, String> aliases;

        Table(String version) {
            String file = "/assets/retrofuturecore/creative/order_" + version.replace('.', '_') + ".txt";
            Map<String, List<String>> homes = new LinkedHashMap<String, List<String>>();
            Map<String, String> renamed = new HashMap<String, String>();
            Map<String, List<String>> tabs = new LinkedHashMap<String, List<String>>();
            List<String> current = null;
            try (InputStream in = ModernOrder.class.getResourceAsStream(file)) {
                if (in == null) {
                    RetroFutureCore.LOGGER.error("Creative tabs: {} is missing from the jar", file);
                } else {
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    String line;
                    while ((line = r.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) {
                            continue;
                        }
                        String[] f = line.split(" ");
                        if ("home".equals(f[0])) {
                            homes.put(f[1], new ArrayList<String>(Arrays.asList(f).subList(2, f.length)));
                        } else if ("alias".equals(f[0]) && f.length == 3) {
                            renamed.put(f[1], f[2]);
                        } else if ("tab".equals(f[0]) && f.length == 2) {
                            current = new ArrayList<String>();
                            tabs.put(f[1], current);
                        } else if (current != null) {
                            current.add(f[0]);
                        }
                    }
                }
            } catch (Exception e) {
                RetroFutureCore.LOGGER.error("Creative tabs: could not read {}", file, e);
            }
            Map<String, Map<String, Integer>> out = new HashMap<String, Map<String, Integer>>();
            for (Map.Entry<String, List<String>> e : homes.entrySet()) {
                List<String> read = new ArrayList<String>(e.getValue());
                for (String tab : tabs.keySet()) {
                    if (!read.contains(tab)) {
                        read.add(tab);
                    }
                }
                Map<String, Integer> order = new HashMap<String, Integer>();
                for (String tab : read) {
                    List<String> items = tabs.get(tab);
                    if (items == null) {
                        RetroFutureCore.LOGGER.warn("Creative tabs: {} has no {} tab", version, tab);
                        continue;
                    }
                    for (String id : items) {
                        if (!order.containsKey(id)) {
                            order.put(id, order.size());
                        }
                    }
                }
                out.put(e.getKey(), order);
            }
            Map<String, Map<String, Integer>> own = new HashMap<String, Map<String, Integer>>();
            for (Map.Entry<String, List<String>> e : tabs.entrySet()) {
                Map<String, Integer> order = new HashMap<String, Integer>();
                for (String id : e.getValue()) {
                    if (!order.containsKey(id)) {
                        order.put(id, order.size());
                    }
                }
                own.put(e.getKey(), order);
            }
            ownTabs = own;
            aliases = renamed;
            ranks = out;
        }

        String alias(String modernId) {
            String a = aliases.get(modernId);
            return a != null ? a : modernId;
        }
    }
}
