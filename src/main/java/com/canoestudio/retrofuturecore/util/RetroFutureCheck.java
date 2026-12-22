package com.canoestudio.retrofuturecore.util;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class RetroFutureCheck {

    public static final String PREFIX = "RetroFuture check: ";

    static final Logger LOG = LogManager.getLogger("RetroFutureCore");

    private static final Map<String, String> LAST = new ConcurrentHashMap<String, String>();

    private RetroFutureCheck() {
    }

    public static void log(Level level, String key, String line) {
        String text = PREFIX + line;
        if (text.equals(LAST.put(key, text))) {
            return;
        }
        LOG.log(level, text);
    }

    public static void failedOnce(String key, String line, Throwable t) {
        if (LAST.putIfAbsent("failed-once:" + key, line) == null) {
            LOG.log(Level.WARN, PREFIX + line, t);
        }
    }

    public static void run(String what, Runnable check) {
        try {
            check.run();
        } catch (Throwable t) {
            log(Level.WARN, "failed:" + what, "could not check " + what + " (" + t + "). This is harmless.");
        }
    }
}
