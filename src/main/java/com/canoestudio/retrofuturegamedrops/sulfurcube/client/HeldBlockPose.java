package com.canoestudio.retrofuturegamedrops.sulfurcube.client;

public final class HeldBlockPose {

    public static final float YAW = -90.0F;
    public static final float X = -0.5F;
    public static final float Y = -0.518F;
    public static final float Z = 0.5F;
    public static final float LEGACY_DRAW_YAW = 90.0F;

    private HeldBlockPose() {
    }

    public static double[] place(double x, double y, double z) {
        double[] p = rotateY(LEGACY_DRAW_YAW, x, y, z);
        p = new double[] {p[0] + X, p[1] + Y, p[2] + Z};
        return rotateY(YAW, p[0], p[1], p[2]);
    }

    private static double[] rotateY(float deg, double x, double y, double z) {
        double r = Math.toRadians(deg);
        double c = Math.cos(r);
        double s = Math.sin(r);
        return new double[] {x * c + z * s, y, -x * s + z * c};
    }
}
