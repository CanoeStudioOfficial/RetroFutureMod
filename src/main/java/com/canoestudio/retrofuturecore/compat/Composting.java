package com.canoestudio.retrofuturecore.compat;

import net.minecraft.item.Item;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class Composting {

    private static final String VILLAGE_AND_PILLAGE = "retrofuturevillageandpillage";

    private final Logger log;
    private final List<Object[]> entries = new ArrayList<Object[]>();

    public Composting(Logger log) {
        this.log = log;
    }

    public void add(float chance, Item item) {
        if (item != null) {
            this.entries.add(new Object[] {chance, item});
        }
    }

    public void handOver() {
        if (Loader.isModLoaded(VILLAGE_AND_PILLAGE) && !this.entries.isEmpty()) {
            try {
                Method register = Class.forName("com.canoestudio.retrofuturevillageandpillage.block.Compostables")
                        .getMethod("register", float.class, Item.class);
                for (Object[] entry : this.entries) {
                    register.invoke(null, entry[0], entry[1]);
                }
                this.log.info("Added {} items to the composter.", this.entries.size());
            } catch (ReflectiveOperationException | RuntimeException e) {
                this.log.warn("Could not add items to the composter; they stay uncompostable.", e);
            }
        }
    }
}
