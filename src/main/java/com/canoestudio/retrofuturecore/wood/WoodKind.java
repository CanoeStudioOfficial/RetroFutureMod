package com.canoestudio.retrofuturecore.wood;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class WoodKind {

    public final String namespace;

    public final String name;

    public final MapColor planksColor;
    public final MapColor barkColor;

    public final SoundType sound;

    public final SoundEvent doorOpen;
    public final SoundEvent doorClose;
    public final SoundEvent trapdoorOpen;
    public final SoundEvent trapdoorClose;
    public final SoundEvent buttonOn;
    public final SoundEvent buttonOff;
    public final SoundEvent plateOn;
    public final SoundEvent plateOff;
    public final SoundEvent gateOpen;
    public final SoundEvent gateClose;

    public final boolean vanilla;

    private final List<SoundEvent> events = new ArrayList<SoundEvent>();

    public WoodKind(String namespace, String name, MapColor planksColor, MapColor barkColor) {
        this.namespace = namespace;
        this.name = name;
        this.planksColor = planksColor;
        this.barkColor = barkColor;
        this.vanilla = true;
        this.sound = SoundType.WOOD;
        this.doorOpen = SoundEvents.BLOCK_WOODEN_DOOR_OPEN;
        this.doorClose = SoundEvents.BLOCK_WOODEN_DOOR_CLOSE;
        this.trapdoorOpen = SoundEvents.BLOCK_WOODEN_TRAPDOOR_OPEN;
        this.trapdoorClose = SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE;
        this.buttonOn = SoundEvents.BLOCK_WOOD_BUTTON_CLICK_ON;
        this.buttonOff = SoundEvents.BLOCK_WOOD_BUTTON_CLICK_OFF;
        this.plateOn = SoundEvents.BLOCK_WOOD_PRESSPLATE_CLICK_ON;
        this.plateOff = SoundEvents.BLOCK_WOOD_PRESSPLATE_CLICK_OFF;
        this.gateOpen = SoundEvents.BLOCK_FENCE_GATE_OPEN;
        this.gateClose = SoundEvents.BLOCK_FENCE_GATE_CLOSE;
    }

    public WoodKind(String namespace, String name, String soundSet, MapColor planksColor, MapColor barkColor) {
        this.namespace = namespace;
        this.name = name;
        this.planksColor = planksColor;
        this.barkColor = barkColor;
        this.vanilla = false;
        String b = "block." + soundSet;
        this.sound = new SoundType(1.0F, 1.0F, event(b + ".break"), event(b + ".step"), event(b + ".place"),
                event(b + ".hit"), event(b + ".fall"));
        this.doorOpen = event(b + "_door.open");
        this.doorClose = event(b + "_door.close");
        this.trapdoorOpen = event(b + "_trapdoor.open");
        this.trapdoorClose = event(b + "_trapdoor.close");
        this.buttonOn = event(b + "_button.click_on");
        this.buttonOff = event(b + "_button.click_off");
        this.plateOn = event(b + "_pressure_plate.click_on");
        this.plateOff = event(b + "_pressure_plate.click_off");
        this.gateOpen = event(b + "_fence_gate.open");
        this.gateClose = event(b + "_fence_gate.close");
    }

    public ResourceLocation id(String path) {
        return new ResourceLocation(this.namespace, path);
    }

    private SoundEvent event(String name) {
        SoundEvent event = new SoundEvent(id(name));
        event.setRegistryName(id(name));
        this.events.add(event);
        return event;
    }

    public List<SoundEvent> soundEvents() {
        return Collections.unmodifiableList(this.events);
    }

    public static SoundType soundType(String namespace, List<SoundEvent> sink, String prefix, float volume, float pitch) {
        SoundEvent[] e = new SoundEvent[5];
        String[] parts = {"break", "step", "place", "hit", "fall"};
        for (int i = 0; i < 5; i++) {
            ResourceLocation id = new ResourceLocation(namespace, prefix + "." + parts[i]);
            e[i] = new SoundEvent(id);
            e[i].setRegistryName(id);
            sink.add(e[i]);
        }
        return new SoundType(volume, pitch, e[0], e[1], e[2], e[3], e[4]);
    }
}
