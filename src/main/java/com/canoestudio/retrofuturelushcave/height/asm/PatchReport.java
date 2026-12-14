package com.canoestudio.retrofuturelushcave.height.asm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PatchReport {

    private static final Map<String, Boolean> SITES = new LinkedHashMap<String, Boolean>();
    private static final List<String> SKIPPED_CLASSES = new ArrayList<String>();

    private PatchReport() {
    }

    static synchronized void site(String id, boolean found) {
        SITES.put(id, found);
    }

    static synchronized void classSkipped(String target) {
        SKIPPED_CLASSES.add(target);
    }

    private static final Map<String, Boolean> COMPAT = new LinkedHashMap<String, Boolean>();

    static synchronized void compatSite(String id, boolean found) {
        COMPAT.put(id, found);
    }

    public static synchronized List<String> compatLines() {
        List<String> out = new ArrayList<String>();
        for (Map.Entry<String, Boolean> e : COMPAT.entrySet()) {
            out.add(e.getKey() + (e.getValue() ? ": found" : ": NOT FOUND"));
        }
        return out;
    }

    public static synchronized boolean compatPatched(String label) {
        boolean any = false;
        for (Map.Entry<String, Boolean> e : COMPAT.entrySet()) {
            if (e.getKey().startsWith(label + ".")) {
                any = true;
                if (!e.getValue()) {
                    return false;
                }
            }
        }
        return any;
    }

    public static synchronized boolean classPatched(String targetPrefix) {
        boolean any = false;
        for (Map.Entry<String, Boolean> e : SITES.entrySet()) {
            if (e.getKey().startsWith(targetPrefix + ".")) {
                any = true;
                if (!e.getValue()) {
                    return false;
                }
            }
        }
        return any;
    }

    public static synchronized List<String> lines() {
        List<String> out = new ArrayList<String>();
        for (Map.Entry<String, Boolean> e : SITES.entrySet()) {
            out.add(e.getKey() + (e.getValue() ? ": found" : ": NOT FOUND"));
        }
        return out;
    }

    public static synchronized List<String> missed() {
        List<String> out = new ArrayList<String>();
        for (Map.Entry<String, Boolean> e : SITES.entrySet()) {
            if (!e.getValue()) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    public static synchronized void clear() {
        SITES.clear();
        SKIPPED_CLASSES.clear();
        COMPAT.clear();
    }

    public static synchronized int size() {
        return SITES.size();
    }
}
