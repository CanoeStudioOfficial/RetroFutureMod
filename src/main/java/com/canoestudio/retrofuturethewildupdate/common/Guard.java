package com.canoestudio.retrofuturethewildupdate.common;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Keeps an error in one of our hooks from taking the game down with it. Our worldgen runs inside other mods'
 * generators (OTG, RTG, Biomes O' Plenty and the rest) and asks them for biomes and terrain; when one of them is in a
 * bad state, the feature is skipped for that chunk and the game carries on. Each site logs its first error, with the
 * stack, once per session.
 *
 * <p>In a self-test run the error is thrown again, so a test fails instead of passing over a skipped feature.
 */
public final class Guard {
    private static final Set<String> LOGGED = Collections.synchronizedSet(new HashSet<String>());
    private static final boolean TESTING = System.getProperty(RetroFutureWildUpdate.MOD_ID + ".selftest") != null;

    private Guard() {
    }

    /**
     * Logs a failure a feature falls back from, at WARN with the exception, once per key for the session. Unlike
     * {@link #caught} it never throws, in a self-test run either: the fallback is the intended behavior.
     */
    public static void warnOnce(String key, String message, Throwable e) {
        if (LOGGED.add("warn:" + key)) {
            RetroFutureWildUpdate.LOGGER.warn(message + " (logged once)", e);
        }
    }

    /**
     * Logs {@code e} for {@code site} (once per session) and returns, or throws it again in a self-test run.
     *
     * @param site what was skipped, for the log ("ancient city lava level")
     */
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
