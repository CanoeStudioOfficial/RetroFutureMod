package com.canoestudio.retrofuturecore.structure;

import javax.annotation.Nullable;

public interface StartRule {

    ScatteredPlacement grid();

    @Nullable
    String startAt(int chunkX, int chunkZ);
}
