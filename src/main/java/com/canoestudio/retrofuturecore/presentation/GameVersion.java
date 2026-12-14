package com.canoestudio.retrofuturecore.presentation;

import java.util.Arrays;

public final class GameVersion implements Comparable<GameVersion> {

    public static final GameVersion BASE = parse("1.12.2");

    private final int[] parts;
    private final String text;

    private GameVersion(int[] parts, String text) {
        this.parts = parts;
        this.text = text;
    }

    public static GameVersion parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("null version");
        }
        String[] split = text.trim().split("\\.");
        if (split.length < 2 || split.length > 4) {
            throw new IllegalArgumentException("not a release number: \"" + text + "\"");
        }
        int[] parts = new int[split.length];
        for (int i = 0; i < split.length; i++) {
            try {
                parts[i] = Integer.parseInt(split[i]);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("not a release number: \"" + text + "\"");
            }
            if (parts[i] < 0) {
                throw new IllegalArgumentException("not a release number: \"" + text + "\"");
            }
        }
        // "1.14.0" is written "1.14", as Mojang names it.
        int length = parts.length;
        while (length > 2 && parts[length - 1] == 0) {
            length--;
        }
        int[] trimmed = Arrays.copyOf(parts, length);
        StringBuilder canonical = new StringBuilder();
        for (int i = 0; i < trimmed.length; i++) {
            if (i > 0) {
                canonical.append('.');
            }
            canonical.append(trimmed[i]);
        }
        return new GameVersion(trimmed, canonical.toString());
    }

    public boolean isAtLeast(GameVersion other) {
        return compareTo(other) >= 0;
    }

    public boolean isAtLeast(String other) {
        return isAtLeast(parse(other));
    }

    @Override
    public int compareTo(GameVersion o) {
        int n = Math.max(this.parts.length, o.parts.length);
        for (int i = 0; i < n; i++) {
            int a = i < this.parts.length ? this.parts[i] : 0;
            int b = i < o.parts.length ? o.parts[i] : 0;
            if (a != b) {
                return a < b ? -1 : 1;
            }
        }
        return 0;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof GameVersion && compareTo((GameVersion) o) == 0;
    }

    @Override
    public int hashCode() {
        return this.text.hashCode();
    }

    @Override
    public String toString() {
        return this.text;
    }
}
