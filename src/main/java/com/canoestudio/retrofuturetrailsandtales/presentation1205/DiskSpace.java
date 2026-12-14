package com.canoestudio.retrofuturetrailsandtales.presentation1205;

import javax.annotation.Nullable;
import java.io.File;
import java.nio.file.Files;

public final class DiskSpace {

    public static final long WARNING_THRESHOLD = 67108864L;

    @Nullable
    public static volatile Long testUsableSpace;

    private DiskSpace() {
    }

    public static long estimate(File folder) {
        Long test = testUsableSpace;
        if (test != null) {
            return test;
        }
        try {
            return Files.getFileStore(folder.toPath()).getUsableSpace();
        } catch (Exception e) {
            return Long.MAX_VALUE;
        }
    }

    public static boolean isLow(File folder) {
        return estimate(folder) < WARNING_THRESHOLD;
    }
}
