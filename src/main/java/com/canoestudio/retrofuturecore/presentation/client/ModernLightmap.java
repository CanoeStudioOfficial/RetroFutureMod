package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.asm.Asm;
import com.canoestudio.retrofuturecore.presentation.Darkness;
import com.canoestudio.retrofuturecore.presentation.LightmapColors;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.init.MobEffects;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldProviderEnd;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@SideOnly(Side.CLIENT)
public final class ModernLightmap {

    public static int frames;

    private static final LightmapColors.Inputs INPUTS = new LightmapColors.Inputs();

    private static Field updateNeeded;
    private static Field torchFlickerX;
    private static Field bossColor;
    private static Field bossColorPrev;
    private static Field colors;
    private static Field texture;
    private static boolean fieldsFailed;

    private static Boolean optifine;
    private static Field shaderPackLoaded;
    private static Method customColorsOn;
    private static Field lightMapPacks;
    private static Field lightmapMinDimension;
    private static String steppedAside;

    private static Boolean wildDarkness;
    private static Method darknessFactor;
    private static Method darknessScale;

    private ModernLightmap() {
    }

    public static boolean update(EntityRenderer renderer, float partialTicks) {
        if (!VanillaRevisions.modernLightmap()) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient world = mc.world;
        EntityPlayerSP player = mc.player;
        if (world == null || player == null || fieldsFailed || !fields()) {
            return false;
        }
        try {
            if (!updateNeeded.getBoolean(renderer) || stepAside(world)) {
                return false;
            }
            mc.profiler.startSection("lightTex");
            fill(mc, world, player, partialTicks, torchFlickerX.getFloat(renderer), bossColor.getFloat(renderer),
                    bossColorPrev.getFloat(renderer), (int[]) colors.get(renderer));
            ((DynamicTexture) texture.get(renderer)).updateDynamicTexture();
            updateNeeded.setBoolean(renderer, false);
            mc.profiler.endSection();
            frames++;
            return true;
        } catch (Exception e) {
            fieldsFailed = true;
            RetroFutureCore.LOGGER.warn("26.1's lightmap: {}; 1.12.2's lightmap kept.", e.toString());
            return false;
        }
    }

