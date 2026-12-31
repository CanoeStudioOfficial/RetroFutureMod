package com.canoestudio.retrofuturetrailsandtales.asm;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * This coremod's log and its record of the patches applied, which the self-tests read. The helpers the transformers
 * share (reading and writing classes, matching members by MCP or SRG name) are RetroFutureCore's {@code AsmUtil}.
 */
public final class Asm {

    public static final Logger LOG = LogManager.getLogger("Trails and Tales RetroFutureCore");

    /** Which patches the running game applied, by number ("P1"), for the self-tests. */
    public static final List<String> APPLIED = new ArrayList<String>();

    private Asm() {
    }

    public static synchronized void applied(String patch) {
        APPLIED.add(patch);
        LOG.info("Applied {}", patch);
    }
}
