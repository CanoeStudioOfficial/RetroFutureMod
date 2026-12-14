package com.canoestudio.retrofuturenetherupdate.changes;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Content;

import net.minecraft.block.Block;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class ChangesContent {

    private static boolean hoes;

    private ChangesContent() {
    }

    public static boolean enabled() {
        return ModConfig.changes.enabled;
    }

    public static void preInit() {
        if (!enabled()) {
            return;
        }
        if (ModConfig.changes.blockSounds) {
            BlockSounds.preInit();
        }
        Fishing.init();
        MinecraftForge.EVENT_BUS.register(new Fishing());
        SmallChanges.preInit();
        MinecraftForge.EVENT_BUS.register(new SmallChanges());
        MinecraftForge.EVENT_BUS.register(new SmallFixes());
        MoreFixes.preInit();
        MinecraftForge.EVENT_BUS.register(new MoreFixes());
        MinecraftForge.EVENT_BUS.register(new VanillaAdvancements());
        spawnCosts = new SpawnCosts();
        MinecraftForge.EVENT_BUS.register(spawnCosts);
    }

    public static SpawnCosts spawnCosts;

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (!enabled()) {
            return;
        }
        // Always registered with the stream, so a dot in a world survives the setting being switched off (it then
        // turns back into vanilla's wire when anything next to it changes).
        RedstoneDot.dot = Content.block(event.getRegistry(), "redstone_dot", new RedstoneDot(), null);
        RedstoneDot.dot.setTranslationKey("redstoneDust");
        Content.multipart(RedstoneDot.dot);
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        MinecraftForge.EVENT_BUS.register(new RedstoneDot.Use());
        if (ModConfig.changes.blockSounds) {
            BlockSounds.init();
        }
        SmallChanges.init();
        SmallFixes.init();
        MoreFixes.init();
        VanillaAdvancements.monsterHunter();
        if (!ModConfig.changes.hoes) {
            return;
        }
        HoeTool.init();
        MinecraftForge.EVENT_BUS.register(new HoeTool());
        hoes = true;
    }

    public static boolean hoes() {
        return hoes;
    }
}
