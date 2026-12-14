package com.canoestudio.retrofutureupdateaquatic.water.client;

import com.canoestudio.retrofuturecore.presentation.client.FogPipeline;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.water.FloatingItems;
import com.canoestudio.retrofutureupdateaquatic.water.GradualAir;
import com.canoestudio.retrofutureupdateaquatic.water.ShallowWater;
import com.canoestudio.retrofutureupdateaquatic.water.WaterColors;
import com.canoestudio.retrofutureupdateaquatic.water.WaterContent;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Biomes;
import net.minecraft.init.MobEffects;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID, value = Side.CLIENT)
public final class WaterClient {

    private static int counterInWater;
    private static boolean wasEyesInWater;
    private static EntityPlayerSP tracked;
    private static int jumpCooldown;

    private static int lastWaterFogColor = -1;
    private static int waterFogColor = -1;
    private static long waterFogUpdateTime = -1L;

    private static String[] drawnOverrides = ModConfig.water.colorOverrides.clone();

    private WaterClient() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onConfigChanged(net.minecraftforge.fml.client.event.ConfigChangedEvent.OnConfigChangedEvent event) {
        if (!RetroFutureUpdateAquatic.MOD_ID.equals(event.getModID())
                || java.util.Arrays.equals(drawnOverrides, ModConfig.water.colorOverrides)) {
            return;
        }
        drawnOverrides = ModConfig.water.colorOverrides.clone();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world != null && WaterColors.active()) {
            mc.renderGlobal.loadRenderers();
        }
    }

    // ---------------------------------------------------------------------------------- switches

    private static boolean fogOn() {
        return WaterContent.enabled() && WaterContent.config().underwaterFog;
    }

    static boolean ambienceOn() {
        return WaterContent.enabled() && WaterContent.config().ambience;
    }

    private static boolean airOn() {
        return WaterContent.enabled() && WaterContent.config().gradualAir;
    }

    static boolean eyesInWater(Entity entity) {
        return entity.isInsideOfMaterial(Material.WATER);
    }

    // ---------------------------------------------------------------------------------- texture

    @SubscribeEvent
    public static void models(ModelRegistryEvent event) {
        if (!WaterColors.active()) {
            return;
        }
        WaterTexturePack pack = new WaterTexturePack();
        try {
            if (!pack.complete()) {
                throw new IllegalStateException("water textures missing from the jar");
            }
            Minecraft mc = Minecraft.getMinecraft();
            // Kept for every later reload (F3+T, a resource pack change), which rebuilds from this list...
            // The two-name overload is (MCP name, SRG name) and uses one by environment: SRG first failed in every game.
            List<IResourcePack> defaults = ReflectionHelper.getPrivateValue(Minecraft.class, mc, "defaultResourcePacks", "field_110449_ao");
            defaults.add(pack);
            // ...and added to the live manager now, since the first reload has already happened.
            IReloadableResourceManager manager = (IReloadableResourceManager) mc.getResourceManager();
            if (manager instanceof SimpleReloadableResourceManager) {
                ((SimpleReloadableResourceManager) manager).reloadResourcePack(pack);
            }
            waterTextureInPlace = true;
            FluidRegistry.WATER.setColor(FLUID_COLOR);
        } catch (RuntimeException e) {
            RetroFutureUpdateAquatic.LOGGER.error("Could not put 1.13's water texture in place; keeping 1.12.2's water and colors", e);
            WaterColors.textureMissing();
        }
    }

    private static final int FLUID_COLOR = 0xFF000000 | WaterColors.DEFAULT_WATER;

    private static boolean waterTextureInPlace;

    @SubscribeEvent
    public static void fluidColorWhileBaking(TextureStitchEvent.Pre event) {
        if (waterTextureInPlace && event.getMap() == Minecraft.getMinecraft().getTextureMapBlocks()) {
            FluidRegistry.WATER.setColor(0xFFFFFFFF);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fluidColorAfterBaking(ModelBakeEvent event) {
        if (waterTextureInPlace) {
            FluidRegistry.WATER.setColor(FLUID_COLOR);
        }
    }

    @SubscribeEvent
    public static void cauldronWater(ModelBakeEvent event) {
        if (!waterTextureInPlace) {
            return;
        }
        for (int level = 1; level <= 3; level++) {
            net.minecraft.client.renderer.block.model.ModelResourceLocation key =
                    new net.minecraft.client.renderer.block.model.ModelResourceLocation("minecraft:cauldron", "level=" + level);
            net.minecraft.client.renderer.block.model.IBakedModel model = event.getModelRegistry().getObject(key);
            if (model != null) {
                event.getModelRegistry().putObject(key, new TintedCauldron(model));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) // after Fluidlogged API puts its models in (at LOW)
    public static void flatFluids(ModelBakeEvent event) {
        for (net.minecraft.client.renderer.block.model.ModelResourceLocation key : new java.util.ArrayList<>(event.getModelRegistry().getKeys())) {
            net.minecraft.client.renderer.block.model.IBakedModel model = event.getModelRegistry().getObject(key);
            if (model != null && FLUIDLOGGED_MODEL.equals(model.getClass().getName()) && vanillaFluid(model)) {
                event.getModelRegistry().putObject(key, new FlatFluid(model));
            }
        }
    }

    private static boolean vanillaFluid(net.minecraft.client.renderer.block.model.IBakedModel model) {
        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = model.getParticleTexture();
        String name = sprite == null ? "" : sprite.getIconName();
        return name.startsWith("minecraft:blocks/water_") || name.startsWith("minecraft:blocks/lava_");
    }

    static final String FLUIDLOGGED_MODEL = "git.jbredwards.fluidlogged_api.mod.client.model.BakedModelFluid";

    public static final class FlatFluid extends net.minecraftforge.client.model.BakedModelWrapper<net.minecraft.client.renderer.block.model.IBakedModel> {

        FlatFluid(net.minecraft.client.renderer.block.model.IBakedModel model) {
            super(model);
        }

        public net.minecraft.client.renderer.block.model.IBakedModel wrapped() {
            return this.originalModel;
        }

        @Override
        public boolean isAmbientOcclusion() {
            return false;
        }

        @Override
        public boolean isAmbientOcclusion(net.minecraft.block.state.IBlockState state) {
            return false;
        }
    }

    @SubscribeEvent
    public static void cauldronColors(net.minecraftforge.client.event.ColorHandlerEvent.Block event) {
        event.getBlockColors().registerBlockColorHandler((state, world, pos, tint) -> {
            if (tint != 0 || !waterTextureInPlace) {
                return -1;
            }
            return world != null && pos != null ? net.minecraft.world.biome.BiomeColorHelper.getWaterColorAtPos(world, pos)
                    : WaterColors.DEFAULT_WATER;
        }, net.minecraft.init.Blocks.CAULDRON);
    }

    static final class TintedCauldron extends net.minecraftforge.client.model.BakedModelWrapper<net.minecraft.client.renderer.block.model.IBakedModel> {

        private final java.util.Map<net.minecraft.util.EnumFacing, List<net.minecraft.client.renderer.block.model.BakedQuad>> sided =
                new java.util.EnumMap<>(net.minecraft.util.EnumFacing.class);
        private List<net.minecraft.client.renderer.block.model.BakedQuad> general;

        TintedCauldron(net.minecraft.client.renderer.block.model.IBakedModel model) {
            super(model);
        }

        @Override
        public List<net.minecraft.client.renderer.block.model.BakedQuad> getQuads(@javax.annotation.Nullable net.minecraft.block.state.IBlockState state,
                                                                                @javax.annotation.Nullable net.minecraft.util.EnumFacing side, long rand) {
            // The cauldron's model doesn't depend on the state or the position, so each side is tinted once.
            List<net.minecraft.client.renderer.block.model.BakedQuad> cached = side == null ? this.general : this.sided.get(side);
            if (cached == null) {
                cached = new java.util.ArrayList<>();
                for (net.minecraft.client.renderer.block.model.BakedQuad q : this.originalModel.getQuads(state, side, rand)) {
                    boolean water = !q.hasTintIndex() && q.getSprite() != null && "minecraft:blocks/water_still".equals(q.getSprite().getIconName());
                    cached.add(water ? new net.minecraft.client.renderer.block.model.BakedQuad(q.getVertexData(), 0, q.getFace(), q.getSprite(),
                            q.shouldApplyDiffuseLighting(), q.getFormat()) : q);
                }
                if (side == null) {
                    this.general = cached;
                } else {
                    this.sided.put(side, cached);
                }
            }
            return cached;
        }
    }

    // ---------------------------------------------------------------------------------- ticks

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerSP)) {
            return;
        }
        EntityPlayerSP player = (EntityPlayerSP) event.player;
        if (player != Minecraft.getMinecraft().player) {
            return;
        }
        if (player != tracked) {
            tracked = player;
            counterInWater = 0;
            wasEyesInWater = false;
            jumpCooldown = 0;
        }
        boolean eyes = eyesInWater(player);
        if (eyes) {
            counterInWater = MathHelper.clamp(counterInWater + (player.isSpectator() ? 10 : 1), 0, 600);
        } else if (counterInWater > 0) {
            counterInWater = MathHelper.clamp(counterInWater - 10, 0, 600);
        }

        boolean heard = eyes && !player.isSpectator();
        if (ambienceOn()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (heard && !wasEyesInWater) {
                player.world.playSound(player.posX, player.posY, player.posZ, WaterContent.UNDERWATER_ENTER, SoundCategory.AMBIENT, 1.0F, 1.0F, false);
                mc.getSoundHandler().playSound(new UnderwaterSound.Loop(player));
            } else if (!heard && wasEyesInWater) {
                player.world.playSound(player.posX, player.posY, player.posZ, WaterContent.UNDERWATER_EXIT, SoundCategory.AMBIENT, 1.0F, 1.0F, false);
            }
            if (heard) {
                float f = player.world.rand.nextFloat();
                SoundEvent addition = f < 1.0E-4F ? WaterContent.UNDERWATER_ADDITIONS_ULTRA_RARE
                        : f < 0.001F ? WaterContent.UNDERWATER_ADDITIONS_RARE
                        : f < 0.01F ? WaterContent.UNDERWATER_ADDITIONS : null;
                if (addition != null) {
                    mc.getSoundHandler().playSound(new UnderwaterSound.Addition(player, addition));
                }
            }
        }
        wasEyesInWater = heard;
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.END && mc.world != null && !mc.isGamePaused() && FloatingItems.on()) {
            FloatingItems.applyAll(mc.world);
        }
    }

    @SubscribeEvent
    public static void input(InputUpdateEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player != Minecraft.getMinecraft().player || !ShallowWater.on()) {
            return;
        }
        if (jumpCooldown > 0) {
            jumpCooldown--;
        }
        if (!event.getMovementInput().jump) {
            jumpCooldown = 0;
            return;
        }
        if (jumpCooldown == 0 && ShallowWater.canJumpNormally(player)) {
            player.jump();
            player.motionY -= ShallowWater.SWIM_UP;
            jumpCooldown = ShallowWater.JUMP_TICKS;
        }
    }

    // ---------------------------------------------------------------------------------- fog

    private static float waterBrightness(Entity entity) {
        if (entity != tracked || !eyesInWater(entity)) {
            return 0.0F;
        }
        if (counterInWater >= 600) {
            return 1.0F;
        }
        float a = MathHelper.clamp(counterInWater / 100.0F, 0.0F, 1.0F);
        float b = counterInWater < 100 ? 0.0F : MathHelper.clamp((counterInWater - 100.0F) / 500.0F, 0.0F, 1.0F);
        return a * 0.6F + b * 0.39999998F;
    }

    private static boolean blind(Entity entity) {
        return entity instanceof EntityLivingBase && ((EntityLivingBase) entity).isPotionActive(MobEffects.BLINDNESS);
    }

    public static void fogColor(FogPipeline.Colors event) {
        if (!fogOn()) {
            return;
        }
        if (event.state.getMaterial() != Material.WATER) {
            waterFogUpdateTime = -1L;
            return;
        }
        Entity entity = event.entity;
        World world = entity.world;
        float partialTicks = (float) event.partialTicks;
        Vec3d eye = ActiveRenderInfo.projectViewFromEntity(entity, partialTicks);

        // The biome's water fog color, blending from the last one over 5 seconds.
        long now = Minecraft.getSystemTime();
        int target = WaterColors.fog(world.getBiome(new BlockPos(eye)));
        if (waterFogUpdateTime < 0L) {
            lastWaterFogColor = target;
            waterFogColor = target;
            waterFogUpdateTime = now;
        }
        float t = MathHelper.clamp((now - waterFogUpdateTime) / 5000.0F, 0.0F, 1.0F);
        float r = lerp(t, waterFogColor >> 16 & 255, lastWaterFogColor >> 16 & 255);
        float g = lerp(t, waterFogColor >> 8 & 255, lastWaterFogColor >> 8 & 255);
        float b = lerp(t, waterFogColor & 255, lastWaterFogColor & 255);
        if (lastWaterFogColor != target) {
            lastWaterFogColor = target;
            waterFogColor = MathHelper.floor(r) << 16 | MathHelper.floor(g) << 8 | MathHelper.floor(b);
            waterFogUpdateTime = now;
        }
        r /= 255.0F;
        g /= 255.0F;
        b /= 255.0F;

        // Darker deeper down: below y=32 in the overworld, as all of vanilla's fog.
        // Darker deeper down, relative to the bottom of this world: an extended world reaches down to y -64, so
        // using the bare eye height would fade the fog to black as soon as the head is below y 0.
        double dark = (eye.y - WorldHeights.minY(world)) * world.provider.getVoidFogYFactor();
        if (blind(entity)) {
            int duration = ((EntityLivingBase) entity).getActivePotionEffect(MobEffects.BLINDNESS).getDuration();
            dark = duration < 20 ? dark * (1.0F - duration / 20.0F) : 0.0D;
        }
        if (dark < 1.0D) {
            dark = Math.max(dark, 0.0D);
            dark *= dark;
            r *= dark;
            g *= dark;
            b *= dark;
        }

        // Clearer the longer the head is under.
        float bright = waterBrightness(entity);
        if (bright > 0.0F) {
            float scale = Math.min(1.0F / r, Math.min(1.0F / g, 1.0F / b));
            if (Float.isInfinite(scale)) {
                scale = Math.nextAfter(scale, 0.0D);
            }
            r = r * (1.0F - bright) + r * scale * bright;
            g = g * (1.0F - bright) + g * scale * bright;
            b = b * (1.0F - bright) + b * scale * bright;
        }

        if (Minecraft.getMinecraft().gameSettings.anaglyph) {
            float ar = (r * 30.0F + g * 59.0F + b * 11.0F) / 100.0F;
            float ag = (r * 30.0F + g * 70.0F) / 100.0F;
            float ab = (r * 30.0F + b * 70.0F) / 100.0F;
            r = ar;
            g = ag;
            b = ab;
        }
        event.red = r;
        event.green = g;
        event.blue = b;
    }

    private static float lerp(float t, float from, float to) {
        return from + t * (to - from);
    }

    public static void fogDensity(FogPipeline.Density event) {
        if (!fogOn() || event.state.getMaterial() != Material.WATER) {
            return;
        }
        Entity entity = event.entity;
        if (blind(entity)) {
            return; // vanilla's blindness fog wins, as in 1.14.4
        }
        // Core's pipeline cancels the event once a step sets a density, which skips vanilla's fog setup, mode included.
        GlStateManager.setFog(GlStateManager.FogMode.EXP2);
        float density;
        if (entity instanceof EntityPlayerSP) {
            float bright = waterBrightness(entity);
            density = 0.05F - bright * bright * 0.03F;
            Biome biome = entity.world.getBiome(new BlockPos(entity));
            if (biome == Biomes.SWAMPLAND || biome == Biomes.MUTATED_SWAMPLAND) {
                density += 0.005F;
            }
        } else {
            density = entity instanceof EntityLivingBase ? 0.05F : 0.1F;
        }
        event.set(density);
    }

    // ---------------------------------------------------------------------------------- air bar

    @SubscribeEvent
    public static void airBar(RenderGameOverlayEvent.Post event) {
        // RetroFutureCore draws the whole bar, refill included, while it shows 1.21.2's bubbles: no second row over it.
        if (event.getType() != RenderGameOverlayEvent.ElementType.AIR || !airOn()
                || com.canoestudio.retrofuturecore.hud.HudCompat.coreDrawsAir()
                || !com.canoestudio.retrofuturecore.CoreConfig.lookAndFeel.airAfterSurfacing) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (!(mc.getRenderViewEntity() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) mc.getRenderViewEntity();
        int air = player.getAir();
        if (player.isInsideOfMaterial(Material.WATER) || air >= GradualAir.MAX_AIR) {
            return; // vanilla drew it, or there is nothing to draw
        }
        mc.getTextureManager().bindTexture(Gui.ICONS);
        GlStateManager.enableBlend();
        int left = event.getResolution().getScaledWidth() / 2 + 91;
        int top = event.getResolution().getScaledHeight() - GuiIngameForge.right_height;
        int full = MathHelper.ceil((air - 2) * 10.0D / 300.0D);
        int partial = MathHelper.ceil(air * 10.0D / 300.0D) - full;
        for (int i = 0; i < full + partial; ++i) {
            mc.ingameGUI.drawTexturedModalRect(left - i * 8 - 9, top, i < full ? 16 : 25, 18, 9, 9);
        }
        GuiIngameForge.right_height += 10;
        GlStateManager.disableBlend();
    }
}
