package com.canoestudio.retrofuturetrickytrials.shelf;

import net.minecraft.util.IStringSerializable;

public enum SideChainPart implements IStringSerializable {
    UNCONNECTED("unconnected"),
    RIGHT("right"),
    CENTER("center"),
    LEFT("left");

    private final String name;

    SideChainPart(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String toString() {
        return this.name;
    }

    public boolean isConnected() {
        return this != UNCONNECTED;
    }

    public boolean isConnectionTowards(SideChainPart side) {
        return this == CENTER || this == side;
    }

    public boolean isChainEnd() {
        return this != CENTER;
    }

    public SideChainPart whenConnectedToTheRight() {
        return this == UNCONNECTED || this == LEFT ? LEFT : CENTER;
    }

    public SideChainPart whenConnectedToTheLeft() {
        return this == UNCONNECTED || this == RIGHT ? RIGHT : CENTER;
    }

    public SideChainPart whenDisconnectedFromTheRight() {
        return this == UNCONNECTED || this == LEFT ? UNCONNECTED : RIGHT;
    }

    public SideChainPart whenDisconnectedFromTheLeft() {
        return this == UNCONNECTED || this == RIGHT ? UNCONNECTED : LEFT;
    }

    public static SideChainPart byName(String name) {
        for (SideChainPart part : values()) {
            if (part.name.equals(name)) {
                return part;
            }
        }
        return UNCONNECTED;
    }
}
