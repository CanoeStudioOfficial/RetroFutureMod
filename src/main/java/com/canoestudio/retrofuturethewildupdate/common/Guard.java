package com.canoestudio.retrofuturethewildupdate.common;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class Guard {
    private static final Set<String> LOGGED = Collections.synchronizedSet(new HashSet<String>());
    private static final boolean TESTING = System.getProperty(RetroFutureWildUpdate.MOD_ID + ".selftest") != null;

    private Guard() {
    }

    public static void warnOnce(String key, String message, Throwable e) {
        if (LOGGED.add("warn:" + key)) {
            RetroFutureWildUpdate.LOGGER.warn(message + " (logged once)", e);
        }
    }

    public static void caught(String site, Throwable e) {
        if (TESTING) {
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            if (e instanceof Error) {
                throw (Error) e;
            }
            throw new RuntimeException(e);
        }
        if (LOGGED.add(site)) {
            RetroFutureWildUpdate.LOGGER.error("Skipped the {} after an error, and will keep skipping it where it fails"
                    + " (logged once). The game carries on; this usually means another mod's worldgen was in a bad state.", site, e);
        }
    }
}
