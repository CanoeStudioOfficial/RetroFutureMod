package com.canoestudio.retrofuturetrickytrials.bundle;

import java.util.List;

public final class BundleTooltipLines {

    public static final String MARKER = "§z§z";
    public static final String PLACEHOLDER = MARKER + "                        ";

    private BundleTooltipLines() {
    }

    public static boolean isPlaceholder(String line) {
        return line != null && line.contains(MARKER);
    }

    public static int firstPlaceholder(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            if (isPlaceholder(lines.get(i))) {
                return i;
            }
        }
        return -1;
    }
}
