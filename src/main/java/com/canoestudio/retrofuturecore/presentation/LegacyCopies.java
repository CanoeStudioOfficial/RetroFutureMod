package com.canoestudio.retrofuturecore.presentation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class LegacyCopies {

    private static final Map<String, Boolean> SEEN = new ConcurrentHashMap<String, Boolean>();

    private LegacyCopies() {
    }

    public static boolean present(String className) {
        Boolean known = SEEN.get(className);
        if (known == null) {
            String path = className.replace('.', '/') + ".class";
            ClassLoader loader = LegacyCopies.class.getClassLoader();
            known = loader != null && loader.getResource(path) != null;
            SEEN.put(className, known);
            if (known) {
                Presentation.LOG.info("Presentation: an older backport jar still has {}; Core leaves its own copy of that piece off",
                        className);
            }
        }
        return known;
    }

    public static boolean coreRuns(String... olderClasses) {
        for (String c : olderClasses) {
            if (present(c)) {
                return false;
            }
        }
        return true;
    }

    public static void forget() {
        SEEN.clear();
    }
}
