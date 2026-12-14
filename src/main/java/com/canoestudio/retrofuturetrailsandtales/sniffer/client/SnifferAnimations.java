package com.canoestudio.retrofuturetrailsandtales.sniffer.client;

import static com.canoestudio.retrofuturetrailsandtales.sniffer.client.KeyframeAnimation.key;

final class SnifferAnimations {

    private SnifferAnimations() {
    }

    static final KeyframeAnimation BABY_TRANSFORM = KeyframeAnimation.withLength(0.0F)
            .add("head", KeyframeAnimation.SCALE,
                    key(0.0F, KeyframeAnimation.scale(1.2F, 1.2F, 1.2F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation SNIFFER_SNIFFSNIFF = KeyframeAnimation.withLength(8.0F)
            .looping()
            .add("nose", KeyframeAnimation.SCALE,
                    key(0.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(0.5417F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.scale(1.0F, 0.5F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.6667F, KeyframeAnimation.scale(1.0F, 2.5F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.7917F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.9167F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.scale(1.0F, 3.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation SNIFFER_LONGSNIFF = KeyframeAnimation.withLength(1.0F)
            .add("nose", KeyframeAnimation.SCALE,
                    key(0.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.0833F, KeyframeAnimation.scale(1.0F, 0.7F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.scale(1.0F, 3.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.scale(1.0F, 3.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.7083F, KeyframeAnimation.scale(1.0F, 4.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.8333F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.125F, KeyframeAnimation.deg(-5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.875F, KeyframeAnimation.deg(-20.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation SNIFFER_WALK = KeyframeAnimation.withLength(2.0F)
            .looping()
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.pos(0.0F, 0.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR))
            .add("right_mid_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-7.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3333F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-7.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_mid_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 2.67F, -0.67F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3333F, KeyframeAnimation.pos(0.0F, 0.0F, -2.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR),
                    key(1.9167F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 2.67F, -0.67F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(25.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, -0.5F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 2.22F, 0.78F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.pos(0.0F, 0.0F, -2.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, -0.5F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.pos(0.0F, 0.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_mid_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_mid_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR),
                    key(0.9167F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(0.0F, 0.0F, -2.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(25.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(25.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 2.22F, 0.78F), KeyframeAnimation.LINEAR),
                    key(0.3333F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.pos(0.0F, 0.0F, -2.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, -0.5F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 2.22F, 0.78F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(1.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(-1.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(1.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-1.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(1.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2083F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.pos(0.0F, -1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2083F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.pos(0.0F, -1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(7.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.1667F, KeyframeAnimation.deg(9.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.875F, KeyframeAnimation.deg(-1.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.25F, KeyframeAnimation.deg(7.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.75F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.0F, KeyframeAnimation.deg(7.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, -7.5F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, -7.5F), KeyframeAnimation.CATMULLROM),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.CATMULLROM))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 7.5F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 7.5F), KeyframeAnimation.CATMULLROM),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.CATMULLROM));

    static final KeyframeAnimation SNIFFER_SNIFF_SEARCH = KeyframeAnimation.withLength(2.0F)
            .looping()
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.pos(0.0F, 0.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR))
            .add("right_mid_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-7.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3333F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-7.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_mid_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 2.67F, -0.67F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3333F, KeyframeAnimation.pos(0.0F, 0.0F, -2.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR),
                    key(1.9167F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 2.67F, -0.67F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(25.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, -0.5F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 2.22F, 0.78F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.pos(0.0F, 0.0F, -2.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, -0.5F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.pos(0.0F, 0.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_mid_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_mid_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.pos(0.0F, 0.0F, 3.0F), KeyframeAnimation.LINEAR),
                    key(0.9167F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.1667F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(0.0F, 0.0F, -2.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(25.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1667F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.deg(-35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(25.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 2.22F, 0.78F), KeyframeAnimation.LINEAR),
                    key(0.3333F, KeyframeAnimation.pos(0.0F, 4.0F, -1.0F), KeyframeAnimation.LINEAR),
                    key(0.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.pos(0.0F, 0.0F, -2.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, -0.5F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 2.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 2.22F, 0.78F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(1.25F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.125F, KeyframeAnimation.deg(33.61503F, 11.46526F, 9.803F), KeyframeAnimation.LINEAR),
                    key(0.875F, KeyframeAnimation.deg(34.71128F, 17.67415F, 14.15251F), KeyframeAnimation.LINEAR),
                    key(1.125F, KeyframeAnimation.deg(37.21128F, -17.67415F, -14.15251F), KeyframeAnimation.LINEAR),
                    key(1.875F, KeyframeAnimation.deg(38.30529F, -21.62827F, -17.40292F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -2.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, -2.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.deg(0.0F, 0.0F, -15.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, -15.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.deg(0.0F, 0.0F, -15.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(0.0F, 0.0F, -15.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR))
            .add("nose", KeyframeAnimation.SCALE,
                    key(0.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.0833F, KeyframeAnimation.scale(1.0F, 1.5F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.2083F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.4583F, KeyframeAnimation.scale(1.0F, 2.5F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.625F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.8333F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(0.9167F, KeyframeAnimation.scale(1.0F, 2.5F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.0833F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.2917F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.3333F, KeyframeAnimation.scale(1.0F, 2.5F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.625F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.6667F, KeyframeAnimation.scale(1.0F, 3.5F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(1.8333F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM),
                    key(2.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.CATMULLROM));

    static final KeyframeAnimation SNIFFER_DIG = KeyframeAnimation.withLength(8.0F)
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(1.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.deg(-5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.5F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(4.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(4.5F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(5.6667F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(5.8333F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(6.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, -7.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.SCALE,
                    key(0.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(1.5417F, KeyframeAnimation.scale(1.04F, 0.98F, 1.02F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.1667F, KeyframeAnimation.deg(10.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.4167F, KeyframeAnimation.deg(-10.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5833F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.875F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.0833F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.5F, KeyframeAnimation.deg(47.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.6667F, KeyframeAnimation.deg(38.44F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.875F, KeyframeAnimation.deg(10.95951F, 13.57454F, -14.93501F), KeyframeAnimation.CATMULLROM),
                    key(3.2083F, KeyframeAnimation.deg(47.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(3.5833F, KeyframeAnimation.deg(55.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(3.7917F, KeyframeAnimation.deg(4.2932F, -16.187F, 10.90042F), KeyframeAnimation.CATMULLROM),
                    key(4.125F, KeyframeAnimation.deg(47.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(4.4167F, KeyframeAnimation.deg(54.71135F, 7.98009F, -5.56662F), KeyframeAnimation.CATMULLROM),
                    key(4.5F, KeyframeAnimation.deg(55.72895F, -6.77684F, 4.46197F), KeyframeAnimation.CATMULLROM),
                    key(4.5833F, KeyframeAnimation.deg(54.71135F, 7.98009F, -5.56662F), KeyframeAnimation.CATMULLROM),
                    key(4.6667F, KeyframeAnimation.deg(55.72895F, -6.77684F, 4.46197F), KeyframeAnimation.CATMULLROM),
                    key(4.75F, KeyframeAnimation.deg(54.71135F, 7.98009F, -5.56662F), KeyframeAnimation.CATMULLROM),
                    key(4.8333F, KeyframeAnimation.deg(55.72895F, -6.77684F, 4.46197F), KeyframeAnimation.CATMULLROM),
                    key(5.0F, KeyframeAnimation.deg(65.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(5.75F, KeyframeAnimation.deg(65.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(5.9167F, KeyframeAnimation.deg(-32.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(6.25F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.625F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.875F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0833F, KeyframeAnimation.pos(0.0F, 3.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.2917F, KeyframeAnimation.pos(0.0F, 6.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6667F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.2083F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(4.125F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(5.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(5.75F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(6.0F, KeyframeAnimation.pos(0.0F, 1.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(6.25F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.LINEAR),
                    key(1.4167F, KeyframeAnimation.deg(0.0F, 0.0F, -50.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.deg(0.0F, 0.0F, -30.0F), KeyframeAnimation.LINEAR),
                    key(5.9167F, KeyframeAnimation.deg(0.0F, 0.0F, -30.0F), KeyframeAnimation.LINEAR),
                    key(6.0833F, KeyframeAnimation.deg(0.0F, 0.0F, -65.0F), KeyframeAnimation.LINEAR),
                    key(6.3333F, KeyframeAnimation.deg(0.0F, 0.0F, -30.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR),
                    key(1.4167F, KeyframeAnimation.deg(0.0F, 0.0F, 50.0F), KeyframeAnimation.LINEAR),
                    key(1.5833F, KeyframeAnimation.deg(0.0F, 0.0F, 30.0F), KeyframeAnimation.LINEAR),
                    key(5.9167F, KeyframeAnimation.deg(0.0F, 0.0F, 30.0F), KeyframeAnimation.LINEAR),
                    key(6.0833F, KeyframeAnimation.deg(0.0F, 0.0F, 65.0F), KeyframeAnimation.LINEAR),
                    key(6.3333F, KeyframeAnimation.deg(0.0F, 0.0F, 30.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2083F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.deg(0.0F, 0.0F, 90.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2083F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2917F, KeyframeAnimation.pos(-2.0F, -0.75F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.pos(-4.0F, -5.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_mid_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4167F, KeyframeAnimation.deg(0.0F, 0.0F, 90.0F), KeyframeAnimation.LINEAR))
            .add("right_mid_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(-2.0F, -0.75F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4167F, KeyframeAnimation.pos(-4.0F, -5.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 90.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4167F, KeyframeAnimation.pos(-2.0F, -0.75F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(-4.0F, -5.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2083F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.deg(0.0F, 0.0F, -90.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2083F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2917F, KeyframeAnimation.pos(2.0F, -0.75F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.pos(4.0F, -5.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_mid_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4167F, KeyframeAnimation.deg(0.0F, 0.0F, -90.0F), KeyframeAnimation.LINEAR))
            .add("left_mid_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(2.0F, -0.75F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4167F, KeyframeAnimation.pos(4.0F, -5.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, -90.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3333F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4167F, KeyframeAnimation.pos(2.0F, -0.75F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(4.0F, -5.5F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation SNIFFER_STAND_UP = KeyframeAnimation.withLength(3.0F)
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.25F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7083F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.25F, KeyframeAnimation.pos(0.0F, -7.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.pos(0.0F, -7.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7083F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3333F, KeyframeAnimation.deg(-5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.7083F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(10.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.pos(0.0F, 1.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -30.0F), KeyframeAnimation.LINEAR),
                    key(0.9167F, KeyframeAnimation.deg(0.0F, 0.0F, -30.0F), KeyframeAnimation.LINEAR),
                    key(1.2083F, KeyframeAnimation.deg(0.0F, 0.0F, -5.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 30.0F), KeyframeAnimation.LINEAR),
                    key(0.9167F, KeyframeAnimation.deg(0.0F, 0.0F, 30.0F), KeyframeAnimation.LINEAR),
                    key(1.2083F, KeyframeAnimation.deg(0.0F, 0.0F, 5.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 90.0F), KeyframeAnimation.CATMULLROM),
                    key(0.4583F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-4.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.2083F, KeyframeAnimation.pos(6.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.4583F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_mid_leg", KeyframeAnimation.ROTATION,
                    key(0.0833F, KeyframeAnimation.deg(0.0F, 0.0F, 90.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5833F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_mid_leg", KeyframeAnimation.POSITION,
                    key(0.0833F, KeyframeAnimation.pos(-4.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.3333F, KeyframeAnimation.pos(6.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.1667F, KeyframeAnimation.deg(0.0F, 0.0F, 90.0F), KeyframeAnimation.CATMULLROM),
                    key(0.6667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.1667F, KeyframeAnimation.pos(-4.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.4167F, KeyframeAnimation.pos(6.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.6667F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -90.0F), KeyframeAnimation.CATMULLROM),
                    key(0.4583F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(4.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.2083F, KeyframeAnimation.pos(-6.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.4583F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_mid_leg", KeyframeAnimation.ROTATION,
                    key(0.0833F, KeyframeAnimation.deg(0.0F, 0.0F, -90.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5833F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_mid_leg", KeyframeAnimation.POSITION,
                    key(0.0833F, KeyframeAnimation.pos(4.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.3333F, KeyframeAnimation.pos(-6.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5833F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.1667F, KeyframeAnimation.deg(0.0F, 0.0F, -90.0F), KeyframeAnimation.CATMULLROM),
                    key(0.6667F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.1667F, KeyframeAnimation.pos(4.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.4167F, KeyframeAnimation.pos(-6.0F, -5.5F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.6667F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM));

    static final KeyframeAnimation SNIFFER_BABY_FALL = KeyframeAnimation.withLength(4.0F)
            .add("bone", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(-98.91F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.9583F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.7083F, KeyframeAnimation.deg(-68.28F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.9583F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("bone", KeyframeAnimation.POSITION,
                    key(1.0F, KeyframeAnimation.pos(0.0F, 20.0F, 17.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 25.19F, 20.37F), KeyframeAnimation.CATMULLROM),
                    key(1.9583F, KeyframeAnimation.pos(0.0F, 20.0F, 17.0F), KeyframeAnimation.CATMULLROM),
                    key(2.7083F, KeyframeAnimation.pos(0.0F, 17.06F, 11.25F), KeyframeAnimation.CATMULLROM),
                    key(2.8333F, KeyframeAnimation.pos(0.0F, 9.85F, 2.2F), KeyframeAnimation.CATMULLROM),
                    key(2.9583F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("body", KeyframeAnimation.SCALE,
                    key(1.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(1.9583F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(2.9167F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(3.0F, KeyframeAnimation.scale(1.05F, 0.95F, 1.05F), KeyframeAnimation.LINEAR),
                    key(3.0833F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2917F, KeyframeAnimation.deg(17.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9583F, KeyframeAnimation.deg(-10.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.75F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.9167F, KeyframeAnimation.deg(-30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.0417F, KeyframeAnimation.deg(7.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.125F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(1.0F, KeyframeAnimation.pos(0.0F, 7.0F, 19.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 7.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9583F, KeyframeAnimation.pos(0.0F, 7.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.75F, KeyframeAnimation.pos(0.0F, 7.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.9583F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, -5.0F), KeyframeAnimation.LINEAR),
                    key(1.9583F, KeyframeAnimation.deg(0.0F, 0.0F, -5.0F), KeyframeAnimation.LINEAR),
                    key(2.7083F, KeyframeAnimation.deg(0.0F, 0.0F, -5.0F), KeyframeAnimation.LINEAR),
                    key(2.9167F, KeyframeAnimation.deg(0.0F, 0.0F, -90.0F), KeyframeAnimation.CATMULLROM),
                    key(3.125F, KeyframeAnimation.deg(0.0F, 0.0F, -5.0F), KeyframeAnimation.CATMULLROM))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 5.0F), KeyframeAnimation.LINEAR),
                    key(1.9583F, KeyframeAnimation.deg(0.0F, 0.0F, 5.0F), KeyframeAnimation.LINEAR),
                    key(2.7083F, KeyframeAnimation.deg(0.0F, 0.0F, 5.0F), KeyframeAnimation.LINEAR),
                    key(2.9167F, KeyframeAnimation.deg(0.0F, 0.0F, 90.0F), KeyframeAnimation.CATMULLROM),
                    key(3.125F, KeyframeAnimation.deg(0.0F, 0.0F, 5.0F), KeyframeAnimation.CATMULLROM))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.25F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.75F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(1.0F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_mid_leg", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.625F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.875F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.125F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.375F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.625F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_mid_leg", KeyframeAnimation.POSITION,
                    key(1.0F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.25F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(1.0F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.25F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.75F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(1.0F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_mid_leg", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.375F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.625F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.875F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.125F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.375F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.625F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_mid_leg", KeyframeAnimation.POSITION,
                    key(1.0F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.25F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.75F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.25F, KeyframeAnimation.deg(-15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(1.0F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation SNIFFER_HAPPY = KeyframeAnimation.withLength(2.0F)
            .looping()
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(-32.00206F, 19.3546F, -11.70092F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(-32.00206F, -19.3546F, 11.70092F), KeyframeAnimation.CATMULLROM),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, -67.5F), KeyframeAnimation.CATMULLROM),
                    key(0.9583F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.deg(0.0F, 0.0F, -67.5F), KeyframeAnimation.CATMULLROM),
                    key(1.2917F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, 67.5F), KeyframeAnimation.CATMULLROM),
                    key(0.9583F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.deg(0.0F, 0.0F, 67.5F), KeyframeAnimation.CATMULLROM),
                    key(1.2917F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM));
}
