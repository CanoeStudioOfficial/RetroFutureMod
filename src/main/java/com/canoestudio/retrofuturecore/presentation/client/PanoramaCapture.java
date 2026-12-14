package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.PanoramaChoice;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class PanoramaCapture {

    public static final int DEFAULT_SIZE = 1024;
    public static final int MIN_SIZE = 16;
    public static final int MAX_SIZE = 4096;

    private static int pending;
    private static boolean capturing;

    private PanoramaCapture() {
    }

    public static final class Command extends CommandBase {

        @Override
        public String getName() {
            return "panorama";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "commands.retrofuturecore.panorama.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            int size = args.length > 0 ? parseInt(args[0], MIN_SIZE, MAX_SIZE) : DEFAULT_SIZE;
            if (Minecraft.getMinecraft().world == null || Minecraft.getMinecraft().getRenderViewEntity() == null) {
                return;
            }
            pending = size;
            sender.sendMessage(new TextComponentTranslation("commands.retrofuturecore.panorama.saving", size, size,
                    folderLink(PanoramaChoice.folder())));
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos) {
            return args.length == 1 ? getListOfStringsMatchingLastWord(args, Arrays.asList("512", "1024", "2048")) : Collections.<String>emptyList();
        }
    }

    public static final class Events {

        @SubscribeEvent
        public void renderTick(TickEvent.RenderTickEvent event) {
            Minecraft mc = Minecraft.getMinecraft();
            if (session == null) {
                // Started once the chat the command was typed in has closed.
                if (event.phase == TickEvent.Phase.START && pending != 0 && mc.currentScreen == null
                        && mc.world != null && mc.getRenderViewEntity() != null) {
                    session = new Session(mc, pending);
                    pending = 0;
                }
                return;
            }
            try {
                if (mc.world == null || mc.getRenderViewEntity() != session.camera) {
                    throw new IllegalStateException("left the world");
                }
                if (event.phase == TickEvent.Phase.START) {
                    session.aim(mc);
                } else if (session.frame(mc)) {
                    File dir = session.end(mc);
                    session = null;
                    PanoramaRenderer.resetChoice();
                    mc.player.sendMessage(new TextComponentTranslation("commands.retrofuturecore.panorama.saved", folderLink(dir)));
                }
            } catch (Exception e) {
                session.end(mc);
                session = null;
                RetroFutureCore.LOGGER.error("/panorama: the panorama could not be saved", e);
                if (mc.player != null) {
                    TextComponentTranslation failed = new TextComponentTranslation("commands.retrofuturecore.panorama.failed", String.valueOf(e.getMessage()));
                    failed.getStyle().setColor(TextFormatting.RED);
                    mc.player.sendMessage(failed);
                }
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void fov(EntityViewRenderEvent.FOVModifier event) {
            if (capturing) {
                event.setFOV(90.0F);
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void eye(EntityViewRenderEvent.CameraSetup event) {
            if (capturing && Minecraft.getMinecraft().gameSettings.thirdPersonView == 0
                    && !(event.getEntity() instanceof net.minecraft.entity.EntityLivingBase
                            && ((net.minecraft.entity.EntityLivingBase) event.getEntity()).isPlayerSleeping())) {
                net.minecraft.client.renderer.GlStateManager.translate(0.0F, 0.0F, -0.05F);
            }
        }

        @SubscribeEvent
        public void hand(RenderHandEvent event) {
            if (capturing) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public void outline(DrawBlockHighlightEvent event) {
            if (capturing) {
                event.setCanceled(true);
            }
        }
    }

    static final class SodiumRenderer {

        private static final String[] HOLDERS = {"org.taumc.celeritas.impl.render.terrain.CeleritasWorldRenderer"};
        private static boolean looked;
        @Nullable
        private static java.lang.reflect.Method instance;
        @Nullable
        private static java.lang.reflect.Method schedule;
        @Nullable
        private static java.lang.reflect.Method complete;

        @Nullable
        static Object instance() {
            if (!looked) {
                looked = true;
                for (String name : HOLDERS) {
                    try {
                        Class<?> c = Class.forName(name);
                        instance = c.getMethod("instanceNullable");
                        schedule = c.getMethod("scheduleTerrainUpdate");
                        complete = c.getMethod("isTerrainRenderComplete");
                        break;
                    } catch (ReflectiveOperationException | LinkageError e) {
                        instance = null;
                    }
                }
            }
            try {
                return instance == null ? null : instance.invoke(null);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }

        static void scheduleTerrainUpdate(@Nullable Object renderer) {
            if (renderer != null) {
                try {
                    schedule.invoke(renderer);
                } catch (ReflectiveOperationException e) {
                    // Drawn as it is.
                }
            }
        }

        static boolean isTerrainRenderComplete(Object renderer) {
            try {
                return (Boolean) complete.invoke(renderer);
            } catch (ReflectiveOperationException e) {
                return true;
            }
        }
    }

    static net.minecraft.util.text.ITextComponent folderLink(File dir) {
        File game = Minecraft.getMinecraft().gameDir;
        String shown = dir.getAbsolutePath();
        try {
            shown = game.getCanonicalFile().toPath().relativize(dir.getCanonicalFile().toPath()).toString();
        } catch (java.io.IOException | IllegalArgumentException e) {
            // A folder outside the game folder keeps its full path.
        }
        net.minecraft.util.text.ITextComponent link = new net.minecraft.util.text.TextComponentString(shown);
        link.getStyle().setUnderlined(true)
                .setClickEvent(new net.minecraft.util.text.event.ClickEvent(net.minecraft.util.text.event.ClickEvent.Action.OPEN_FILE,
                        dir.getAbsolutePath()))
                .setHoverEvent(new net.minecraft.util.text.event.HoverEvent(net.minecraft.util.text.event.HoverEvent.Action.SHOW_TEXT,
                        new net.minecraft.util.text.TextComponentString(dir.getAbsolutePath())));
        return link;
    }

    public static boolean busy() {
        return pending != 0 || session != null;
    }

    @Nullable
    private static Session session;

    static final class Session {

        final int size;
        final Entity camera;
        final float yaw;
        final float pitch;
        final float prevYaw;
        final float prevPitch;
        final int view;
        final boolean hideGui;
        final boolean bobbing;
        final File dir;
        @Nullable
        final Object sodium;
        int face;
        int frames;
        int quiet;

        Session(Minecraft mc, int size) {
            this.size = size;
            this.camera = mc.getRenderViewEntity();
            this.yaw = this.camera.rotationYaw;
            this.pitch = this.camera.rotationPitch;
            this.prevYaw = this.camera.prevRotationYaw;
            this.prevPitch = this.camera.prevRotationPitch;
            this.view = mc.gameSettings.thirdPersonView;
            this.hideGui = mc.gameSettings.hideGUI;
            this.bobbing = mc.gameSettings.viewBobbing;
            this.dir = PanoramaChoice.folder();
            this.sodium = SodiumRenderer.instance();
            capturing = true;
            mc.gameSettings.thirdPersonView = 0;
            mc.gameSettings.hideGUI = true;
            mc.gameSettings.viewBobbing = false;
        }

        void aim(Minecraft mc) {
            float y;
            float p = 0.0F;
            switch (this.face) {
                case 1:
                    y = this.yaw + 90.0F;
                    break;
                case 2:
                    y = this.yaw + 180.0F;
                    break;
                case 3:
                    y = this.yaw - 90.0F;
                    break;
                case 4:
                    y = this.yaw;
                    p = -90.0F;
                    break;
                case 5:
                    y = this.yaw;
                    p = 90.0F;
                    break;
                default:
                    y = this.yaw;
                    break;
            }
            this.camera.rotationYaw = y % 360.0F;
            this.camera.rotationPitch = p;
            this.camera.prevRotationYaw = this.camera.rotationYaw;
            this.camera.prevRotationPitch = p;
            mc.gameSettings.hideGUI = true;
            SodiumRenderer.scheduleTerrainUpdate(this.sodium);
        }

        boolean frame(Minecraft mc) throws Exception {
            if (mc.currentScreen != null) {
                this.frames = 0;
                this.quiet = 0;
                return false;
            }
            this.frames++;
            boolean done = this.sodium != null ? SodiumRenderer.isTerrainRenderComplete(this.sodium) : mc.renderGlobal.hasNoChunkUpdates();
            this.quiet = done ? this.quiet + 1 : 0;
            if (this.frames < 600 && (this.frames < 20 || this.quiet < 10)) {
                return false;
            }
            if (!this.dir.isDirectory() && !this.dir.mkdirs()) {
                throw new IllegalStateException("cannot create " + this.dir);
            }
            int w = mc.displayWidth;
            int h = mc.displayHeight;
            BufferedImage window = ScreenShotHelper.createScreenshot(w, h, mc.getFramebuffer());
            int side = Math.min(w, h);
            BufferedImage square = window.getSubimage((w - side) / 2, (h - side) / 2, side, side);
            BufferedImage out = new BufferedImage(this.size, this.size, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = out.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(square, 0, 0, this.size, this.size, null);
            g.dispose();
            ImageIO.write(out, "png", new File(this.dir, "panorama_" + this.face + ".png"));
            this.face++;
            this.frames = 0;
            this.quiet = 0;
            return this.face == 6;
        }

        File end(Minecraft mc) {
            capturing = false;
            this.camera.rotationYaw = this.yaw;
            this.camera.rotationPitch = this.pitch;
            this.camera.prevRotationYaw = this.prevYaw;
            this.camera.prevRotationPitch = this.prevPitch;
            mc.gameSettings.thirdPersonView = this.view;
            mc.gameSettings.hideGUI = this.hideGui;
            mc.gameSettings.viewBobbing = this.bobbing;
            return this.dir;
        }
    }
}
