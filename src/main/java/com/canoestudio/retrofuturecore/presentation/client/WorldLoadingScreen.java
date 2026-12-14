package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.LoadingRevision;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.LoadingScreenRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.IOException;
import java.lang.reflect.Field;

@SideOnly(Side.CLIENT)
public final class WorldLoadingScreen extends LoadingScreenRenderer {

    public static volatile int frames;
    public static volatile int gridFrames;
    public static volatile int dataFrames;
    public static volatile LoadingRevision lastRevision;
    public static volatile int fillSteps;
    public static volatile int gridBeforeSpawn;
    public static volatile int lastTracked;
    public static volatile int lastPercent;
    public static volatile int gridShown;
    public static volatile long gridSpanMs;
    private static long firstGridAt;

    public static void resetStats() {
        frames = 0;
        gridFrames = 0;
        dataFrames = 0;
        fillSteps = 0;
        gridBeforeSpawn = 0;
        lastTracked = 0;
        lastPercent = 0;
        gridShown = 0;
        gridSpanMs = 0L;
        firstGridAt = 0L;
    }

    static void countFrame(LoadingScreens.Frame frame) {
        if (!frame.preparingSpawn) {
            return;
        }
        long now = Minecraft.getSystemTime();
        if (gridShown++ == 0) {
            firstGridAt = now;
        }
        gridSpanMs = now - firstGridAt;
        if (com.canoestudio.retrofuturecore.presentation.SpawnProgress.center() == null) {
            gridBeforeSpawn++;
        }
        int tracked = 0;
        int r = com.canoestudio.retrofuturecore.presentation.SpawnProgress.GRID_RADIUS;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (com.canoestudio.retrofuturecore.presentation.SpawnProgress.status(dx, dz) != null) {
                    tracked++;
                }
            }
        }
        if (tracked > lastTracked) {
            fillSteps++;
        }
        lastTracked = tracked;
        lastPercent = frame.percent;
    }

    static volatile boolean drawnThisLoad;

    private static boolean warned;
    private static Field running;

    private final Minecraft mc;
    private String title = "";
    private String message = "";
    private Framebuffer framebuffer;
    private long lastDraw;

    public WorldLoadingScreen(Minecraft mc) {
        super(mc);
        this.mc = mc;
    }

    static void install(Minecraft mc) {
        // Whether the look can reach a newer screen (an installed backport or the Look Version), not whether it shows now: the Look & Feel page can turn it on and off
        // in game, and this draws 1.12.2's own while it is off.
        if (Presentation.loadingRevision(Presentation.lookTop(), Presentation.installed()) == LoadingRevision.CLASSIC || mc.loadingScreen == null) {
            return;
        }
        if (mc.loadingScreen.getClass() == LoadingScreenRenderer.class) {
            mc.loadingScreen = new WorldLoadingScreen(mc);
        } else if (!(mc.loadingScreen instanceof WorldLoadingScreen) && !warned) {
            warned = true;
            RetroFutureCore.LOGGER.warn("Presentation: another mod's loading screen ({}) is in place; the world-loading screen stays theirs",
                    mc.loadingScreen.getClass().getName());
        }
    }

    private boolean joinScreenUp() {
        return this.mc.currentScreen instanceof JoinLoadingScreen;
    }

    @Override
    public void resetProgressAndMessage(String message) {
        this.title = message;
        if (joinScreenUp()) {
            return;
        }
        if (message != null && !message.isEmpty()) {
            this.saving = false;
        }
        if (this.saving) {
            drawSaving();
            return;
        }
        super.resetProgressAndMessage(message);
    }

    @Override
    public void displaySavingString(String message) {
        this.title = message;
        if (message != null && message.equals(I18n.format("menu.loadingLevel"))) {
            // launchIntegratedServer, right after it starts the server thread: the last world's grid is gone.
            com.canoestudio.retrofuturecore.presentation.SpawnProgress.loadBegins();
            drawnThisLoad = false;
        }
        super.displaySavingString(message);
    }

    @Override
    public void displayLoadingString(String message) {
        this.message = message;
        if (joinScreenUp()) {
            return;
        }
        if (loadingWorld()) {
            draw();
            return;
        }
        // Minecraft.loadWorld(null) leaving a singleplayer world: Forge's "Shutting down internal server..." while the
        // server saves, then two empty frames. 1.13 on show "Saving world" ({@code GenericMessageScreen}) for all of it.
        if (!this.saving && isRunning() && this.mc.getIntegratedServer() != null && this.mc.world != null
                && message != null && message.equals(I18n.format("forge.client.shutdown.internal"))
                && VanillaRevisions.messageScreen() != VanillaRevisions.MessageScreen.NONE) {
            this.saving = true;
        }
        if (this.saving) {
            drawSaving();
            return;
        }
        super.displayLoadingString(message);
    }

    private boolean saving;
    public static volatile int savingFrames;

    private void drawSaving() {
        long now = Minecraft.getSystemTime();
        if (now - this.lastDraw < 50L) {
            return;
        }
        this.lastDraw = now;
        ScaledResolution resolution = new ScaledResolution(this.mc);
        int width = resolution.getScaledWidth();
        int height = resolution.getScaledHeight();
        Framebuffer main = this.mc.getFramebuffer();
        GlStateManager.clear(16640);
        main.bindFramebuffer(true);
        GlStateManager.matrixMode(5889);
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0D, resolution.getScaledWidth_double(), resolution.getScaledHeight_double(), 0.0D, 1000.0D, 3000.0D);
        GlStateManager.matrixMode(5888);
        GlStateManager.loadIdentity();
        GlStateManager.translate(0.0F, 0.0F, -2000.0F);
        GlStateManager.clear(16640);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        VanillaRevisions.MessageScreen revision = VanillaRevisions.messageScreen();
        if (MenuBackground.active()) {
            MenuBackground.drawOutsideWorld(width, height);
        } else {
            LoadingScreens.drawDirt(width, height);
        }
        GlStateManager.enableBlend();
        MessageScreens.drawMessage(this.mc.fontRenderer, I18n.format("menu.savingLevel"), width, height, revision);
        main.unbindFramebuffer();
        main.framebufferRender(this.mc.displayWidth, this.mc.displayHeight);
        this.mc.updateDisplay();
        savingFrames++;
        Thread.yield();
    }

    @Override
    public void setLoadingProgress(int progress) {
        if (joinScreenUp()) {
            return;
        }
        if (loadingWorld()) {
            draw();
            return;
        }
        if (this.saving) {
            drawSaving();
            return;
        }
        super.setLoadingProgress(progress);
    }

    static boolean drawsGrid() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.loadingScreen instanceof WorldLoadingScreen && ((WorldLoadingScreen) mc.loadingScreen).loadingWorld()
                && Presentation.loadingRevision().ordinal() >= LoadingRevision.GRID_1_14.ordinal();
    }

    private boolean loadingWorld() {
        if (!isRunning()) {
            return false;
        }
        IntegratedServer server = this.mc.getIntegratedServer();
        return server != null && !server.serverIsInRunLoop() && this.mc.world == null
                && this.title.equals(I18n.format("menu.loadingLevel"))
                && LoadingScreens.drawer(Presentation.loadingRevision()) != null;
    }

    private boolean isRunning() {
        try {
            if (running == null) {
                running = ReflectionHelper.findField(Minecraft.class, "running", "field_71425_J");
            }
            return running.getBoolean(this.mc);
        } catch (Exception e) {
            return false;
        }
    }

    private void draw() {
        LoadingRevision revision = Presentation.loadingRevision();
        long now = Minecraft.getSystemTime();
        if (now - this.lastDraw < (revision.ordinal() >= LoadingRevision.GRID_1_14.ordinal() ? 10L : 50L)) {
            return;
        }
        this.lastDraw = now;
        LoadingScreens.Drawer drawer = LoadingScreens.drawer(revision);
        ScaledResolution resolution = new ScaledResolution(this.mc);
        int scale = resolution.getScaleFactor();
        int width = resolution.getScaledWidth();
        int height = resolution.getScaledHeight();
        if (this.framebuffer == null || this.framebuffer.framebufferWidth != this.mc.displayWidth
                || this.framebuffer.framebufferHeight != this.mc.displayHeight) {
            if (this.framebuffer != null) {
                this.framebuffer.deleteFramebuffer();
            }
            this.framebuffer = new Framebuffer(this.mc.displayWidth, this.mc.displayHeight, false);
            this.framebuffer.setFramebufferFilter(9728);
        }
        if (OpenGlHelper.isFramebufferEnabled()) {
            this.framebuffer.framebufferClear();
        } else {
            GlStateManager.clear(256);
        }
        this.framebuffer.bindFramebuffer(false);
        GlStateManager.matrixMode(5889);
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0D, resolution.getScaledWidth_double(), resolution.getScaledHeight_double(), 0.0D, 100.0D, 300.0D);
        GlStateManager.matrixMode(5888);
        GlStateManager.loadIdentity();
        GlStateManager.translate(0.0F, 0.0F, -200.0F);
        if (!OpenGlHelper.isFramebufferEnabled()) {
            GlStateManager.clear(16640);
        }
        try {
            if (!FMLClientHandler.instance().handleLoadingScreen(resolution)) {
                LoadingScreens.Frame frame = LoadingScreens.frame(this.title, this.message);
                drawer.draw(this.mc, width, height, frame);
                countFrame(frame);
                drawnThisLoad = true;
                frames++;
                lastRevision = revision;
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        this.framebuffer.unbindFramebuffer();
        if (OpenGlHelper.isFramebufferEnabled()) {
            this.framebuffer.framebufferRender(width * scale, height * scale);
        }
        this.mc.updateDisplay();
        Thread.yield();
    }
}
