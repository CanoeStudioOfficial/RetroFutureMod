package com.canoestudio.retrofuturecore.presentation.versions.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.pose.client.PlayerModelHook;
import com.canoestudio.retrofuturecore.pose.client.PoseClient;
import com.canoestudio.retrofuturecore.presentation.LegacyCopies;
import com.canoestudio.retrofuturecore.presentation.LoadingRevision;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.client.LoadingScreens;
import com.canoestudio.retrofuturecore.presentation.versions.Look120;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;

@SideOnly(Side.CLIENT)
public final class Look120Client {

    static final String TRAILS_CLIENT = "com.canoestudio.retrofuturetrailsandtales.lookfeel.client.LookAndFeelClient";
    static final String TRAILS_POSES = "com.canoestudio.retrofuturetrailsandtales.lookfeel.client.ArmPoses";

    private static final float PI = (float) Math.PI;

    public static volatile int guiScaleScrolls;
    public static volatile boolean iconSet;
    public static volatile int blockPosed;

    static boolean profilerChart;
    static boolean fpsCharts;

    private static boolean iconChecked;

    private Look120Client() {
    }

    static void init() {
        Presentation.core("1.20.2")
                .debugKey(Keyboard.KEY_1, "debug.profiler_chart.help", Look120Client::toggleProfilerChart)
                .debugKey(Keyboard.KEY_2, "debug.fps_charts.help", Look120Client::toggleFpsCharts);
        LoadingScreens.register(LoadingRevision.PANORAMA_1_20_5, new LoadingScreen1205());
        MinecraftForge.EVENT_BUS.register(new Look120Client());
        MinecraftForge.EVENT_BUS.register(new DimensionScreen1205());
        PoseClient.addModelHook(new BlockingArm());
    }

    static boolean coreRuns() {
        return LegacyCopies.coreRuns(TRAILS_CLIENT);
    }

    // ---- F3 charts (1.20.2) ----

    static boolean toggleProfilerChart() {
        profilerChart = !profilerChart;
        applyCharts(Minecraft.getMinecraft());
        return true;
    }

    static boolean toggleFpsCharts() {
        fpsCharts = !fpsCharts;
        applyCharts(Minecraft.getMinecraft());
        return true;
    }

    static void applyCharts(Minecraft mc) {
        mc.gameSettings.showDebugProfilerChart = profilerChart;
        mc.gameSettings.showLagometer = fpsCharts;
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (Keyboard.getEventKey() == Keyboard.KEY_F3 && !Keyboard.getEventKeyState() && Presentation.isAtLeast(LookArea.DEBUG, "1.20.2")
                && coreRuns()) {
            applyCharts(Minecraft.getMinecraft());
        }
    }

    // ---- GUI Scale (1.20) ----

    @SubscribeEvent
    public void onMouse(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiVideoSettings) || !GuiScreen.isCtrlKeyDown() || !Presentation.isAtLeast(LookArea.VIDEO, "1.20")
                || !coreRuns()) {
            return;
        }
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getMinecraft();
        int next = Look120.nextGuiScale(mc.gameSettings.guiScale, Integer.signum(wheel), maxGuiScale(mc));
        if (next != mc.gameSettings.guiScale) {
            mc.gameSettings.guiScale = next;
            mc.gameSettings.saveOptions();
            ScaledResolution resolution = new ScaledResolution(mc);
            event.getGui().setWorldAndResolution(mc, resolution.getScaledWidth(), resolution.getScaledHeight());
            guiScaleScrolls++;
        }
    }

    static int maxGuiScale(Minecraft mc) {
        int scale = 1;
        while (scale < 1000 && mc.displayWidth / (scale + 1) >= 320 && mc.displayHeight / (scale + 1) >= 240) {
            scale++;
        }
        if (mc.isUnicode() && scale % 2 != 0 && scale != 1) {
            scale--;
        }
        return scale;
    }

    // ---- Application icon (1.20) ----

    static void setIcon() {
        if (Util.getOSType() == Util.EnumOS.OSX || !coreRuns()) {
            return;
        }
        boolean ours = Presentation.isAtLeast(LookArea.MENUS, "1.20");
        if (iconChecked && ours == iconSet) {
            return;
        }
        if (!iconChecked && !ours) {
            // 1.12.2's own icon is already set.
            iconChecked = true;
            return;
        }
        iconChecked = true;
        try {
            ByteBuffer small = icon("icon_16x16.png", ours);
            ByteBuffer large = icon("icon_32x32.png", ours);
            if (small != null && large != null) {
                Display.setIcon(new ByteBuffer[] {small, large});
                iconSet = ours;
            }
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Look and feel: the window icon was not set ({})", e.toString());
        }
    }

    @SubscribeEvent
    public void onOpen(GuiOpenEvent event) {
        setIcon();
    }

    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.PostConfigChangedEvent event) {
        if ("retrofuturecore".equals(event.getModID())) {
            setIcon();
        }
    }

    private static ByteBuffer icon(String name, boolean ours) throws Exception {
        InputStream in = ours ? Look120Client.class.getResourceAsStream("/assets/retrofuturecore/look/1.20/icons/" + name)
                : Minecraft.getMinecraft().getResourcePackRepository().rprDefaultResourcePack.getInputStream(new ResourceLocation("icons/" + name));
        if (in == null) {
            return null;
        }
        try {
            BufferedImage image = ImageIO.read(in);
            int[] argb = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
            ByteBuffer buffer = ByteBuffer.allocate(4 * argb.length);
            for (int p : argb) {
                buffer.putInt(p << 8 | p >> 24 & 255);
            }
            buffer.flip();
            return buffer;
        } finally {
            in.close();
        }
    }

    // ---- Shield (1.20.5) ----

    static final class BlockingArm implements PlayerModelHook {
        @Override
        public void apply(ModelBiped model, EntityPlayer player) {
            if (model.rightArmPose != ModelBiped.ArmPose.BLOCK && model.leftArmPose != ModelBiped.ArmPose.BLOCK
                    || !Presentation.isAtLeast("1.20.5") || !LegacyCopies.coreRuns(TRAILS_POSES)) {
                return;
            }
            if (model.rightArmPose == ModelBiped.ArmPose.BLOCK) {
                block(model, model.bipedRightArm);
            }
            if (model.leftArmPose == ModelBiped.ArmPose.BLOCK) {
                block(model, model.bipedLeftArm);
            }
        }

        private static void block(ModelBiped model, ModelRenderer arm) {
            arm.rotateAngleX += MathHelper.clamp(model.bipedHead.rotateAngleX, -PI * 4.0F / 9.0F, 0.43633232F);
            arm.rotateAngleY += MathHelper.clamp(model.bipedHead.rotateAngleY, -PI / 6.0F, PI / 6.0F);
            blockPosed++;
        }
    }
}
