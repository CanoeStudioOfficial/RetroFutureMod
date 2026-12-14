package com.canoestudio.retrofuturecore.client;

import java.util.List;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultResourcePack;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ModernTextures {

    private static LayeredPack modern;
    private static BuiltInPack classic;
    private static boolean active;

    private ModernTextures() {
    }

    public static void install() {
        // ConfigManager has already synced in the normal course of construction, but whether that runs
        // before or after this mod's construction handler is up to Guava's event bus, so make sure.
        ConfigManager.sync(RetroFutureCore.MOD_ID, Config.Type.INSTANCE);
        modern = new LayeredPack();
        classic = new BuiltInPack("classic");
        active = wanted();
        apply(active);
        // Above every mod's own pack: their textures drawn on 1.12.2's netherrack, on the modern one (Core 1.7.0).
        ModdedBaseTextures.install(defaultPacks());
        MinecraftForge.EVENT_BUS.register(new ModernTextures.Listener());
        MinecraftForge.EVENT_BUS.register(new TexturesPackEntry.Events());
        RetroFutureCore.LOGGER.info("Texture Update: {} ({} texture layers, {} classic textures).",
                active ? "modern textures" : "1.12.2 textures", TextureLayers.all().size(), classic.size());
    }

    public static void afterLoading(Minecraft mc) {
        if (modern == null) {
            return;
        }
        int reloaded = 0;
        java.util.List<TextureLayers.Layer> layers = modern.active();
        RetroFutureCore.LOGGER.info("Texture Update: layers {} for {}{}", layers, com.canoestudio.retrofuturecore.presentation.Presentation.newest(),
                active ? "" : " (off: 1.12.2 textures)");
        if (!active) {
            return;
        }
        for (TextureLayers.Layer layer : layers) {
            if (layer.since == null) {
                continue;
            }
            for (String file : layer.files()) {
                int slash = file.indexOf('/', 7);
                if (!file.endsWith(".png") || slash < 0) {
                    continue;
                }
                ResourceLocation rl = new ResourceLocation(file.substring(7, slash), file.substring(slash + 1));
                net.minecraft.client.renderer.texture.ITextureObject tex = mc.getTextureManager().getTexture(rl);
                if (tex instanceof net.minecraft.client.renderer.texture.SimpleTexture) {
                    try {
                        ((net.minecraft.client.renderer.texture.SimpleTexture) tex).loadTexture(mc.getResourceManager());
                        reloaded++;
                    } catch (java.io.IOException e) {
                        RetroFutureCore.LOGGER.warn("Texture Update: could not reload {}", rl, e);
                    }
                }
            }
        }
        if (reloaded > 0) {
            RetroFutureCore.LOGGER.info("Texture Update: read {} texture(s) again from a later layer", reloaded);
        }
    }

    public static java.util.List<TextureLayers.Layer> activeLayers() {
        return modern == null ? java.util.Collections.<TextureLayers.Layer>emptyList() : modern.active();
    }

    private static List<IResourcePack> defaultPacks() {
        return ObfuscationReflectionHelper.getPrivateValue(Minecraft.class, Minecraft.getMinecraft(),
                "field_110449_ao");
    }

    private static void apply(boolean useModern) {
        List<IResourcePack> packs = defaultPacks();
        packs.remove(modern);
        packs.remove(classic);
        if (useModern) {
            int at = 0;
            for (int i = 0; i < packs.size(); i++) {
                if (packs.get(i) instanceof DefaultResourcePack) {
                    at = i + 1;
                    break;
                }
            }
            packs.add(at, modern);
        } else {
            // Above every mod whose own textures it puts back, and nothing more: anything a mod
            // loaded later chose to override stays overridden.
            int at = -1;
            for (String domain : classic.getResourceDomains()) {
                IResourcePack owner = FMLClientHandler.instance().getResourcePackFor(domain);
                if (owner != null) {
                    at = Math.max(at, packs.indexOf(owner));
                }
            }
            packs.add(at < 0 ? packs.size() : at + 1, classic);
        }
    }

    public static final class Listener {

        // Post, not On: the config's own handler copies the screen's values into the fields on the
        // On event, and the order two handlers of one event run in is not defined.
        @SubscribeEvent
        public void onConfigChanged(ConfigChangedEvent.PostConfigChangedEvent event) {
            if (!RetroFutureCore.MOD_ID.equals(event.getModID()) || wanted() == active) {
                return;
            }
            active = wanted();
            apply(active);
            // The resources are read again by the Look & Feel listener (presentation.client.LookFeelClient), once for
            // every look change at a time.
        }
    }

    public static boolean isActive() {
        return modern != null && active;
    }

    static boolean wanted() {
        return CoreConfig.textures.modernTextures && CoreConfig.lookAndFeel.newerLook;
    }

    public static void sync() {
        if (modern != null && wanted() != active) {
            active = wanted();
            apply(active);
        }
    }
}
