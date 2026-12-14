package com.canoestudio.retrofutureupdateaquatic.bubble;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Content;
import com.canoestudio.retrofutureupdateaquatic.common.LegacyWater;

import net.minecraft.block.Block;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class BubbleContent {

    static final int GENERATOR_WEIGHT = 1000;

    // Made eagerly so the block and client classes can name them; registered only when the stream is on.
    public static final SoundEvent UPWARDS_AMBIENT = sound("block.bubble_column.upwards_ambient");
    public static final SoundEvent UPWARDS_INSIDE = sound("block.bubble_column.upwards_inside");
    public static final SoundEvent WHIRLPOOL_AMBIENT = sound("block.bubble_column.whirlpool_ambient");
    public static final SoundEvent WHIRLPOOL_INSIDE = sound("block.bubble_column.whirlpool_inside");

    private static BlockBubbleColumn column;

    private BubbleContent() {
    }

    public static boolean enabled() {
        return ModConfig.bubbles.enabled;
    }

    @Nullable
    public static BlockBubbleColumn column() {
        return column;
    }

    private static SoundEvent sound(String name) {
        SoundEvent event = new SoundEvent(Content.id(name));
        event.setRegistryName(Content.id(name));
        return event;
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (!enabled()) {
            return;
        }
        column = Content.block(event.getRegistry(), "bubble_column", new BlockBubbleColumn(), null);
        column.setCreativeTab(null);
        Content.multipart(column);
        LegacyWater.always(column);
        GameRegistry.registerWorldGenerator(new BubbleGenerator(), GENERATOR_WEIGHT);
        // 1.13's magma block never boils away the water above it: its random tick only hisses inside water
        // (impossible here), and the column comes from BubbleEvents. 1.12.2's random tick set the water above to air.
        net.minecraft.init.Blocks.MAGMA.setTickRandomly(false);
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().registerAll(UPWARDS_AMBIENT, UPWARDS_INSIDE, WHIRLPOOL_AMBIENT, WHIRLPOOL_INSIDE);
    }
}
