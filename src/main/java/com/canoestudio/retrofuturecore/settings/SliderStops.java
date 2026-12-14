package com.canoestudio.retrofuturecore.settings;

public final class SliderStops {

    private SliderStops() {
    }

    public static double[] of(double[] bounds, int[] perUnit) {
        java.util.List<Double> out = new java.util.ArrayList<Double>();
        out.add(bounds[0]);
        for (int part = 0; part < perUnit.length; part++) {
            long from = Math.round(bounds[part] * perUnit[part]);
            long to = Math.round(bounds[part + 1] * perUnit[part]);
            for (long k = from + 1; k <= to; k++) {
                out.add(k / (double) perUnit[part]);
            }
        }
        double[] a = new double[out.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = out.get(i);
        }
        return a;
    }

    public static double value(double[] stops, double fraction) {
        double f = fraction < 0.0D ? 0.0D : fraction > 1.0D ? 1.0D : fraction;
        return stops[(int) Math.round(f * (stops.length - 1))];
    }

    public static double fraction(double[] stops, double v) {
        int last = stops.length - 1;
        if (!(v > stops[0])) {
            return 0.0D;
        }
        if (v >= stops[last]) {
            return 1.0D;
        }
        int i = 0;
        while (stops[i + 1] < v) {
            i++;
        }
        return (i + (v - stops[i]) / (stops[i + 1] - stops[i])) / last;
    }
}
