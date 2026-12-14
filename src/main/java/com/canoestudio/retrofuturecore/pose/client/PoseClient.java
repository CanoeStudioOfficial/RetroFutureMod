package com.canoestudio.retrofuturecore.pose.client;

import com.canoestudio.retrofuturecore.asm.Asm;
import com.canoestudio.retrofuturecore.pose.Crawling;
import com.canoestudio.retrofuturecore.pose.Pose;
import com.canoestudio.retrofuturecore.pose.PoseAccess;
import com.canoestudio.retrofuturecore.pose.Poses;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PoseClient {

    private static final List<PlayerModelHook> MODEL_HOOKS = new CopyOnWriteArrayList<PlayerModelHook>();
    private static final Deque<Frame> FRAMES = new ArrayDeque<Frame>();
    private static final Map<Integer, Pose> PENDING = new HashMap<Integer, Pose>();

    private static Boolean modelHooksWork;
    private static Entity cameraEntity;
    private static float cameraHeight;
    private static float prevCameraHeight;
    private static Boolean smoothCameraByOthers;

    static final class Frame {
        final EntityPlayer player;
        final Pose pose;
        final float swim;
        float prevHeadX;
        float limbSwing;
        float headPitch;
        boolean forcedSneak;
        net.minecraft.client.model.ModelBiped model;

        Frame(EntityPlayer player, Pose pose, float swim) {
            this.player = player;
            this.pose = pose;
            this.swim = swim;
        }
    }

    private PoseClient() {
    }

    public static void init() {
        PoseAccess.setOwnPlayer(p -> p == Minecraft.getMinecraft().player);
        MinecraftForge.EVENT_BUS.register(new PoseClient());
        CrawlKey.init();
    }

    public static void addModelHook(PlayerModelHook hook) {
        MODEL_HOOKS.add(hook);
    }

    public static boolean modelHooksWork() {
        if (modelHooksWork == null) {
            String state = Asm.state("P3");
            if (state == null) {
                return false;
            }
            modelHooksWork = "applied".equals(state) && !Loader.isModLoaded("mobends");
        }
        return modelHooksWork;
    }

    static List<PlayerModelHook> modelHooks() {
        return MODEL_HOOKS;
    }

    static Frame frameFor(net.minecraft.client.model.ModelBiped model) {
        Frame top = FRAMES.peekLast();
        return top != null && top.model == model ? top : null;
    }

    static Frame frame(Entity entity) {
        Frame top = FRAMES.peekLast();
        return top != null && top.player == entity ? top : null;
    }

    // ------------------------------------------------------------------------------------------------
    // Poses from the server
    // ------------------------------------------------------------------------------------------------

    public static void receive(int entityId, int poseId) {
        final Pose pose = Pose.values()[Math.max(0, Math.min(Pose.values().length - 1, poseId))];
        Minecraft.getMinecraft().addScheduledTask(() -> apply(entityId, pose));
    }

    private static void apply(int entityId, Pose pose) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity entity = mc.world == null ? null : mc.world.getEntityByID(entityId);
        if (entity instanceof EntityPlayer) {
            if (entity != mc.player) {
                PoseAccess.received((EntityPlayer) entity, pose);
            }
        } else if (mc.world != null) {
            PENDING.put(entityId, pose);
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Events
    // ------------------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void preRenderPlayer(RenderPlayerEvent.Pre event) {
        EntityPlayer player = event.getEntityPlayer();
        boolean posed = Poses.drawn();
        Frame frame = new Frame(player, posed ? Poses.get(player) : Pose.STANDING,
                posed ? Poses.swimAmount(player, event.getPartialRenderTick()) : 0.0F);
        if (posed && frame.pose == Pose.SNEAKING && !player.isSneaking() && Poses.shortCrouch(player)) {
            // 1.14 draws by pose (isVisuallySneaking): a player held crouched under a low ceiling crouches. 1.12.2's
            // renderer, model and every layer ask isSneaking(), so it says yes for this one render.
            frame.forcedSneak = true;
            setSneak(player, true);
        }
        FRAMES.addLast(frame);
    }

    private static void setSneak(EntityPlayer player, boolean sneak) {
        if (player instanceof EntityPlayerSP) {
            // The client's own player answers isSneaking() from its input.
            MovementInput input = ((EntityPlayerSP) player).movementInput;
            if (input != null) {
                input.sneak = sneak;
            }
        } else {
            player.setSneaking(sneak);
        }
    }

    @SubscribeEvent
    public void inputUpdate(InputUpdateEvent event) {
        MovementInput input = event.getMovementInput();
        EntityPlayer player = event.getEntityPlayer();
        if (!input.sneak && Poses.shortCrouch(player) && Poses.get(player) == Pose.SNEAKING && !player.capabilities.isFlying) {
            float speed = com.canoestudio.retrofuturecore.attribute.CoreAttributes.sneakingSpeed(player);
            input.moveStrafe *= speed;
            input.moveForward *= speed;
        } else if (!input.sneak && Poses.active() && Poses.isCrawling(player) && Crawling.slowedHere()) {
            // 1.14 slows by pose: a crawler moves at sneaking speed with the sneak key up (vanilla has already
            // applied its own 0.3 when the key is down).
            // Today's minecraft:sneaking_speed (Crawling.SPEED, 0.3, at its default).
            float speed = com.canoestudio.retrofuturecore.attribute.CoreAttributes.sneakingSpeed(player);
            input.moveStrafe *= speed;
            input.moveForward *= speed;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void postRenderPlayer(RenderPlayerEvent.Post event) {
        Frame top = FRAMES.peekLast();
        if (top != null && top.player == event.getEntityPlayer()) {
            FRAMES.removeLast();
            if (top.forcedSneak) {
                setSneak(top.player, false);
            }
        }
    }

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            // A render another mod cancelled after we saw its Pre never posts a Post.
            for (Frame frame : FRAMES) {
                if (frame.forcedSneak) {
                    setSneak(frame.player, false);
                }
            }
            FRAMES.clear();
        }
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.START || mc.world == null || mc.isGamePaused()) {
            return;
        }
        // 1.14.4's ActiveRenderInfo.interpolateHeight, ticked before the world as 1.14's GameRenderer.tick is.
        Entity view = mc.getRenderViewEntity();
        if (view == null) {
            cameraEntity = null;
        } else if (view != cameraEntity) {
            cameraEntity = view;
            cameraHeight = prevCameraHeight = view.getEyeHeight();
        } else {
            prevCameraHeight = cameraHeight;
            cameraHeight += (view.getEyeHeight() - cameraHeight) * 0.5F;
        }
        if (!PENDING.isEmpty()) {
            for (Iterator<Map.Entry<Integer, Pose>> it = PENDING.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<Integer, Pose> e = it.next();
                Entity entity = mc.world.getEntityByID(e.getKey());
                if (entity instanceof EntityPlayer) {
                    if (entity != mc.player) {
                        PoseAccess.received((EntityPlayer) entity, e.getValue());
                    }
                    it.remove();
                }
            }
            if (PENDING.size() > 256) {
                PENDING.clear();
            }
        }
    }

    @SubscribeEvent
    public void worldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            PENDING.clear();
            cameraEntity = null;
        }
    }

    static float cameraEyeHeight(Entity entity, float partialTicks) {
        if (entity != cameraEntity || !smoothCamera()) {
            return entity.getEyeHeight();
        }
        return prevCameraHeight + (cameraHeight - prevCameraHeight) * partialTicks;
    }

    static boolean smoothCamera() {
        if (smoothCameraByOthers == null) {
            smoothCameraByOthers = Poses.standsDown() || Loader.isModLoaded("randompatches");
        }
        return CoreConfig.movement.smoothCameraHeight && !smoothCameraByOthers;
    }

    static BlockPos terrainStart(BlockPos eyes) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (view == null || !Poses.active()) {
            return eyes;
        }
        Vec3d offset = cameraOffset();
        if (offset == null) {
            return eyes;
        }
        double t = mc.getRenderPartialTicks();
        Vec3d camera = new Vec3d(view.lastTickPosX + (view.posX - view.lastTickPosX) * t + offset.x,
                view.lastTickPosY + (view.posY - view.lastTickPosY) * t + offset.y,
                view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * t + offset.z);
        if (!camera.equals(lastCamera)) {
            lastCamera = camera;
            mc.renderGlobal.setDisplayListEntitiesDirty();
        }
        return mc.gameSettings.thirdPersonView == 0 ? eyes : new BlockPos(camera);
    }

    private static Vec3d lastCamera;

    private static FloatBuffer modelview;
    private static boolean modelviewMissing;

    static Vec3d cameraOffset() {
        if (modelview == null && !modelviewMissing) {
            try {
                modelview = ObfuscationReflectionHelper.getPrivateValue(ActiveRenderInfo.class, null, "field_178812_b");
            } catch (RuntimeException e) {
                modelviewMissing = true;
                RetroFutureCore.LOGGER.warn("RetroFutureCore: no camera matrix; the third-person terrain search starts at the eyes", e);
            }
        }
        if (modelview == null) {
            return null;
        }
        FloatBuffer m = modelview;
        // A rigid transform [R t] sends the camera to the origin: the camera is -R^T t.
        double tx = m.get(12);
        double ty = m.get(13);
        double tz = m.get(14);
        return new Vec3d(-(m.get(0) * tx + m.get(1) * ty + m.get(2) * tz),
                -(m.get(4) * tx + m.get(5) * ty + m.get(6) * tz),
                -(m.get(8) * tx + m.get(9) * ty + m.get(10) * tz));
    }
}
