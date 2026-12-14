package com.canoestudio.retrofuturecore.locator;

import net.minecraft.util.math.MathHelper;

import java.util.UUID;

public final class LocatorMath {

    public static final int VISIBLE_DEGREES = 60;
    public static final int NEAR = 128;
    public static final int FAR = 332;
    public static final int SPRITES = 4;

    private LocatorMath() {
    }

    public static double yawToCamera(float cameraYaw, float waypointDegrees) {
        return MathHelper.wrapDegrees(waypointDegrees - cameraYaw);
    }

    public static float degreesOf(double camX, double camZ, double x, double z) {
        double dx = camX - x;
        double dz = camZ - z;
        // rotateClockwise90 of (dx, dz) is (-dz, dx); atan2(dx, -dz).
        return (float) (Math.atan2(dx, -dz) * (180.0 / Math.PI));
    }

    public static boolean onBar(double degrees) {
        return !(degrees <= -VISIBLE_DEGREES) && !(degrees > VISIBLE_DEGREES);
    }

    public static int offset(double degrees) {
        return MathHelper.floor(degrees * 173.0 / 2.0 / 60.0);
    }

    public static int sprite(float distance) {
        if (distance < NEAR) {
            return 0;
        }
        if (distance >= FAR) {
            return SPRITES - 1;
        }
        // Mth.lerpInt((d - near) / (far - near), 1, size - 1)
        return 1 + MathHelper.floor((distance - NEAR) / (float) (FAR - NEAR) * (SPRITES - 2));
    }

    public static int color(UUID id, int rgb) {
        return rgb >= 0 ? 0xFF000000 | rgb : setBrightness(0xFF000000 | id.hashCode() & 0xFFFFFF, 0.9F);
    }

    public static int setBrightness(int argb, float brightness) {
        int r = argb >> 16 & 255;
        int g = argb >> 8 & 255;
        int b = argb & 255;
        int a = argb >>> 24;
        int max = Math.max(Math.max(r, g), b);
        int min = Math.min(Math.min(r, g), b);
        float range = max - min;
        float sat = max != 0 ? range / max : 0.0F;
        float hue;
        if (sat == 0.0F) {
            hue = 0.0F;
        } else {
            float rc = (max - r) / range;
            float gc = (max - g) / range;
            float bc = (max - b) / range;
            if (r == max) {
                hue = bc - gc;
            } else if (g == max) {
                hue = 2.0F + rc - bc;
            } else {
                hue = 4.0F + gc - rc;
            }
            hue /= 6.0F;
            if (hue < 0.0F) {
                hue++;
            }
        }
        if (sat == 0.0F) {
            r = g = b = Math.round(brightness * 255.0F);
            return a << 24 | r << 16 | g << 8 | b;
        }
        float h = (hue - (float) Math.floor(hue)) * 6.0F;
        float f = h - (float) Math.floor(h);
        float p = brightness * (1.0F - sat);
        float q = brightness * (1.0F - sat * f);
        float t = brightness * (1.0F - sat * (1.0F - f));
        switch ((int) h) {
            case 0:
                r = Math.round(brightness * 255.0F);
                g = Math.round(t * 255.0F);
                b = Math.round(p * 255.0F);
                break;
            case 1:
                r = Math.round(q * 255.0F);
                g = Math.round(brightness * 255.0F);
                b = Math.round(p * 255.0F);
                break;
            case 2:
                r = Math.round(p * 255.0F);
                g = Math.round(brightness * 255.0F);
                b = Math.round(t * 255.0F);
                break;
            case 3:
                r = Math.round(p * 255.0F);
                g = Math.round(q * 255.0F);
                b = Math.round(brightness * 255.0F);
                break;
            case 4:
                r = Math.round(t * 255.0F);
                g = Math.round(p * 255.0F);
                b = Math.round(brightness * 255.0F);
                break;
            case 5:
                r = Math.round(brightness * 255.0F);
                g = Math.round(p * 255.0F);
                b = Math.round(q * 255.0F);
                break;
            default:
                break;
        }
        return (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | b & 255;
    }

    public enum Pitch {
        NONE, UP, DOWN
    }

    public static Pitch horizon(float pitch, float fov) {
        double h;
        if (pitch <= -90.0F) {
            h = Double.NEGATIVE_INFINITY;
        } else if (pitch >= 90.0F) {
            h = Double.POSITIVE_INFINITY;
        } else {
            h = Math.tan(pitch * (Math.PI / 180.0)) / Math.tan(fov / 2.0F * (Math.PI / 180.0));
        }
        return h < -1.0 ? Pitch.DOWN : h > 1.0 ? Pitch.UP : Pitch.NONE;
    }

    public static Pitch point(double camX, double camY, double camZ, float yaw, float pitch, float fov, double x, double y, double z) {
        double rx = x - camX;
        double ry = y - camY;
        double rz = z - camZ;
        double sy = Math.sin(Math.toRadians(yaw));
        double cy = Math.cos(Math.toRadians(yaw));
        double sp = Math.sin(Math.toRadians(pitch));
        double cp = Math.cos(Math.toRadians(pitch));
        // The camera's forward and up.
        double depth = rx * -sy * cp + ry * -sp + rz * cy * cp;
        double up = rx * -sy * sp + ry * cp + rz * cy * sp;
        double screenY = up / (depth * Math.tan(fov / 2.0F * (Math.PI / 180.0)));
        // Behind the camera the perspective divide turns it over: z > 1, and vanilla turns y back.
        boolean behind = depth < 0.0;
        double v = behind ? -screenY : screenY;
        if (v < -1.0) {
            return Pitch.DOWN;
        }
        if (v > 1.0) {
            return Pitch.UP;
        }
        if (behind) {
            if (screenY > 0.0) {
                return Pitch.UP;
            }
            if (screenY < 0.0) {
                return Pitch.DOWN;
            }
        }
        return Pitch.NONE;
    }
}
