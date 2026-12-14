package com.canoestudio.retrofuturetrailsandtales.asm;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

public final class Asm {

    public static final Logger LOG = LogManager.getLogger("Trails and Tales Backport Core");

    public static final List<String> APPLIED = new ArrayList<String>();

    private Asm() {
    }

    public static synchronized void applied(String patch) {
        APPLIED.add(patch);
        LOG.info("Applied {}", patch);
    }
}
