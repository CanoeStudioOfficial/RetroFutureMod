package com.canoestudio.retrofuturelushcave.goat.client;

import com.canoestudio.retrofuturelushcave.babies.client.CaveBabies;

/**
 * Client half of the goat stream: Core draws the goat; this mod wraps Core's renderer with 26.1's kid model while
 * {@code CaveBabies} says so. Reached from {@code ClientSetup} only when goats are on.
 */
public final class GoatClient {

    private GoatClient() {
    }

    public static void init() {
        com.canoestudio.retrofuturecore.goat.client.GoatClient.setWrapper(CaveBabies::goat);
    }
}
