package com.canoestudio.retrofuturecore.render.client;

import com.canoestudio.retrofuturecore.CoreConfig;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ChunkRebuildHooks {

    private static final double NEVER = -1.0D;

    private ChunkRebuildHooks() {
    }

    public static double nearbyDistanceSq(double vanilla) {
        return mode() == CoreConfig.BlockUpdates.NEARBY ? vanilla : NEVER;
    }

    public static boolean needsImmediateUpdate(boolean playerChanged) {
        return playerChanged && mode() != CoreConfig.BlockUpdates.NONE;
    }

    public static CoreConfig.BlockUpdates mode() {
        com.canoestudio.retrofuturecore.presentation.option.CycleOption option = com.canoestudio.retrofuturecore.presentation.Presentation.PRIORITIZE_CHUNK_UPDATES;
        if (option.isShown()) {
            return fromOption(option.get());
        }
        return CoreConfig.rendering.blockUpdates;
    }

    static CoreConfig.BlockUpdates fromOption(String name) {
        return CoreConfig.BlockUpdates.valueOf(name.toUpperCase(java.util.Locale.ROOT));
    }

    static String toOption(CoreConfig.BlockUpdates mode) {
        return mode.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static void initOption() {
        com.canoestudio.retrofuturecore.presentation.option.CycleOption option = com.canoestudio.retrofuturecore.presentation.Presentation.PRIORITIZE_CHUNK_UPDATES;
        if (com.canoestudio.retrofuturecore.presentation.option.OptionStore.get(option.id()) == null) {
            option.set(toOption(CoreConfig.rendering.blockUpdates));
        }
        option.onChange(name -> {
            CoreConfig.BlockUpdates mode = fromOption(name);
            if (CoreConfig.rendering.blockUpdates != mode) {
                CoreConfig.rendering.blockUpdates = mode;
                net.minecraftforge.common.config.ConfigManager.sync(com.canoestudio.retrofuturecore.RetroFutureCore.MOD_ID,
                        net.minecraftforge.common.config.Config.Type.INSTANCE);
            }
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ConfigFollower());
    }

    public static final class ConfigFollower {
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOW)
        public void onConfigChanged(net.minecraftforge.fml.client.event.ConfigChangedEvent.OnConfigChangedEvent event) {
            if (com.canoestudio.retrofuturecore.RetroFutureCore.MOD_ID.equals(event.getModID())) {
                String want = toOption(CoreConfig.rendering.blockUpdates);
                if (!want.equals(com.canoestudio.retrofuturecore.presentation.Presentation.PRIORITIZE_CHUNK_UPDATES.get())) {
                    com.canoestudio.retrofuturecore.presentation.Presentation.PRIORITIZE_CHUNK_UPDATES.set(want);
                }
            }
        }
    }
}
