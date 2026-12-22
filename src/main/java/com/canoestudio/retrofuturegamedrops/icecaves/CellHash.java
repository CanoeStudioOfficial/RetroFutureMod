package com.canoestudio.retrofuturegamedrops.icecaves;

/** Hash arithmetic shared by the ice and sulfur cave cells. */
public final class CellHash {
    private CellHash() {
    }

    /**
     * {@link Long#remainderUnsigned} for a positive divisor without Java 8's two {@code BigInteger}s per negative
     * dividend (this runs for every worldgen column); the same results (Java 9's own formula).
     */
    public static long remainderUnsigned(long dividend, long divisor) {
        long q = (dividend >>> 1) / divisor << 1;
        long r = dividend - q * divisor;
        return Long.compareUnsigned(r, divisor) >= 0 ? r - divisor : r;
    }
}
