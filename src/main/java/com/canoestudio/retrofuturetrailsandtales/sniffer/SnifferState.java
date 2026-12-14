package com.canoestudio.retrofuturetrailsandtales.sniffer;

public enum SnifferState {
    IDLING,
    FEELING_HAPPY,
    SCENTING,
    SNIFFING,
    SEARCHING,
    DIGGING,
    RISING;

    private static final SnifferState[] VALUES = values();

    static SnifferState of(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : IDLING;
    }
}
