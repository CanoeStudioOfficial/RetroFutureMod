package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class NotificationTime {

    private NotificationTime() {
    }

    public static double multiplier() {
        if (!Presentation.NOTIFICATION_TIME.isShown()) {
            return 1.0;
        }
        double m = Presentation.NOTIFICATION_TIME.get();
        return m > 0.0 ? m : 1.0;
    }

    public static long toastTime(long delta) {
        double m = multiplier();
        return m == 1.0 ? delta : (long) (delta / m);
    }

    public static long subtitleTime(long vanilla) {
        double m = multiplier();
        return m == 1.0 ? vanilla : (long) (vanilla * m);
    }

    public static float subtitleFade(float vanilla) {
        return (float) (vanilla * multiplier());
    }

    public static int highlightTicks(int vanilla) {
        double m = multiplier();
        return m == 1.0 ? vanilla : (int) (vanilla * m);
    }
}
