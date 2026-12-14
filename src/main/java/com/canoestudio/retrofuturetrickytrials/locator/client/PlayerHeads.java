package com.canoestudio.retrofuturetrickytrials.locator.client;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

@SideOnly(Side.CLIENT)
final class PlayerHeads {

    private static final float[] SCALES = {1.0F, 0.8F, 0.7F, 0.5F};

    @Nullable
    private static Field textures;
    private static boolean reflectionFailed;

    private PlayerHeads() {
    }

    @Nullable
    static ResourceLocation skin(Minecraft mc, UUID id) {
        NetHandlerPlayClient connection = mc.getConnection();
        NetworkPlayerInfo info = connection == null ? null : connection.getPlayerInfo(id);
        if (info == null) {
            return null;
        }
        // Starts the download, as the tab list does; until it is done this answers the default skin.
        ResourceLocation skin = info.getLocationSkin();
        if (!reflectionFailed) {
            try {
                if (textures == null) {
                    textures = ReflectionHelper.findField(NetworkPlayerInfo.class, "playerTextures", "field_187107_a");
                }
                @SuppressWarnings("unchecked")
                Map<MinecraftProfileTexture.Type, ResourceLocation> map = (Map<MinecraftProfileTexture.Type, ResourceLocation>) textures.get(info);
                return map.get(MinecraftProfileTexture.Type.SKIN);
            } catch (ReflectiveOperationException | RuntimeException e) {
                reflectionFailed = true;
            }
        }
        return skin.getPath().startsWith("skins/") ? skin : null;
    }

    static void draw(Minecraft mc, ResourceLocation skin, UUID id, int x, int top, int sprite, int color) {
        GlStateManager.pushMatrix();
        // The dot's middle.
        GlStateManager.translate(x + 4.5F, top + 2.5F, 0.0F);
        float scale = SCALES[Math.max(0, Math.min(SCALES.length - 1, sprite))];
        GlStateManager.scale(scale, scale, 1.0F);
        Gui.drawRect(-5, -5, 5, 5, 0xFF000000 | color & 0xFFFFFF);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(skin);
        Gui.drawScaledCustomSizeModalRect(-4, -4, 8.0F, 8.0F, 8, 8, 8, 8, 64.0F, 64.0F);
        EntityPlayer player = mc.world == null ? null : mc.world.getPlayerEntityByUUID(id);
        if (player == null || player.isWearing(EnumPlayerModelParts.HAT)) {
            Gui.drawScaledCustomSizeModalRect(-4, -4, 40.0F, 8.0F, 8, 8, 8, 8, 64.0F, 64.0F);
        }
        GlStateManager.popMatrix();
    }
}
