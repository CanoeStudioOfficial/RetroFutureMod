package com.canoestudio.retrofuturecore.presentation.versions;

public final class ScrollAccumulator {

    private double accumulated;

    public int add(double amount) {
        if (this.accumulated != 0.0 && Math.signum(amount) != Math.signum(this.accumulated)) {
            this.accumulated = 0.0;
        }
        this.accumulated += amount;
        int whole = (int) this.accumulated;
        this.accumulated -= whole;
        return whole;
    }

    public static double notch() {
        return notch(ScrollAccumulator.class.getClassLoader().getResource("org/lwjglx/input/Mouse.class") != null);
    }

    public static double notch(boolean lwjglx) {
        return lwjglx ? 1.0 : 120.0;
    }

    public static double amount(double notches) {
        return (Look114.DISCRETE_SCROLLING.get() ? Math.signum(notches) : notches) * Look114.SCROLL_SENSITIVITY.get();
    }
}
