package com.canoestudio.retrofuturenetherupdate.changes;

public final class LavaVision {

    private LavaVision() {
    }

    public static float start(boolean spectator, boolean fireResistant, float renderDistance) {
        return spectator ? -8.0F : fireResistant ? 0.0F : 0.25F;
    }

    public static float end(boolean spectator, boolean fireResistant, float renderDistance) {
        return spectator ? renderDistance * 0.5F : fireResistant ? 5.0F : 1.0F;
    }
}
