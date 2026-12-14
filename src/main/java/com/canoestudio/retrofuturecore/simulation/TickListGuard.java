package com.canoestudio.retrofuturecore.simulation;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public final class TickListGuard {

    private TickListGuard() {
    }

    public static <T> Iterator<T> thisTick(List<T> list, boolean remove) {
        return remove ? Collections.<T>emptyIterator() : list.iterator();
    }
}
