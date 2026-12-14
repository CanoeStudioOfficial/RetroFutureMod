package com.canoestudio.retrofuturetrailsandtales.camel.client;

import static com.canoestudio.retrofuturetrailsandtales.camel.client.KeyframeAnimation.key;

final class CamelBabyAnimations {

    private CamelBabyAnimations() {
    }

    static final KeyframeAnimation CAMEL_BABY_WALK = KeyframeAnimation.withLength(1.5F)
            .looping()
            .add("root", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, -2.5F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 2.5F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4583F, KeyframeAnimation.pos(0.0F, 0.0F, 0.1F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-22.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(-22.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.075F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.pos(0.075F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.2083F, KeyframeAnimation.pos(0.075F, 4.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.pos(0.075F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(-22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4583F, KeyframeAnimation.pos(-0.1F, 4.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.pos(-0.1F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.pos(-0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.deg(-9.49F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5833F, KeyframeAnimation.deg(-17.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.2083F, KeyframeAnimation.deg(7.38F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.25F, KeyframeAnimation.pos(-0.1F, 5.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5833F, KeyframeAnimation.pos(-0.1F, 0.0F, -0.1F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.pos(-0.1F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-15.83F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(22.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.deg(-7.38F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.25F, KeyframeAnimation.deg(-21.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(-15.83F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.6667F, KeyframeAnimation.pos(0.1F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.pos(0.1F, 4.0F, 0.17F), KeyframeAnimation.CATMULLROM),
                    key(1.2083F, KeyframeAnimation.pos(0.1F, 0.0F, -0.11F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.pos(0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.375F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.CATMULLROM),
                    key(0.75F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.125F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(15.94F, -8.42F, 20.94F), KeyframeAnimation.LINEAR),
                    key(0.75F, KeyframeAnimation.deg(15.94F, 8.42F, -20.94F), KeyframeAnimation.CATMULLROM),
                    key(1.5F, KeyframeAnimation.deg(15.94F, -8.42F, 20.94F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -0.6F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4583F, KeyframeAnimation.pos(0.0F, -0.6F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_BABY_STANDUP = KeyframeAnimation.withLength(2.6F)
            .looping()
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(-12.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-12.6F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -13.25F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.pos(0.0F, -13.25F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.pos(0.0F, -11.52F, -0.85F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.pos(0.0F, -9.4335F, -1.6246F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, -9.15F, -1.58F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.pos(0.0F, -8.5F, -1.3F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(0.0F, -1.7F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.3F, KeyframeAnimation.pos(0.0F, -0.1F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.deg(-75.21F, 9.37F, 2.45F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.deg(-70.21F, 9.37F, 2.45F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.deg(-40.55F, 8.68F, 1.23F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-40.55F, 8.68F, 1.23F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(-20.45F, 7.61F, 0.74F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-20.45F, 7.61F, 0.74F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(-20.45F, 7.61F, 0.74F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.1F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.1F, -11.0F, 6.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.pos(0.1F, -8.0F, 6.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.pos(-0.12F, -7.18F, 5.0F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.pos(-0.9942F, -2.3474F, 2.2929F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(-0.9942F, -2.3474F, 2.2929F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.pos(-0.72F, -0.6F, 1.71F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(-0.72F, -0.6F, 1.71F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.pos(-0.72F, -0.6F, 1.71F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(-0.21F, -0.55F, 1.05F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.pos(-0.21F, 0.73F, 0.52F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(0.05F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.1F, KeyframeAnimation.pos(0.05F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.deg(-74.2F, -9.3F, -2.45F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.deg(-69.2F, -9.32F, -2.4F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.deg(-46.75F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-46.75F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(-24.31F, -9.2F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-24.31F, -9.2F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(-24.31F, -9.2F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(-12.15F, -4.6F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-12.15F, -4.6F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -11.0F, 6.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.pos(0.0F, -7.89F, 4.96F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.pos(0.0F, -6.89F, 4.96F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.pos(0.65F, -2.98F, 3.56F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.65F, -2.98F, 3.56F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.pos(0.5F, -0.69F, 2.47F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.5F, -0.69F, 2.47F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(0.5F, -0.69F, 2.47F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(0.4F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.1F, KeyframeAnimation.pos(0.2F, 1.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.pos(-0.025F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.pos(-0.02F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, -12.0F, -0.5F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.deg(-90.0F, -12.0F, -0.5F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(-89.79F, -17.4F, -0.8F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.deg(-89.38F, -11.59F, -0.99F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(-89.09F, -7.49F, -0.98F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-88.5F, -4.3F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(-79.5F, -4.3F, -1.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(-66.11F, -4.19F, -1.05F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-47.51F, -4.19F, -1.05F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(-35.11F, -4.19F, -1.05F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.deg(-20.63F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.1F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(1.5F, -10.949F, 1.9507F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.pos(1.5F, -10.949F, 1.9507F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(1.0F, -11.0F, 1.75F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.pos(0.16F, -11.11F, 0.49F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.pos(-0.81F, -10.95F, -0.02F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(-0.77F, -10.8F, -0.94F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.pos(-0.77F, -8.7F, -0.94F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(-1.6F, -6.43F, -1.59F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(-1.36F, -3.37F, -1.65F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(-1.2F, -1.33F, -1.69F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.pos(-0.6F, 2.0F, -0.3F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(-0.2F, 1.9F, -1.0F), KeyframeAnimation.LINEAR),
                    key(2.1F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 12.0F, 0.5F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.deg(-90.0F, 12.0F, 0.5F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(-90.0F, 17.5F, 1.0F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.deg(-90.0F, 8.5F, 0.73F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(-90.0F, 3.0F, 0.37F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-75.38F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(-56.38F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(-30.15F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(3.6F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.1F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-1.3F, -11.0F, 1.95F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.pos(-1.3F, -11.0F, 1.95F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(-0.7F, -10.9F, 1.8F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.pos(-0.06F, -11.2F, 0.21F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.pos(0.39F, -11.2F, -0.23F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.24F, -8.0F, -1.27F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(0.34F, -4.53F, -0.8F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.pos(0.3F, -1.88F, -0.42F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.pos(0.25F, 0.18F, 0.3F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.pos(0.25F, 1.48F, -1.75F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(0.1F, 0.0F, -0.4F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.pos(0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.1F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-4.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.deg(5.65F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(40.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(46.68F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.6F, KeyframeAnimation.deg(37.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.0F, 0.8368F, 1.9553F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.pos(0.0F, -0.95F, 1.5F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.pos(0.0F, -0.95F, 1.42F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, -0.95F, 1.42F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(46.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.deg(46.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.deg(39.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(40.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.deg(47.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.deg(49.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(52.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(50.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(42.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(1.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(7.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.deg(6.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.3F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.8F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(0.0F, 0.0F, 5.0F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(0.0F, 0.0F, -23.75F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.deg(0.0F, 0.0F, -23.75F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.deg(0.0F, 0.0F, 12.5F), KeyframeAnimation.LINEAR),
                    key(2.4F, KeyframeAnimation.deg(0.0F, 0.0F, 67.5F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.POSITION,
                    key(2.3F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.4F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(0.0F, 0.0F, -7.5F), KeyframeAnimation.LINEAR),
                    key(1.9F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.LINEAR),
                    key(2.2F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.LINEAR),
                    key(2.3F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.LINEAR),
                    key(2.4F, KeyframeAnimation.deg(0.0F, 0.0F, -55.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.POSITION,
                    key(2.3F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.4F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.5F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.6F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_BABY_DASH = KeyframeAnimation.withLength(0.5F)
            .looping()
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -2.8F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(67.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(112.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(67.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(112.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(67.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.0F, 0.0F, 1.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(44.9727F, 1.7675F, -1.7683F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(44.9727F, 1.7675F, -1.7683F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(44.9727F, 1.7675F, -1.7683F), KeyframeAnimation.CATMULLROM))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.05F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(44.9727F, -1.7675F, 1.7683F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(44.9727F, -1.7675F, 1.7683F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(-90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-0.05F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-0.05F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.125F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.25F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.375F, KeyframeAnimation.deg(90.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(0.5F, KeyframeAnimation.deg(-45.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.05F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, -67.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, -67.5F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 67.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 67.5F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_BABY_IDLE = KeyframeAnimation.withLength(4.0F)
            .looping()
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.0F, KeyframeAnimation.deg(4.9811F, 0.4352F, -4.9811F), KeyframeAnimation.CATMULLROM),
                    key(3.0F, KeyframeAnimation.deg(4.9872F, -0.2942F, 3.3674F), KeyframeAnimation.CATMULLROM),
                    key(4.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(2.0F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(4.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.5F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.625F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.CATMULLROM),
                    key(2.75F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.875F, KeyframeAnimation.deg(0.0F, 0.0F, 22.5F), KeyframeAnimation.CATMULLROM),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.CATMULLROM),
                    key(4.0F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.CATMULLROM))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.5F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.625F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.CATMULLROM),
                    key(2.75F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.CATMULLROM),
                    key(2.875F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.CATMULLROM),
                    key(3.0F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.CATMULLROM),
                    key(4.0F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.CATMULLROM))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -0.1F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_BABY_SIT = KeyframeAnimation.withLength(2.0F)
            .looping()
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4F, KeyframeAnimation.deg(9.26F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.6F, KeyframeAnimation.deg(18.15F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(30.0F, 0.0F, 0.0F), KeyframeAnimation.CATMULLROM),
                    key(1.2F, KeyframeAnimation.deg(21.14F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(15.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -0.1F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.2F, KeyframeAnimation.pos(0.0F, -1.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4F, KeyframeAnimation.pos(0.0F, -2.21F, 0.04F), KeyframeAnimation.LINEAR),
                    key(0.6F, KeyframeAnimation.pos(0.0F, -2.21F, 0.04F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(0.0F, -5.23F, 0.33F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.pos(0.0F, -6.06F, 0.17F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(0.0F, -11.7F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.pos(0.0F, -13.35F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.pos(0.0F, -13.25F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(0.0F, -13.25F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, -13.25F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.deg(-23.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-44.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(-73.25F, 6.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.125F, -0.1F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.125F, -0.1F, 0.4F), KeyframeAnimation.LINEAR),
                    key(0.6F, KeyframeAnimation.pos(0.12F, -0.15F, 2.5F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.pos(0.12F, -0.6F, 4.6F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.pos(0.12F, -0.87F, 5.97F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(0.125F, -1.0F, 6.9F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(0.325F, -2.6F, 7.6F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(-0.28F, -7.45F, 8.06F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.pos(0.1F, -11.0F, 6.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(0.1F, -11.0F, 6.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.1F, -11.0F, 6.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(-2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.deg(-23.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.deg(-30.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-45.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(-73.5F, -6.5F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-0.125F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(-0.125F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.6F, KeyframeAnimation.pos(-0.13F, -0.18F, 2.35F), KeyframeAnimation.LINEAR),
                    key(0.7F, KeyframeAnimation.pos(-0.13F, -0.57F, 4.7F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.pos(-0.13F, -0.86F, 6.07F), KeyframeAnimation.LINEAR),
                    key(1.0F, KeyframeAnimation.pos(-0.125F, -1.0F, 6.8F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(-0.22F, -2.7F, 7.8F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(0.19F, -7.5F, 8.01F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.pos(0.0F, -11.0F, 6.0F), KeyframeAnimation.LINEAR),
                    key(1.7F, KeyframeAnimation.pos(0.0F, -10.9F, 6.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, -11.0F, 6.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(-10.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-31.47F, -0.45F, 1.29F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(-49.78F, -10.29F, -1.15F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(-79.21F, -13.72F, -1.53F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(-90.0F, -11.88F, -0.54F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-90.0F, -11.88F, -0.54F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(-0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.pos(-0.1F, 0.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(0.56F, -3.49F, 2.18F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(1.22F, -8.72F, 3.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.pos(1.4F, -10.95F, 1.95F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(1.4F, -10.95F, 1.95F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(-10.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-31.13F, 0.56F, -1.3F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(-49.8F, 10.3F, 1.15F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(-79.21F, 13.72F, 1.53F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(-90.0F, 11.89F, 0.54F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-90.0F, 11.89F, 0.54F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.5F, KeyframeAnimation.pos(0.1F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.pos(0.1F, 0.0F, 1.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(0.2F, -0.75F, 1.5F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.pos(-0.51F, -3.49F, 2.18F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(-1.22F, -8.72F, 3.1F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.pos(-1.33F, -11.0F, 1.95F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(-1.33F, -11.0F, 1.95F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1F, KeyframeAnimation.deg(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4F, KeyframeAnimation.deg(-20.42F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(-31.25F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.deg(-26.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(-19.25F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(-14.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(-4.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(-4.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(-4.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.1F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.4F, KeyframeAnimation.pos(0.0F, 0.38F, 0.44F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.pos(0.0F, 0.35F, 0.88F), KeyframeAnimation.LINEAR),
                    key(1.1F, KeyframeAnimation.pos(0.0F, -0.3F, 1.21F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.pos(0.0F, -0.3F, 1.22F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.pos(0.0F, 0.0F, 1.22F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(0.9F, KeyframeAnimation.deg(5.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(25.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(52.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(62.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.deg(52.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(52.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.POSITION,
                    key(1.4F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(1.8F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(0.0F, 0.0F, -62.5F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(0.0F, 0.0F, -45.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, 20.0F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.POSITION,
                    key(1.2F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.LINEAR),
                    key(1.2F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.LINEAR),
                    key(1.3F, KeyframeAnimation.deg(0.0F, 0.0F, 60.0F), KeyframeAnimation.LINEAR),
                    key(1.4F, KeyframeAnimation.deg(0.0F, 0.0F, 45.0F), KeyframeAnimation.LINEAR),
                    key(1.5F, KeyframeAnimation.deg(0.0F, 0.0F, -20.0F), KeyframeAnimation.LINEAR),
                    key(1.6F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR),
                    key(2.0F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.POSITION,
                    key(1.2F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR));

    static final KeyframeAnimation CAMEL_BABY_SIT_POSE = KeyframeAnimation.withLength(0.0F)
            .looping()
            .add("body", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(2.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("body", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -13.25F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.1F, -11.0F, 6.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, -10.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_front_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, -11.0F, 6.0F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, -11.88F, -0.54F), KeyframeAnimation.LINEAR))
            .add("left_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(1.4F, -10.95F, 1.95F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-90.0F, 11.89F, 0.54F), KeyframeAnimation.LINEAR))
            .add("right_hind_leg", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(-1.33F, -11.0F, 1.95F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(-4.75F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("head", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 1.22F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(52.5F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("tail", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, -22.5F), KeyframeAnimation.LINEAR))
            .add("left_ear", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.ROTATION,
                    key(0.0F, KeyframeAnimation.deg(0.0F, 0.0F, 15.0F), KeyframeAnimation.LINEAR))
            .add("right_ear", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("root", KeyframeAnimation.POSITION,
                    key(0.0F, KeyframeAnimation.pos(0.0F, 0.0F, 0.0F), KeyframeAnimation.LINEAR))
            .add("root", KeyframeAnimation.SCALE,
                    key(0.0F, KeyframeAnimation.scale(1.0F, 1.0F, 1.0F), KeyframeAnimation.LINEAR));
}
