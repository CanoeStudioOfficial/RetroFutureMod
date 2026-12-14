package com.canoestudio.retrofutureupdateaquatic.water;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Content;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class WaterContent {

    public static final int WATER_OPACITY = 1;

    public static final SoundEvent UNDERWATER_ENTER = event("ambient.underwater.enter");
    public static final SoundEvent UNDERWATER_EXIT = event("ambient.underwater.exit");
    public static final SoundEvent UNDERWATER_LOOP = event("ambient.underwater.loop");
    public static final SoundEvent UNDERWATER_ADDITIONS = event("ambient.underwater.loop.additions");
    public static final SoundEvent UNDERWATER_ADDITIONS_RARE = event("ambient.underwater.loop.additions.rare");
    public static final SoundEvent UNDERWATER_ADDITIONS_ULTRA_RARE = event("ambient.underwater.loop.additions.ultra_rare");

    private WaterContent() {
    }

    public static boolean enabled() {
        return ModConfig.water.enabled;
    }

    public static ModConfig.Water config() {
        return ModConfig.water;
    }

    private static SoundEvent event(String name) {
        SoundEvent event = new SoundEvent(Content.id(name));
        event.setRegistryName(Content.id(name));
        return event;
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (enabled()) {
            event.getRegistry().registerAll(UNDERWATER_ENTER, UNDERWATER_EXIT, UNDERWATER_LOOP, UNDERWATER_ADDITIONS,
                    UNDERWATER_ADDITIONS_RARE, UNDERWATER_ADDITIONS_ULTRA_RARE);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void lightThroughWater(RegistryEvent.Register<Block> event) {
        if (enabled() && config().lightThroughWater) {
            Blocks.WATER.setLightOpacity(WATER_OPACITY);
            Blocks.FLOWING_WATER.setLightOpacity(WATER_OPACITY);
        }
    }
}
