package com.canoestudio.retrofuturevillageandpillage.trade;

public final class VillagerLevel {

    private static final int[] THRESHOLDS = {0, 10, 70, 150, 250};

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 5;

    private VillagerLevel() {
    }

    public static int levelFor(int xp) {
        int level = MIN_LEVEL;
        for (int i = 1; i < THRESHOLDS.length; i++) {
            if (xp >= THRESHOLDS[i]) {
                level = i + 1;
            }
        }
        return level;
    }

    public static int xpForLevel(int level) {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            return 0;
        }
        return THRESHOLDS[level - 1];
    }

    public static int xpForNextLevel(int level) {
        if (level < MIN_LEVEL || level >= MAX_LEVEL) {
            return 0;
        }
        return THRESHOLDS[level];
    }

    public static boolean canLevelUp(int level) {
        return level >= MIN_LEVEL && level < MAX_LEVEL;
    }
}
