package com.canoestudio.retrofuturegamedrops.icecaves;

public final class CellHash {
    private CellHash() {
    }

    public static long remainderUnsigned(long dividend, long divisor) {
        long q = (dividend >>> 1) / divisor << 1;
        long r = dividend - q * divisor;
        return Long.compareUnsigned(r, divisor) >= 0 ? r - divisor : r;
    }
}
