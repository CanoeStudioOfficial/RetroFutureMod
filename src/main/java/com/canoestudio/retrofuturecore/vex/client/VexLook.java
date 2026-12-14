package com.canoestudio.retrofuturecore.vex.client;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import org.apache.logging.log4j.Level;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.client.TextureLayers;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.util.RetroFutureCheck;
import com.canoestudio.retrofuturecore.util.ModOwner;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderVex;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class VexLook {

    public static final String VERSION = "1.19.3";
    public static final String EMPTY_HANDS_POSE = "1.19.4";

    private static final List<String> FILES = Arrays.asList("assets/minecraft/textures/entity/illager/vex.png",
            "assets/minecraft/textures/entity/illager/vex_charging.png");
    private static final ResourceLocation[] TEXTURES = {new ResourceLocation("textures/entity/illager/vex.png"),
            new ResourceLocation("textures/entity/illager/vex_charging.png")};
    private static final Set<String> VANILLA_LAYERS = new HashSet<String>(Arrays.asList(
            "net.minecraft.client.renderer.entity.layers.LayerCustomHead",
            "net.minecraft.client.renderer.entity.layers.LayerElytra",
            "net.minecraft.client.renderer.entity.layers.LayerHeldItem"));

    private static ModernVexRender modern;
    @Nullable
    private static String foreign;
    private static volatile boolean withheld;
    private static volatile boolean served;
    private static boolean checked;
    private static int layerCount = -1;

    private VexLook() {
    }

    public static void preInit() {
        MinecraftForge.EVENT_BUS.register(new VexLook());
        TextureLayers.withhold(file -> withheld && FILES.contains(file));
        IResourceManager rm = Minecraft.getMinecraft().getResourceManager();
        if (rm instanceof IReloadableResourceManager) {
            ((IReloadableResourceManager) rm).registerReloadListener(VexLook::onReload);
        }
    }

    public static void loadComplete() {
        modern = new ModernVexRender(Minecraft.getMinecraft().getRenderManager());
        refresh("at load complete");
        if (foreign == null) {
            // Vanilla's renderer draws vexes, so the newer model can: a modern pack's 1.19.3+ vex is served as it is.
            com.canoestudio.retrofuturecore.client.modernpacks.ModernModels.claim("entity/illager/vex");
            com.canoestudio.retrofuturecore.client.modernpacks.ModernModels.claim("entity/illager/vex_charging");
        }
        onReload(Minecraft.getMinecraft().getResourceManager());
    }

    public static boolean active() {
        return modern != null && served && foreign == null;
    }

    private static void onReload(IResourceManager rm) {
        // The 1.14 layer has a vex too (1.14's, laid out as 1.12.2's): only the 1.19 layer's fit the newer model.
        boolean all = true;
        for (int i = 0; i < TEXTURES.length; i++) {
            // A modern resource pack's 1.19.3+ vex (client.modernpacks.ModernModels) fits the newer model too.
            String path = TEXTURES[i].getPath();
            if (com.canoestudio.retrofuturecore.client.modernpacks.ModernModels.servedLater(rm,
                    path.substring("textures/".length(), path.length() - ".png".length()))) {
                continue;
            }
            TextureLayers.Layer layer = TextureLayers.layerFor(FILES.get(i), Presentation.newest(LookArea.TEXTURES));
            boolean ok = layer != null && layer.since != null && layer.since.isAtLeast("1.19");
            try (IResource r = rm.getResource(TEXTURES[i])) {
                ok &= (RetroFutureCore.MOD_ID + ":modern").equals(r.getResourcePackName());
            } catch (Exception e) {
                ok = false;
            }
            all &= ok;
        }
        if (all != served || !checked) {
            checked = true;
            served = all;
            RetroFutureCore.LOGGER.info("Vex look: {} (textures look {}).", all ? "1.19.3's model" : "1.12.2's model",
                    Presentation.newest(LookArea.TEXTURES));
        }
    }

    private static void refresh(String when) {
        Render<?> current = Minecraft.getMinecraft().getRenderManager().entityRenderMap.get(EntityVex.class);
        apply(foreignReason(current), when);
    }

    private static synchronized void apply(@Nullable String why, String when) {
        boolean was = withheld;
        foreign = why;
        withheld = why != null;
        if (why != null) {
            RetroFutureCheck.log(Level.INFO, "vex-look", "vex look: the vex " + why + " (" + when
                    + "); RetroFutureCore leaves it 1.12.2's model and textures.");
        }
        if (was != withheld) {
            reload();
        }
    }

    private static void reload() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getTextureManager() == null) {
            return;
        }
        Map<ResourceLocation, ITextureObject> all;
        try {
            all = ObfuscationReflectionHelper.getPrivateValue(net.minecraft.client.renderer.texture.TextureManager.class,
                    mc.getTextureManager(), "field_110585_a");
        } catch (RuntimeException e) {
            return;
        }
        for (ResourceLocation rl : TEXTURES) {
            ITextureObject t = all.get(rl);
            if (t != null) {
                try {
                    t.loadTexture(mc.getResourceManager());
                } catch (Exception e) {
                    RetroFutureCore.LOGGER.warn("Vex look: could not read {} again", rl, e);
                }
            }
        }
        onReload(mc.getResourceManager());
    }

    @Nullable
    private static String foreignReason(@Nullable Render<?> current) {
        if (current == null) {
            return "has no renderer";
        }
        if (current.getClass() != RenderVex.class) {
            return "is drawn by " + current.getClass().getName() + " from " + ModOwner.ofClass(current.getClass());
        }
        List<LayerRenderer<?>> layers = layers(current);
        layerCount = layers == null ? 0 : layers.size();
        if (layers != null) {
            for (LayerRenderer<?> layer : layers) {
                String name = layer.getClass().getName();
                if (!VANILLA_LAYERS.contains(name)) {
                    return "has a render layer " + name + " from " + ModOwner.ofClassName(name) + " for 1.12.2's model";
                }
            }
        }
        return null;
    }

    @Nullable
    private static List<LayerRenderer<?>> layers(Render<?> render) {
        if (!(render instanceof RenderLivingBase)) {
            return null;
        }
        try {
            return ObfuscationReflectionHelper.getPrivateValue(RenderLivingBase.class, (RenderLivingBase<?>) render, "field_177097_h");
        } catch (RuntimeException e) {
            return null;
        }
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.getWorld().isRemote && modern != null) {
            refresh("on joining a world");
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRender(RenderLivingEvent.Pre<EntityLivingBase> event) {
        EntityLivingBase entity = event.getEntity();
        if (modern == null || entity.getClass() != EntityVex.class || event.getRenderer().getClass() != RenderVex.class) {
            return;
        }
        List<LayerRenderer<?>> layers = layers(event.getRenderer());
        if ((layers == null ? 0 : layers.size()) != layerCount) {
            // A layer added after load complete: another mod's hands the vex back to vanilla's model.
            apply(foreignReason(event.getRenderer()), "on drawing one");
        }
        if (!active()) {
            return;
        }
        modern.model().emptyHandsPose = Presentation.isAtLeast(LookArea.TEXTURES, EMPTY_HANDS_POSE);
        modern.setRenderOutlines(outlines(event.getRenderer()));
        event.setCanceled(true);
        modern.doRender((EntityVex) entity, event.getX(), event.getY(), event.getZ(), entity.rotationYaw,
                event.getPartialRenderTick());
    }

    private static boolean outlines(Render<?> renderer) {
        try {
            Boolean on = ObfuscationReflectionHelper.getPrivateValue(Render.class, renderer, "field_188301_f");
            return on != null && on;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static Set<String> withheldFiles() {
        return withheld ? new HashSet<String>(FILES) : Collections.<String>emptySet();
    }
}