    public static final class Events {
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void beforeFrame(TickEvent.RenderTickEvent event) {
            if (event.phase != TickEvent.Phase.START || !"applied".equals(Asm.state("P65"))) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world != null && mc.player != null && mc.entityRenderer != null && darkness(event.renderTickTime) > 0.0F) {
                update(mc.entityRenderer, event.renderTickTime);
            }
        }
    }

    private static void fill(Minecraft mc, WorldClient world, EntityPlayerSP player, float partialTicks, float flicker,
                             float boss, float bossPrev, int[] out) {
        LightmapColors.Inputs in = INPUTS;
        final WorldProvider provider = world.provider;
        if (provider.isNether()) {
            LightmapColors.nether(in);
        } else if (provider instanceof WorldProviderEnd || provider.getDimensionType() == DimensionType.THE_END) {
            LightmapColors.end(in);
        } else if (provider.hasSkyLight()) {
            float dayTime = LightmapColors.dayTimeOfCelestialAngle(world.getCelestialAngle(partialTicks));
            LightmapColors.overworld(in, dayTime, world.getRainStrength(partialTicks), world.getThunderStrength(partialTicks),
                    world.getLastLightningBolt() > 0);
        } else {
            LightmapColors.overworld(in, 6000.0F, 0.0F, 0.0F, false);
            in.skyFactor = 0.0F;
        }
        in.blockFactor = flicker * 0.1F + 1.4F;
        in.bossDarkening = boss > 0.0F ? bossPrev + (boss - bossPrev) * partialTicks : 0.0F;
        in.nightVision = player.isPotionActive(MobEffects.NIGHT_VISION) ? nightVision(player, partialTicks) : 0.0F;
        float gamma = mc.gameSettings.gammaSetting;
        float darkness = darkness(partialTicks);
        if (darkness > 0.0F) {
            // 26.3: the effect's blend times Darkness Pulsing lowers the brightness; the pulse, times it again.
            float scale = darknessScale();
            float modifier = darkness * scale;
            gamma = Math.max(0.0F, gamma - modifier);
            in.darknessScale = Math.max(0.0F, MathHelper.cos((player.ticksExisted - partialTicks) * (float) Math.PI * 0.025F)
                    * 0.45F * modifier) * scale;
        } else {
            in.darknessScale = 0.0F;
        }
        in.brightness = gamma;
        final float sun = world.getSunBrightness(1.0F);
        LightmapColors.compute(in, (sky, block, rgb) -> provider.getLightmapColors(partialTicks, sun, sky, block, rgb), out);
    }

    private static float nightVision(EntityPlayerSP player, float partialTicks) {
        int i = player.getActivePotionEffect(MobEffects.NIGHT_VISION).getDuration();
        return i > 200 ? 1.0F : 0.7F + MathHelper.sin((i - partialTicks) * (float) Math.PI * 0.2F) * 0.3F;
    }

    private static boolean fields() {
        if (updateNeeded != null) {
            return true;
        }
        try {
            updateNeeded = ReflectionHelper.findField(EntityRenderer.class, "lightmapUpdateNeeded", "field_78536_aa");
            torchFlickerX = ReflectionHelper.findField(EntityRenderer.class, "torchFlickerX", "field_78514_e");
            bossColor = ReflectionHelper.findField(EntityRenderer.class, "bossColorModifier", "field_82831_U");
            bossColorPrev = ReflectionHelper.findField(EntityRenderer.class, "bossColorModifierPrev", "field_82832_V");
            colors = ReflectionHelper.findField(EntityRenderer.class, "lightmapColors", "field_78504_Q");
            texture = ReflectionHelper.findField(EntityRenderer.class, "lightmapTexture", "field_78513_d");
            return true;
        } catch (Exception e) {
            updateNeeded = null;
            fieldsFailed = true;
            RetroFutureCore.LOGGER.warn("26.1's lightmap: EntityRenderer's lightmap fields not found ({}); 1.12.2's lightmap kept.", e.toString());
            return false;
        }
    }

    // ---- OptiFine ----

    private static boolean stepAside(WorldClient world) {
        String why = optifineReason(world);
        if (why != null && !why.equals(steppedAside)) {
            RetroFutureCore.LOGGER.info("26.1's lightmap steps aside: {}; 1.12.2's lightmap (OptiFine's) is drawn.", why);
        }
        steppedAside = why;
        return why != null;
    }

    private static String optifineReason(WorldClient world) {
        if (optifine == null) {
            try {
                shaderPackLoaded = Class.forName("net.optifine.shaders.Shaders").getField("shaderPackLoaded");
                optifine = Boolean.TRUE;
            } catch (Throwable t) {
                optifine = Boolean.FALSE;
            }
            if (optifine) {
                try {
                    customColorsOn = Class.forName("Config").getMethod("isCustomColors");
                    Class<?> cc = Class.forName("net.optifine.CustomColors");
                    lightMapPacks = cc.getDeclaredField("lightMapPacks");
                    lightMapPacks.setAccessible(true);
                    lightmapMinDimension = cc.getDeclaredField("lightmapMinDimensionId");
                    lightmapMinDimension.setAccessible(true);
                } catch (Throwable t) {
                    customColorsOn = null;
                    RetroFutureCore.LOGGER.info("26.1's lightmap: OptiFine's Custom Colors not found ({}); its lightmaps are not checked.", t.toString());
                }
            }
        }
        if (!optifine) {
            return null;
        }
        try {
            if (shaderPackLoaded.getBoolean(null)) {
                return "an OptiFine shader pack is loaded";
            }
            if (customColorsOn != null && (Boolean) customColorsOn.invoke(null)) {
                Object[] packs = (Object[]) lightMapPacks.get(null);
                int index = world.provider.getDimension() - lightmapMinDimension.getInt(null);
                if (packs != null && index >= 0 && index < packs.length && packs[index] != null) {
                    return "OptiFine's Custom Colors has a lightmap for dimension " + world.provider.getDimension();
                }
            }
        } catch (Throwable t) {
            return "OptiFine could not be read (" + t + ")";
        }
        return null;
    }

    // ---- Wild Update's Darkness ----

    static float darkness(float partialTicks) {
        Darkness.Source source = Darkness.source();
        if (source != null) {
            try {
                return MathHelper.clamp(source.factor(partialTicks), 0.0F, 1.0F);
            } catch (Throwable t) {
                Darkness.register(null);
                RetroFutureCore.LOGGER.warn("26.1's lightmap: the Darkness source failed ({}); the light ignores it.", t.toString());
                return 0.0F;
            }
        }
        if (wildDarkness == null) {
            try {
                darknessFactor = Class.forName("com.canoestudio.retrofuturethewildupdate.warden.client.DarknessClient")
                        .getMethod("factor", float.class);
                darknessScale = Class.forName("com.canoestudio.retrofuturethewildupdate.lookfeel.LookAndFeel").getMethod("darknessScale");
                wildDarkness = Boolean.TRUE;
            } catch (Throwable t) {
                wildDarkness = Boolean.FALSE;
            }
        }
        if (!wildDarkness) {
            return 0.0F;
        }
        try {
            return (Float) darknessFactor.invoke(null, partialTicks);
        } catch (Throwable t) {
            wildDarkness = Boolean.FALSE;
            RetroFutureCore.LOGGER.warn("26.1's lightmap: Wild Update's Darkness could not be read ({}); the light ignores it.", t.toString());
            return 0.0F;
        }
    }

    private static float darknessScale() {
        Darkness.Source source = Darkness.source();
        if (source != null) {
            try {
                return MathHelper.clamp(source.scale(), 0.0F, 1.0F);
            } catch (Throwable t) {
                return 1.0F;
            }
        }
        try {
            return MathHelper.clamp((Float) darknessScale.invoke(null), 0.0F, 1.0F);
        } catch (Throwable t) {
            return 1.0F;
        }
    }
}
