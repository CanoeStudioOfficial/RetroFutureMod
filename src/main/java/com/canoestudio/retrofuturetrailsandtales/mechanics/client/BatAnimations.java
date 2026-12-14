package com.canoestudio.retrofuturetrailsandtales.mechanics.client;

import com.canoestudio.retrofuturetrailsandtales.armadillo.client.KeyframeAnimation;

import static com.canoestudio.retrofuturetrailsandtales.armadillo.client.KeyframeAnimation.key;

final class BatAnimations {

    private BatAnimations() {
    }

    static final KeyframeAnimation BAT_RESTING = KeyframeAnimation.withLength(0.5F)
            .looping()
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(180.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(180.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("feet", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_wing", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_wing", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 1.0F), KeyframeAnimation.LINEAR))
            .add("right_wing_tip", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, -120.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_wing", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_wing", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 1.0F), KeyframeAnimation.LINEAR))
            .add("left_wing_tip", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 120.0F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation BAT_FLYING = KeyframeAnimation.withLength(0.5F)
            .looping()
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.125F, KeyframeAnimation.deg(20.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.125F, KeyframeAnimation.pos(0.0F, 2.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4583F, KeyframeAnimation.pos(0.0F, -1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(40.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.deg(52.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(40.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.125F, KeyframeAnimation.pos(0.0F, 2.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4583F, KeyframeAnimation.pos(0.0F, -1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("feet", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(10.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.125F, KeyframeAnimation.deg(-21.25F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.deg(-12.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(10.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_wing", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 85.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.125F, KeyframeAnimation.deg(0.0F, -55.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.deg(0.0F, 50.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.deg(0.0F, 70.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 85.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_wing_tip", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 10.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.0417F, KeyframeAnimation.deg(0.0F, 65.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2083F, KeyframeAnimation.deg(0.0F, -135.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 10.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_wing", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, -85.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.125F, KeyframeAnimation.deg(0.0F, 55.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.deg(0.0F, -50.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.deg(0.0F, -70.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, -85.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_wing_tip", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, -10.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.0417F, KeyframeAnimation.deg(0.0F, -65.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2083F, KeyframeAnimation.deg(0.0F, 135.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, -10.5F, 0.0F), KeyframeAnimation.LINEAR));
}
