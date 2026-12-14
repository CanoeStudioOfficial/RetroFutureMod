package com.canoestudio.retrofuturecore.presentation;

import javax.annotation.Nullable;

public final class Darkness {

    public interface Source {
        float factor(float partialTicks);

        float scale();
    }

    @Nullable
    private static volatile Source source;

    private Darkness() {
    }

    public static void register(Source darkness) {
        source = darkness;
    }

    @Nullable
    public static Source source() {
        return source;
    }
}
