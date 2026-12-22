package com.canoestudio.retrofutureupdateaquatic.mechanics.client;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.mechanics.PacketBannerMarkers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.storage.MapData;
import net.minecraft.world.storage.MapDecoration;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Draws banner markers on maps as 1.14.4's {@code MapItemRenderer} draws a banner decoration: its icon from 1.13's
 * map icon sheet and, for a named banner, the name under it on a dark backing, on held maps and in item frames.
 *
 * <p>Each frame, before anything renders, the markers the server sent go into the client's map data as decorations of
 * {@link BannerDecoration}, which draws itself through Forge's {@code MapDecoration.render(int)} (vanilla's map
 * renderer asks it first and skips its own drawing when it answers true). The client's decorations are replaced
 * whenever a map packet arrives, which is handled before this runs, so a marker never misses a frame.
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID, value = Side.CLIENT)
public final class BannerMarkersClient {

    private static final Map<String, List<PacketBannerMarkers.Shown>> MAPS = new HashMap<>();
    private static final ResourceLocation[] ICONS = new ResourceLocation[16];

    static {
        for (EnumDyeColor color : EnumDyeColor.values()) {
            ICONS[color.getMetadata()] = new ResourceLocation(RetroFutureUpdateAquatic.MOD_ID,
                    "textures/map/decorations/banner_" + color.getName() + ".png");
        }
    }

    private BannerMarkersClient() {
    }

    public static void received(PacketBannerMarkers message) {
        Minecraft.getMinecraft().addScheduledTask(() -> MAPS.put(message.mapName, message.markers));
    }

    /** @return the markers this client has for a map, or null (for tests) */
    public static List<PacketBannerMarkers.Shown> markers(String mapName) {
        return MAPS.get(mapName);
    }

    @SubscribeEvent
    public static void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(MAPS::clear);
    }

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.START || mc.world == null || MAPS.isEmpty()) {
            return;
        }
        for (Map.Entry<String, List<PacketBannerMarkers.Shown>> e : MAPS.entrySet()) {
            MapData data = (MapData) mc.world.loadData(MapData.class, e.getKey());
            if (data != null) {
                apply(data, e.getValue());
            }
        }
    }

    /** Puts a map's markers into its decorations, and takes out any marker no longer sent. */
    public static void apply(MapData data, List<PacketBannerMarkers.Shown> markers) {
        for (Iterator<Map.Entry<String, MapDecoration>> it = data.mapDecorations.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, MapDecoration> entry = it.next();
            if (entry.getValue() instanceof BannerDecoration && !markers.contains(((BannerDecoration) entry.getValue()).shown)) {
                it.remove();
            }
        }
        for (PacketBannerMarkers.Shown shown : markers) {
            MapDecoration existing = data.mapDecorations.get(shown.id);
            if (!(existing instanceof BannerDecoration) || ((BannerDecoration) existing).shown != shown) {
                data.mapDecorations.put(shown.id, new BannerDecoration(shown));
            }
        }
    }

    /** A banner marker; a vanilla type that shows in item frames, drawn by itself. */
    public static final class BannerDecoration extends MapDecoration {
        final PacketBannerMarkers.Shown shown;

        BannerDecoration(PacketBannerMarkers.Shown shown) {
            super(MapDecoration.Type.TARGET_POINT, shown.x, shown.y, shown.rotation);
            this.shown = shown;
        }

        @Override
        public boolean render(int index) {
            Minecraft mc = Minecraft.getMinecraft();
            mc.getTextureManager().bindTexture(ICONS[MathHelper.clamp(this.shown.color, 0, 15)]);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0F + getX() / 2.0F + 64.0F, 0.0F + getY() / 2.0F + 64.0F, -0.02F);
            GlStateManager.rotate((getRotation() * 360) / 16.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.scale(4.0F, 4.0F, 3.0F);
            GlStateManager.translate(-0.125F, 0.125F, 0.0F);
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
            double z = index * -0.001F;
            buffer.pos(-1.0D, 1.0D, z).tex(0.0D, 0.0D).endVertex();
            buffer.pos(1.0D, 1.0D, z).tex(1.0D, 0.0D).endVertex();
            buffer.pos(1.0D, -1.0D, z).tex(1.0D, 1.0D).endVertex();
            buffer.pos(-1.0D, -1.0D, z).tex(0.0D, 1.0D).endVertex();
            tessellator.draw();
            GlStateManager.popMatrix();
            if (!this.shown.name.isEmpty()) {
                FontRenderer font = mc.fontRenderer;
                String s = this.shown.name;
                float width = font.getStringWidth(s);
                float scale = MathHelper.clamp(25.0F / width, 0.0F, 6.0F / 9.0F);
                GlStateManager.pushMatrix();
                GlStateManager.translate(0.0F + getX() / 2.0F + 64.0F - width * scale / 2.0F, 0.0F + getY() / 2.0F + 64.0F + 4.0F, -0.025F);
                GlStateManager.scale(scale, scale, 1.0F);
                Gui.drawRect(-1, -1, (int) width, 9 - 1, Integer.MIN_VALUE);
                GlStateManager.translate(0.0F, 0.0F, -0.1F);
                font.drawString(s, 0, 0, -1);
                GlStateManager.popMatrix();
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            }
            return true;
        }
    }
}
