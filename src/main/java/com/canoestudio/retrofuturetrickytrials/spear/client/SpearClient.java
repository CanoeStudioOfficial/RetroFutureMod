package com.canoestudio.retrofuturetrickytrials.spear.client;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturecore.api.SpearItem;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.network.NetworkHandler;
import com.canoestudio.retrofuturetrickytrials.spear.ItemSpear;
import com.canoestudio.retrofuturetrickytrials.spear.SpearAttacks;
import com.canoestudio.retrofuturetrickytrials.spear.SpearContent;
import com.canoestudio.retrofuturetrickytrials.spear.SpearJabMessage;
import com.canoestudio.retrofuturetrickytrials.spear.SpearTier;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.IRegistry;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The spear on a client.
 *
 * <ul>
 *   <li><b>The attack button jabs</b> (1.21.11's {@code Minecraft.startAttack}): with a spear in the main hand a click
 *       never mines or hits the usual way; at full attack charge it asks the server to jab (packet 110), restarts the
 *       timer, plays the jab and starts the thrust. Held down, it does not keep mining either.</li>
 *   <li><b>Charging does not slow you</b> (1.21.11's {@code UseEffects(canSprint, speed 1)}): 1.12.2 cuts the walk to a
 *       fifth while an item is in use, so the input is raised to undo that, and sprinting can start mid-charge.</li>
 *   <li><b>Models</b>: 1.21.11's {@code items/<spear>.json} shows the flat icon in the GUI, on the ground and in item
 *       frames, and the long {@code _in_hand} model everywhere else; the item's baked model picks by perspective.</li>
 *   <li><b>First person</b> (1.21.11's {@code ItemInHandRenderer} spear branch): raising and swaying the spear while
 *       charging, the jolt of a charge hit, and the jab's thrust over the tier's swing time.</li>
 * </ul>
 */
public final class SpearClient {

    private static long jabStart = Long.MIN_VALUE / 2;
    private static int jabTicks = 1;
    private static long hitFeedback = Long.MIN_VALUE / 2;
    /**
     * Item My Hold - Reforged (client only) draws every held item in a visible hand with its own sway. With it
     * installed an idle spear is left to it, so a spear is held like every other item; charges and jabs stay ours.
     */
    private static final boolean ITEM_MY_HOLD = ModIds.loaded("itemmyholdreforged");
    /**
     * True while this class draws the spear in first person itself (charge and jab). Otherwise, with Item My Hold -
     * Reforged installed, it draws the spear in its own arm and tool pose, and the long in-hand model takes
     * {@link HmiHold}'s transform, which puts it in that fist (the 1.21 one is made for the plain hand).
     */
    static boolean ownRender;
    /**
     * World tick and partial tick each hand's spear was last drawn by this class: charging or jabbing. Kept apart, as a
     * float of the total world time loses whole ticks past about 16.7 million.
     */
    private static final long[] ownEndTick = {Long.MIN_VALUE / 2, Long.MIN_VALUE / 2};
    private static final float[] ownEndPartial = {0.0F, 0.0F};
    /** Ticks Item My Hold's pose eases in from the pointed-out spear after a charge or jab. */
    private static final float RETURN_TICKS = 7.0F;
    private static boolean offsetPushed;
    /** When each wielder last landed a charge hit (packet 111), for the jolt of its spear in third person. */
    private static final Map<Entity, Long> FEEDBACK = new WeakHashMap<Entity, Long>();

    private SpearClient() {
    }

    public static void init() {
        if (SpearContent.enabled()) {
            MinecraftForge.EVENT_BUS.register(new SpearClient());
        }
    }

    /** Packet 111: a charge hit; the sound at the wielder, and the wielder's own spear jolts. */
    public static void kineticHit(final int entityId, final boolean wood) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.world == null) {
                return;
            }
            Entity e = mc.world.getEntityByID(entityId);
            if (e == null) {
                return;
            }
            mc.world.playSound(e.posX, e.posY, e.posZ, Content.sound(wood ? "item.spear_wood.hit" : "item.spear.hit"), e.getSoundCategory(),
                    1.0F, 1.0F, false);
            FEEDBACK.put(e, mc.world.getTotalWorldTime());
            if (e == mc.player) {
                hitFeedback = mc.world.getTotalWorldTime();
            }
        });
    }

    /** Ticks since {@code entity}'s last charge hit (1.21.11's {@code ticksSinceKineticHitFeedback}); large if none. */
    static float feedbackTicks(Entity entity, float partial) {
        Long at = FEEDBACK.get(entity);
        return at == null ? 1000.0F : entity.world.getTotalWorldTime() - at + partial;
    }

    // ------------------------------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------------------------------

    private static boolean holdsSpear(EntityPlayerSP player) {
        return player != null && player.getHeldItemMainhand().getItem() instanceof ItemSpear;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onMouse(MouseEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (!event.isButtonstate() || mc.currentScreen != null || !holdsSpear(player) || player.isSpectator()
                || event.getButton() - 100 != mc.gameSettings.keyBindAttack.getKeyCode()) {
            return;
        }
        event.setCanceled(true);
        if (player.isHandActive() || !SpearAttacks.charged(player, 0.0F)) {
            return;
        }
        SpearTier tier = ((ItemSpear) player.getHeldItemMainhand().getItem()).getTier();
        NetworkHandler.channel.sendToServer(new SpearJabMessage());
        player.resetCooldown();
        player.world.playSound(player, player.posX, player.posY, player.posZ,
                Content.sound(tier == SpearTier.WOOD ? "item.spear_wood.attack" : "item.spear.attack"), player.getSoundCategory(), 1.0F, 1.0F);
        player.swingArm(EnumHand.MAIN_HAND);
        jabStart = player.world.getTotalWorldTime();
        jabTicks = Math.max(1, tier.swingTicks);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.START || mc.currentScreen != null || !holdsSpear(mc.player)) {
            return;
        }
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        if (attack.isKeyDown()) {
            // A spear never mines: a button held from before the spear was taken out lets go.
            KeyBinding.setKeyBindState(attack.getKeyCode(), false);
        }
    }

    private static boolean charging(EntityPlayerSP player) {
        return player.isHandActive() && player.getActiveItemStack().getItem() instanceof ItemSpear && !player.isRiding();
    }

    @SubscribeEvent
    public void onInput(InputUpdateEvent event) {
        if (event.getEntityPlayer() instanceof EntityPlayerSP && charging((EntityPlayerSP) event.getEntityPlayer())) {
            // 1.12.2 multiplies both by 0.2 right after this event while an item is in use.
            event.getMovementInput().moveForward *= 5.0F;
            event.getMovementInput().moveStrafe *= 5.0F;
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.START || event.player != mc.player || !charging(mc.player)) {
            return;
        }
        EntityPlayerSP p = mc.player;
        if (!p.isSprinting() && mc.gameSettings.keyBindSprint.isKeyDown() && p.movementInput.moveForward >= 0.8F
                && (p.getFoodStats().getFoodLevel() > 6 || p.capabilities.allowFlying) && !p.collidedHorizontally
                && !p.isPotionActive(MobEffects.BLINDNESS)) {
            p.setSprinting(true);
        }
    }

    // ------------------------------------------------------------------------------------------
    // First person
    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void onRenderHand(RenderSpecificHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ItemSpear)) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null) {
            return;
        }
        SpearTier tier = ((ItemSpear) stack.getItem()).getTier();
        EnumHand hand = event.getHand();
        float partial = event.getPartialTicks();
        long now = player.world.getTotalWorldTime();
        boolean charging = player.isHandActive() && player.getActiveHand() == hand;
        float jab = (now - jabStart + partial) / jabTicks;
        // With Item My Hold - Reforged a left-click attack is its own swing (the swing the click starts), as before
        // this mod's hold was fixed: only a right-click charge is drawn here, and eased back from afterwards.
        boolean jabbing = !ITEM_MY_HOLD && hand == EnumHand.MAIN_HAND && jab >= 0.0F && jab < 1.0F;
        if (ITEM_MY_HOLD && !charging) {
            return;
        }
        if (charging) {
            int h = hand == EnumHand.MAIN_HAND ? 0 : 1;
            ownEndTick[h] = now;
            ownEndPartial[h] = partial;
        }
        event.setCanceled(true);
        EnumHandSide side = hand == EnumHand.MAIN_HAND ? player.getPrimaryHand() : player.getPrimaryHand().opposite();
        boolean right = side == EnumHandSide.RIGHT;
        int i = right ? 1 : -1;

        GlStateManager.pushMatrix();
        if (charging) {
            GlStateManager.translate(i * 0.56F, -0.52F, -0.72F);
            float used = stack.getMaxItemUseDuration() - (player.getItemInUseCount() - partial + 1.0F);
            SpearPoses.firstPersonUse(now - hitFeedback + partial, used, i, tier);
        } else {
            GlStateManager.translate(i * 0.56F, -0.52F + event.getEquipProgress() * -0.6F, -0.72F);
            if (jabbing) {
                SpearPoses.firstPersonAttack(jab, i);
            }
        }
        ownRender = true;
        try {
            mc.getItemRenderer().renderItemSide(player, stack,
                    right ? ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND : ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND,
                    !right);
        } finally {
            ownRender = false;
        }
        GlStateManager.popMatrix();
    }

    /**
     * Item My Hold - Reforged draws the idle spear, with its hand, from its own pose, so the moment a charge or jab
     * ended the hand and spear jumped from the pointed-out pose to its resting one. For {@link #RETURN_TICKS} after,
     * an offset (forward, up, tilted: the pointed spear) eases to nothing around its drawing: pushed here, before
     * its handler, and popped by {@link #endReturn}, after it.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void beginReturn(RenderSpecificHandEvent event) {
        offsetPushed = false;
        if (!ITEM_MY_HOLD || !(event.getItemStack().getItem() instanceof ItemSpear)) {
            return;
        }
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) {
            return;
        }
        EnumHand hand = event.getHand();
        boolean main = hand == EnumHand.MAIN_HAND;
        if (player.isHandActive() && player.getActiveHand() == hand) {
            return;
        }
        int h = main ? 0 : 1;
        long ticks = player.world.getTotalWorldTime() - ownEndTick[h];
        if (ticks < 0L || ticks > (long) RETURN_TICKS + 1L) {
            return;
        }
        float t = (ticks + event.getPartialTicks() - ownEndPartial[h]) / RETURN_TICKS;
        if (t < 0.0F || t >= 1.0F) {
            return;
        }
        float k = 1.0F - t;
        k = k * k * (3.0F - 2.0F * k);
        EnumHandSide side = main ? player.getPrimaryHand() : player.getPrimaryHand().opposite();
        int i = side == EnumHandSide.RIGHT ? 1 : -1;
        GlStateManager.pushMatrix();
        offsetPushed = true;
        GlStateManager.translate(-0.15F * i * k, 0.12F * k, -0.55F * k);
        GlStateManager.rotate(-25.0F * k, 1.0F, 0.0F, 0.0F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void endReturn(RenderSpecificHandEvent event) {
        if (offsetPushed) {
            offsetPushed = false;
            GlStateManager.popMatrix();
        }
    }

    // ------------------------------------------------------------------------------------------
    // Models
    // ------------------------------------------------------------------------------------------

    private static ModelResourceLocation inventory(String namespace, String name) {
        return new ModelResourceLocation(namespace + ":" + name, "inventory");
    }

    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        // Every spear in SpearItem.all(): the built-in ones and those other mods registered through the API, each
        // with its models in its own namespace.
        for (ItemSpear spear : SpearItem.all()) {
            ResourceLocation id = spear.getRegistryName();
            if (id == null) {
                continue;
            }
            String namespace = id.getNamespace();
            String name = id.getPath();
            ModelLoader.setCustomModelResourceLocation(spear, 0, inventory(namespace, name));
            ModelLoader.registerItemVariants(spear, new ResourceLocation(namespace, name),
                    new ResourceLocation(namespace, name + "_in_hand"));
        }
    }

    @SubscribeEvent
    public void bakeModels(ModelBakeEvent event) {
        IRegistry<ModelResourceLocation, IBakedModel> registry = event.getModelRegistry();
        for (ItemSpear spear : SpearItem.all()) {
            ResourceLocation id = spear.getRegistryName();
            if (id == null) {
                continue;
            }
            String namespace = id.getNamespace();
            String name = id.getPath();
            IBakedModel icon = registry.getObject(inventory(namespace, name));
            IBakedModel held = registry.getObject(inventory(namespace, name + "_in_hand"));
            if (icon == null || held == null) {
                RetroFutureTrickyTrials.LOGGER.warn("Spear model {} is incomplete; it is held as its icon.", id);
                continue;
            }
            registry.putObject(inventory(namespace, name), new ByPerspective(icon, new SeamlessHeldModel(held)));
        }
    }

    /** The icon in the GUI, on the ground and in frames; the in-hand model held, worn and in first person. */
    static final class ByPerspective implements IBakedModel {
        final IBakedModel icon;
        final IBakedModel held;

        ByPerspective(IBakedModel icon, IBakedModel held) {
            this.icon = icon;
            this.held = held;
        }

        static boolean firstPerson(ItemCameraTransforms.TransformType type) {
            return type == ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND
                    || type == ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND;
        }

        static boolean flat(ItemCameraTransforms.TransformType type) {
            return type == ItemCameraTransforms.TransformType.GUI || type == ItemCameraTransforms.TransformType.GROUND
                    || type == ItemCameraTransforms.TransformType.FIXED;
        }

        @Override
        public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
            if (ITEM_MY_HOLD && !ownRender && firstPerson(type)) {
                return Pair.of(this.held, HmiHold.matrix(type == ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND));
            }
            return (flat(type) ? this.icon : this.held).handlePerspective(type);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
            return this.icon.getQuads(state, side, rand);
        }

        @Override
        public boolean isAmbientOcclusion() {
            return this.icon.isAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return this.icon.isGui3d();
        }

        @Override
        public boolean isBuiltInRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return this.icon.getParticleTexture();
        }

        @SuppressWarnings("deprecation")
        @Override
        public ItemCameraTransforms getItemCameraTransforms() {
            return this.icon.getItemCameraTransforms();
        }

        @Override
        public ItemOverrideList getOverrides() {
            return this.icon.getOverrides();
        }
    }
}
