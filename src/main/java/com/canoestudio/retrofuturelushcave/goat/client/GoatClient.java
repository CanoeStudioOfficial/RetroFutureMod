package com.canoestudio.retrofuturelushcave.goat.client;

import com.canoestudio.retrofuturelushcave.babies.client.CaveBabies;

public final class GoatClient {

    private GoatClient() {
    }

    public static void init() {
        com.canoestudio.retrofuturecore.goat.client.GoatClient.setWrapper(CaveBabies::goat);
    }
}
