package com.canoestudio.retrofuturecore.presentation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DebugKeys {

    public interface Action {
        boolean run();
    }

    public static final class Key {
        public final int keyCode;
        public final String helpKey;
        @Nullable
        public final Action action;

        public Key(int keyCode, @Nullable String helpKey, @Nullable Action action) {
            this.keyCode = keyCode;
            this.helpKey = helpKey;
            this.action = action;
        }

        @Override
        public String toString() {
            return keyCode + "=" + helpKey + (action == null ? " (1.12.2)" : "");
        }
    }

    public static final int KEY_Q = 16;
    private static final String LETTERS = "QWERTYUIOPASDFGHJKLZXCVBNM";
    private static final int[] LETTER_CODES = {16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 30, 31, 32, 33, 34, 35, 36, 37, 38, 44, 45, 46, 47, 48, 49, 50};

    public static final List<Key> BASE = list(
            new Key(30, "debug.reload_chunks.help", null),
            new Key(48, "debug.show_hitboxes.help", null),
            new Key(32, "debug.clear_chat.help", null),
            new Key(33, "debug.cycle_renderdistance.help", null),
            new Key(34, "debug.chunk_boundaries.help", null),
            new Key(35, "debug.advanced_tooltips.help", null),
            new Key(49, "debug.creative_spectator.help", null),
            new Key(25, "debug.pause_focus.help", null),
            new Key(KEY_Q, "debug.help.help", null),
            new Key(20, "debug.reload_resourcepacks.help", null));

    private DebugKeys() {
    }

    private static List<Key> list(Key... keys) {
        List<Key> out = new ArrayList<Key>();
        for (Key k : keys) {
            out.add(k);
        }
        return out;
    }

    private static final List<Object[]> CORE = new ArrayList<Object[]>();

    public static synchronized void coreKey(String since, Key key) {
        CORE.add(new Object[] {GameVersion.parse(since), key});
    }

    private static GameVersion newest(List<Contribution> installed) {
        return installed.isEmpty() ? GameVersion.BASE : installed.get(installed.size() - 1).version();
    }

    private static synchronized List<Key> coreKeys(GameVersion newest) {
        List<Key> out = new ArrayList<Key>();
        for (Object[] k : CORE) {
            if (newest.isAtLeast((GameVersion) k[0])) {
                out.add((Key) k[1]);
            }
        }
        return out;
    }

    public static boolean changed(List<Contribution> installed) {
        if (!coreKeys(newest(installed)).isEmpty()) {
            return true;
        }
        for (Contribution c : installed) {
            if (!c.debugAdds.isEmpty() || !c.debugRemoves.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static Map<Integer, Key> map(List<Contribution> installed) {
        Map<Integer, Key> map = new LinkedHashMap<Integer, Key>();
        for (Key k : BASE) {
            map.put(k.keyCode, k);
        }
        for (Key k : coreKeys(newest(installed))) {
            map.put(k.keyCode, k);
        }
        for (Contribution c : installed) {
            for (Integer removed : c.debugRemoves) {
                map.remove(removed);
            }
            for (Key added : c.debugAdds) {
                map.put(added.keyCode, added);
            }
        }
        Map<Integer, Key> ordered = new LinkedHashMap<Integer, Key>();
        for (Key k : helpOrder(new ArrayList<Key>(map.values()))) {
            ordered.put(k.keyCode, k);
        }
        return ordered;
    }

    public static List<Key> helpOrder(List<Key> keys) {
        List<Key> out = new ArrayList<Key>();
        for (int i = 0; i < 26; i++) {
            int code = LETTER_CODES[LETTERS.indexOf((char) ('A' + i))];
            for (Key k : keys) {
                if (k.keyCode == code) {
                    out.add(k);
                }
            }
        }
        for (Key k : keys) {
            if (letterOf(k.keyCode) < 0) {
                out.add(k);
            }
        }
        return out;
    }

    public static int letterOf(int keyCode) {
        for (int i = 0; i < LETTER_CODES.length; i++) {
            if (LETTER_CODES[i] == keyCode) {
                return LETTERS.charAt(i);
            }
        }
        return -1;
    }
}
