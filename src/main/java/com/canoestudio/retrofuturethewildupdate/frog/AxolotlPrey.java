package com.canoestudio.retrofuturethewildupdate.frog;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Content;
import com.canoestudio.retrofuturethewildupdate.common.Owners;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Field;
import java.util.Arrays;

public final class AxolotlPrey {

    static final String CONFIG = "com.canoestudio.retrofuturelushcave.ModConfig";

    private AxolotlPrey() {
    }

    public static void init() {
        if (Loader.isModLoaded(Owners.CAVES_AND_CLIFFS) && add()) {
            MinecraftForge.EVENT_BUS.register(new Events());
        }
    }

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

    public static final class Events {

        @SubscribeEvent
        public void configChanged(ConfigChangedEvent.PostConfigChangedEvent event) {
            if (Owners.CAVES_AND_CLIFFS.equals(event.getModID())) {
                add();
            }
        }
    }
}
