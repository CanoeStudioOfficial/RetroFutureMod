package com.canoestudio.retrofutureupdateaquatic.water.client;

import com.canoestudio.retrofuturecore.util.ModIds;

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

/**
 * The water stream's client side. FML registers this class on the client only; nothing a server runs
 * names it.
 *
 * <ul>
 *   <li><b>Texture</b>: 1.13's gray water texture in place of 1.12.2's blue one ({@link WaterTexturePack}),
 *       put in before the block atlas is first stitched, while biome colors are on. Forge's water fluid
 *       gets 1.13's default blue as its color, so tanks and pipes that draw it with the fluid's color are
 *       not gray - except while the block models bake ({@link #fluidColorWhileBaking}).</li>
 *   <li><b>Fog</b>, 1.14.4's {@code FogRenderer}: under water the fog is exponential-squared (density 0.05,
 *       clearing to 0.02 over 30 seconds under water, 0.005 thicker in swamps), colored by the biome's water
 *       fog color (blending over 5 seconds as the biome changes), darker below y=32 as all fog is, and
 *       brightened the longer the head stays under. Respiration and Water Breathing no longer clear it.</li>
 *   <li><b>Ambience</b>, 1.14.4's {@code UnderwaterAmbientSoundHandler}: sounds on going under and coming
 *       up, the loop, and a 1% chance a tick of an addition (1 in 10 of those rare, 1 in 100 ultra rare).</li>
 *   <li><b>Air bar</b> while air refills above water ({@link GradualAir}): 1.13 shows the bubbles whenever
 *       air is not full, where 1.12.2 shows them only under water.</li>
 *   <li><b>Floating items</b> on the client's own copies ({@link FloatingItems}).</li>
 *   <li><b>Shallow-water jump</b> ({@link ShallowWater}), where 1.12.2 moves the player.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID, value = Side.CLIENT)
public final class WaterClient {

    /** 1.14.4's {@code counterInWater}: ticks under water, 0 to 600. */
    private static int counterInWater;
    private static boolean wasEyesInWater;
    private static EntityPlayerSP tracked;
    private static int jumpCooldown;

    private static int lastWaterFogColor = -1;
    private static int waterFogColor = -1;
    private static long waterFogUpdateTime = -1L;

    /** The color overrides the chunks on screen were drawn with. */
    private static String[] drawnOverrides = ModConfig.water.colorOverrides.clone();

    private WaterClient() {
    }

    /**
     * Draws the chunks again when the color overrides change in game, so the water shows its new color at once.
     * Low priority: after {@code ModConfig}'s handler has read the new values.
     */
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

    /** Fired during pre-initialization, after resources are first loaded and before the block atlas is stitched. */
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

    /** Forge's water fluid's color while 1.13's texture is in place, outside model baking. */
    private static final int FLUID_COLOR = 0xFF000000 | WaterColors.DEFAULT_WATER;

    private static boolean waterTextureInPlace;

    /**
     * White while the block models bake. With Fluidlogged API, water in the world is drawn by its fluid model
     * ({@code BakedModelFluid}), which bakes the fluid's color into every vertex and is then tinted by the biome as
     * well: with 1.13's blue there, every water block was the biome color times blue again, far darker than 1.13.
     * Baking with white leaves the biome tint alone, as vanilla's water renderer does. Every reload stitches the
     * block atlas before it bakes, so this runs before each bake.
     */
    @SubscribeEvent
    public static void fluidColorWhileBaking(TextureStitchEvent.Pre event) {
        if (waterTextureInPlace && event.getMap() == Minecraft.getMinecraft().getTextureMapBlocks()) {
            FluidRegistry.WATER.setColor(0xFFFFFFFF);
        }
    }

    /** After the models are baked: the blue back, for tanks, pipes and anything else that draws the fluid. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fluidColorAfterBaking(ModelBakeEvent event) {
        if (waterTextureInPlace) {
            FluidRegistry.WATER.setColor(FLUID_COLOR);
        }
    }

    /**
     * 1.12.2's cauldron models draw their water with {@code blocks/water_still} and no tint, and nothing colors the
     * cauldron: with 1.13's gray texture its water was gray. 1.13 tints it by the biome's water color. The water quad
     * of every filled cauldron model (whatever pack supplies it) gets tint 0, and {@link #cauldronColors} colors it.
     */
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

    /**
     * Fluidlogged API draws water and lava with its own baked model ({@code BakedModelFluid}), which asks for ambient
     * occlusion: with smooth lighting, water darkened toward every shore and wall in a gradient. Vanilla's fluid
     * renderer (1.12.2's, and 1.13's onward) lights fluids flat, with no ambient occlusion, so vanilla's fluid models
     * baked by Fluidlogged API are wrapped to say no. Without Fluidlogged API there is no such model and nothing changes.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST) // after Fluidlogged API puts its models in (at LOW)
    public static void flatFluids(ModelBakeEvent event) {
        if (!ModIds.loaded("fluidlogged_api")) {
            return;
        }
        // Only the fluid blocks' own model names. Never getObject over getKeys(): VintageFix bakes each model on its
        // first getObject, so a walk over every key bakes the whole game's models at startup and holds them in memory.
        java.util.Set<net.minecraft.client.renderer.block.model.ModelResourceLocation> keys = new java.util.LinkedHashSet<>();
        net.minecraft.client.renderer.block.statemap.BlockStateMapper mapper =
                event.getModelManager().getBlockModelShapes().getBlockStateMapper();
        for (net.minecraft.block.Block block : net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS) {
            try {
                if (block instanceof net.minecraft.block.BlockLiquid) {
                    // Fluidlogged API bakes vanilla-style liquids under "<block>#fluid"
                    keys.add(new net.minecraft.client.renderer.block.model.ModelResourceLocation(block.getRegistryName(), "fluid"));
                    keys.addAll(mapper.getVariants(block).values());
                } else if (block instanceof net.minecraftforge.fluids.IFluidBlock) {
                    keys.addAll(mapper.getVariants(block).values());
                }
            } catch (RuntimeException e) {
                // a modded fluid block with a broken state mapper keeps its own model
            }
        }
        int wrapped = 0;
        for (net.minecraft.client.renderer.block.model.ModelResourceLocation key : keys) {
            net.minecraft.client.renderer.block.model.IBakedModel model = event.getModelRegistry().getObject(key);
            if (model != null && FLUIDLOGGED_MODEL.equals(model.getClass().getName()) && vanillaFluid(model)) {
                event.getModelRegistry().putObject(key, new FlatFluid(model));
                wrapped++;
            }
        }
        RetroFutureUpdateAquatic.LOGGER.info("Fluid models lit flat: {} of {} fluid model names", wrapped, keys.size());
    }

    /** Vanilla's water or lava, by the sprite (Fluidlogged API's model keys don't name the fluid). */
    private static boolean vanillaFluid(net.minecraft.client.renderer.block.model.IBakedModel model) {
        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = model.getParticleTexture();
        String name = sprite == null ? "" : sprite.getIconName();
        return name.startsWith("minecraft:blocks/water_") || name.startsWith("minecraft:blocks/lava_");
    }

    static final String FLUIDLOGGED_MODEL = "git.jbredwards.fluidlogged_api.mod.client.model.BakedModelFluid";

    /** A fluid model lit flat, as vanilla's fluid renderer lights fluids; everything else is the wrapped model's. */
    public static final class FlatFluid extends net.minecraftforge.client.model.BakedModelWrapper<net.minecraft.client.renderer.block.model.IBakedModel> {

        FlatFluid(net.minecraft.client.renderer.block.model.IBakedModel model) {
            super(model);
        }

        /** @return the model this wraps (Fluidlogged API's) */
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

    /** The cauldron's water: the biome's water color (1.13's), only on the tint {@link #cauldronWater} gives it. */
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

    /** A cauldron model whose water quads carry tint 0; everything else is the wrapped model's. */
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
                    boolean water = q.getTintIndex() != 0 && q.getSprite() != null && "minecraft:blocks/water_still".equals(q.getSprite().getIconName());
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

    /**
     * After the movement keys are read and before the player's jump is handled: a normal jump where 1.13
     * makes one. Vanilla then adds its swim-up boost for the same tick, so the jump gives that back.
     */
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

    /** 1.14.4's {@code ClientPlayerEntity.getWaterBrightness}: 0 to 1 over 30 seconds under water. */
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

    /**
     * The fog color under water. A step of RetroFutureCore's fog pipeline ({@code lookfeel.client.UnderwaterFogStep},
     * version 1.13), so later versions' fog changes run after it.
     */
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

    /** The fog density under water: a step of RetroFutureCore's fog pipeline, as {@link #fogColor}. */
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
