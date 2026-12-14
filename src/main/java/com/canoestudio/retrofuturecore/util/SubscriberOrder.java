package com.canoestudio.retrofuturecore.util;

import net.minecraftforge.fml.common.discovery.ASMDataTable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public final class SubscriberOrder {

    private SubscriberOrder() {
    }

    public static Iterator<?> sorted(Set<?> subscribers) {
        try {
            List<Object> out = new ArrayList<Object>(subscribers);
            out.sort(Comparator.comparing(SubscriberOrder::key));
            return out.iterator();
        } catch (Throwable t) {
            return subscribers.iterator();
        }
    }

    private static String key(Object data) {
        if (data instanceof ASMDataTable.ASMData) {
            ASMDataTable.ASMData asm = (ASMDataTable.ASMData) data;
            return asm.getClassName() + '#' + asm.getObjectName();
        }
        return String.valueOf(data);
    }
}
