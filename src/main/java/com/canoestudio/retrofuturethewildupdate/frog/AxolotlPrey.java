package com.canoestudio.retrofuturethewildupdate.frog;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Content;
import com.canoestudio.retrofuturethewildupdate.common.Owners;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Field;
import java.util.Arrays;

/**
 * 22w11a: axolotls hunt tadpoles. 1.19 adds the tadpole to {@code #axolotl_hunt_targets}, so a tadpole is prey
 * like a fish: attacked in water, then two minutes of hunting cooldown.
 *
 * <p>The axolotl is Caves &amp; Cliffs Backport's, whose hunt targets are its config list
 * {@code axolotls.huntTargets} of registry names. The tadpole is added to that list when C&amp;C is installed,
 * by reflection (this mod never links against C&amp;C), and again after C&amp;C's config screen re-reads the
 * list from its file.
 */
public final class AxolotlPrey {

    static final String CONFIG = "com.canoestudio.retrofuturelushcave.ModConfig";

    private AxolotlPrey() {
    }

    /** Called from the frogs' init, once the tadpole is registered. */
    public static void init() {
        if (ModIds.loaded(Owners.CAVES_AND_CLIFFS) && add()) {
            MinecraftForge.EVENT_BUS.register(new Events());
        }
    }

    /** @return true if the tadpole is in C&amp;C's hunt targets now */
    public static boolean add() {
        String tadpole = Content.id("tadpole").toString();
        try {
            Object axolotls = Class.forName(CONFIG).getField("axolotls").get(null);
            Field field = axolotls.getClass().getField("huntTargets");
            String[] targets = (String[]) field.get(axolotls);
            if (targets == null) {
                targets = new String[0];
            }
            if (Arrays.asList(targets).contains(tadpole)) {
                return true;
            }
            String[] more = Arrays.copyOf(targets, targets.length + 1);
            more[targets.length] = tadpole;
            field.set(axolotls, more);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            RetroFutureWildUpdate.LOGGER.warn("Could not make Caves & Cliffs' axolotls hunt tadpoles.", e);
            return false;
        }
    }

    /** C&amp;C's config screen syncs its fields from the file on the change event; the list is topped up after. */
    public static final class Events {

        @SubscribeEvent
        public void configChanged(ConfigChangedEvent.PostConfigChangedEvent event) {
            if (Owners.CAVES_AND_CLIFFS.equals(event.getModID())) {
                add();
            }
        }
    }
}
