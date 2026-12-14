package com.canoestudio.retrofuturecore.presentation.versions.client;

import com.canoestudio.retrofuturecore.presentation.LegacyCopies;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.client.DebugText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraftforge.common.ForgeVersion;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.Display;

@SideOnly(Side.CLIENT)
public final class Look115Client {

    static final String LEGACY_TITLE = "com.canoestudio.retrofuturebuzzybees.lookfeel.client.LookAndFeelClient";

    public static volatile String lastTitle;
    public static volatile int debugEdits;

    private String shownTitle;

    private Look115Client() {
    }

    static void init() {
        MinecraftForge.EVENT_BUS.register(new SneakSprintToggles());
        MinecraftForge.EVENT_BUS.register(new Look115Client());
        // Buzzy Bees' exact (version, name): an older jar's copy of the step is left out.
        DebugText.add("1.15", "no chunk updates", Look115Client::debugText);
    }

    static void debugText(DebugText.Lines lines) {
        lines.replaceLeft(1, s -> s.replaceFirst(" \\(\\d+ chunk updates?\\)", ""));
        debugEdits++;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Presentation.isAtLeast("1.15.2") || !LegacyCopies.coreRuns(LEGACY_TITLE)) {
            return;
        }
        String title = title(Minecraft.getMinecraft());
        if (!title.equals(this.shownTitle)) {
            this.shownTitle = title;
            lastTitle = title;
            Display.setTitle(title);
        }
    }

    public static String title(Minecraft mc) {
        StringBuilder b = new StringBuilder("Minecraft* ").append(ForgeVersion.mcVersion);
        NetHandlerPlayClient connection = mc.getConnection();
        if (connection != null && connection.getNetworkManager().isChannelOpen()) {
            b.append(" - ");
            IntegratedServer server = mc.getIntegratedServer();
            ServerData data = mc.getCurrentServerData();
            if (server != null && !server.getPublic()) {
                b.append(I18n.format("title.singleplayer"));
            } else if (mc.isConnectedToRealms()) {
                b.append(I18n.format("title.multiplayer.realms"));
            } else if (server == null && (data == null || !data.isOnLAN())) {
                b.append(I18n.format("title.multiplayer.other"));
            } else {
                b.append(I18n.format("title.multiplayer.lan"));
            }
        }
        return b.toString();
    }
}
