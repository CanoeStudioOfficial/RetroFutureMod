package com.canoestudio.retrofuturetrailsandtales.armadillo;

public enum ArmadilloState {
    IDLE("idle", false, 0) {
        @Override
        public boolean shouldHideInShell(long inStateTicks) {
            return false;
        }
    },
    ROLLING("rolling", true, 10) {
        @Override
        public boolean shouldHideInShell(long inStateTicks) {
            return inStateTicks > 5L;
        }
    },
    SCARED("scared", true, 50) {
        @Override
        public boolean shouldHideInShell(long inStateTicks) {
            return true;
        }
    },
    UNROLLING("unrolling", true, 30) {
        @Override
        public boolean shouldHideInShell(long inStateTicks) {
            return inStateTicks < 26L;
        }
    };

    private final String serializedName;
    private final boolean threatened;
    private final int animationDuration;

    ArmadilloState(String serializedName, boolean threatened, int animationDuration) {
        this.serializedName = serializedName;
        this.threatened = threatened;
        this.animationDuration = animationDuration;
    }

    public abstract boolean shouldHideInShell(long inStateTicks);

    public boolean isThreatened() {
        return this.threatened;
    }

    public int animationDuration() {
        return this.animationDuration;
    }

    public String serializedName() {
        return this.serializedName;
    }

    public static ArmadilloState fromName(String name) {
        for (ArmadilloState s : values()) {
            if (s.serializedName.equals(name)) {
                return s;
            }
        }
        return IDLE;
    }

    public static ArmadilloState byId(int id) {
        ArmadilloState[] all = values();
        return id >= 0 && id < all.length ? all[id] : IDLE;
    }
}
