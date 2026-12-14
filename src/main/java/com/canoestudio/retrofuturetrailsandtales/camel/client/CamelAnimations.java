package com.canoestudio.retrofuturetrailsandtales.camel.client;

import static com.canoestudio.retrofuturetrailsandtales.camel.client.KeyframeAnimation.key;

final class CamelAnimations {

    private CamelAnimations() {
    }

    static final KeyframeAnimation CAMEL_WALK = KeyframeAnimation.withLength(1.5F)
            .looping()
            .add("root", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.CATMULLROM))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(-22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.4583F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(-22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.2083F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-20.4F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.375F, KeyframeAnimation.deg(-22.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-20.4F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -0.21F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.0833F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.375F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, -0.21F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.625F, KeyframeAnimation.deg(-22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.pos(0.0F, 4.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.625F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(15.94102F, -8.42106F, 20.94102F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(15.94102F, 8.42106F, -20.94102F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(15.94102F, -8.42106F, 20.94102F), KeyframeAnimation.CATMULLROM));

    static final KeyframeAnimation CAMEL_SIT = KeyframeAnimation.withLength(2.0F)
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.deg(24.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(0.0F, 0.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.pos(0.0F, -6.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, -19.9F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, -2.0F, 11.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, -2.0F, 11.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(0.0F, -8.4F, 11.4F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, -20.6F, 12.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, -2.0F, 11.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, -2.0F, 11.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(0.0F, -8.4F, 11.4F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, -20.6F, 12.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-10.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(-15.0F, -3.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(-65.0F, -9.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-90.0F, -15.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(1.0F, -0.62F, 0.25F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(0.5F, -11.25F, 2.5F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(1.0F, -20.5F, 5.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-10.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(-15.0F, 3.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(-65.0F, 9.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-90.0F, 15.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.0F, 0.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(-1.0F, -0.62F, 0.25F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(-0.5F, -11.25F, 2.5F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(-1.0F, -20.5F, 5.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.deg(-27.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-21.25F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(80.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(50.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_SIT_POSE = KeyframeAnimation.withLength(1.0F)
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -19.9F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, -19.9F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -20.6F, 12.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, -20.6F, 12.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -20.6F, 12.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, -20.6F, 12.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, -15.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-90.0F, -15.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(1.0F, -20.5F, 5.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(1.0F, -20.5F, 5.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 15.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-90.0F, 15.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-1.0F, -20.5F, 5.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(-1.0F, -20.5F, 5.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(50.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(50.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_STANDUP = KeyframeAnimation.withLength(2.6F)
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.deg(-17.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.8F, KeyframeAnimation.deg(-17.83F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.3F, KeyframeAnimation.deg(-5.83F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -19.9F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.pos(0.0F, -19.9F, -3.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.pos(0.0F, -12.76F, -4.0F), KeyframeAnimation.CATMULLROM),
                    key(1.8F, KeyframeAnimation.pos(0.0F, -10.1F, -4.0F), KeyframeAnimation.CATMULLROM),
                    key(2.3F, KeyframeAnimation.pos(0.0F, -2.9F, -2.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-49.06F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.deg(-22.5F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.deg(-25.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -20.6F, 12.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.0F, -20.6F, 8.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(0.0F, -7.14F, 4.42F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.pos(0.0F, -1.27F, -1.33F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.pos(0.0F, -1.27F, -0.33F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-49.06F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.deg(-22.5F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.deg(-25.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -20.6F, 12.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.0F, -20.6F, 8.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(0.0F, -7.14F, 4.42F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.pos(0.0F, -1.27F, -1.33F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.pos(0.0F, -1.27F, -0.33F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, -15.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.6F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-60.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.deg(30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(1.0F, -20.5F, 5.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.pos(-2.0F, -20.5F, 3.0F), KeyframeAnimation.LINEAR),
                    key(0.6F, KeyframeAnimation.pos(-2.0F, -20.5F, 3.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(-2.0F, -10.5F, 2.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(-2.0F, -0.4F, -3.9F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(-2.0F, -4.3F, -9.8F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.pos(-1.0F, -2.5F, -5.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 15.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.6F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-60.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(35.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.deg(30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-1.0F, -20.5F, 5.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.pos(2.0F, -20.5F, 3.0F), KeyframeAnimation.LINEAR),
                    key(0.6F, KeyframeAnimation.pos(2.0F, -20.5F, 3.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(2.0F, -10.5F, 2.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(2.0F, -0.4F, -3.9F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(2.0F, -4.3F, -9.8F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.pos(1.0F, -2.5F, -5.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.deg(55.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(65.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.4F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(50.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4F, KeyframeAnimation.deg(55.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(55.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(17.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_DASH = KeyframeAnimation.withLength(0.5F)
            .looping()
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(67.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(112.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(67.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(112.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(67.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(10.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(10.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(10.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(44.97272F, 1.76749F, -1.76833F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(44.97272F, 1.76749F, -1.76833F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(44.97272F, 1.76749F, -1.76833F), KeyframeAnimation.CATMULLROM))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(44.97272F, -1.76749F, 1.76833F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(44.97272F, -1.76749F, 1.76833F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, -67.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, -67.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 67.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 67.5F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_IDLE = KeyframeAnimation.withLength(4.0F)
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.deg(4.98107F, 0.43523F, -4.98107F), KeyframeAnimation.CATMULLROM),
                    key(3.0F, KeyframeAnimation.deg(4.9872F, -0.29424F, 3.36745F), KeyframeAnimation.CATMULLROM),
                    key(4.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.0F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(4.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(2.5F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.625F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.CATMULLROM),
                    key(2.75F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.875F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.CATMULLROM),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.CATMULLROM))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(2.5F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.625F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.CATMULLROM),
                    key(2.75F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.875F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.CATMULLROM),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.CATMULLROM));
}
