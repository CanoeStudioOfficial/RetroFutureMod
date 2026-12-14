package com.canoestudio.retrofuturecore.horse.client;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.LayeredTexture;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ModernHorseRender extends RenderLiving<AbstractHorse> {

    static final String[] COATS = {"white", "creamy", "chestnut", "brown", "black", "gray", "darkbrown"};
    static final String[] MARKINGS = {null, "white", "whitefield", "whitedots", "blackdots"};

    private static final Map<String, ResourceLocation> LAYERED = new HashMap<String, ResourceLocation>();

    private final float scale;
    private final ResourceLocation fixed;

    public ModernHorseRender(RenderManager manager, ModernHorseModel model, float scale, ResourceLocation fixed) {
        super(manager, model, 0.75F);
        this.scale = scale;
        this.fixed = fixed;
        if (fixed == null) {
            this.addLayer(new ModernHorseArmorLayer(this));
        }
    }

    @Override
    protected void preRenderCallback(AbstractHorse entity, float partialTickTime) {
        GlStateManager.scale(this.scale, this.scale, this.scale);
        super.preRenderCallback(entity, partialTickTime);
    }

    @Override
    protected ResourceLocation getEntityTexture(AbstractHorse entity) {
        if (this.fixed != null || !(entity instanceof EntityHorse)) {
            return this.fixed;
        }
        EntityHorse horse = (EntityHorse) entity;
        ResourceLocation armor = null;
        if (!ModernHorseArmorLayer.asLayer()) {
            armor = ModernHorseArmorLayer.texture(horse, ModernHorseArmorLayer.armor(horse));
            if (armor == ModernHorseArmorLayer.LEATHER) {
                // Tinted, so always the layer's.
                armor = null;
            }
        }
        return layered(horse.getHorseVariant(), armor);
    }

    static ResourceLocation layered(int variant, @Nullable ResourceLocation armor) {
        int coat = (variant & 255) % 7;
        int markings = ((variant & 65280) >> 8) % 5;
        String key = COATS[coat] + "/" + (markings == 0 ? "none" : MARKINGS[markings])
                + (armor == null ? "" : "/" + armor.getPath().replace("textures/entity/horse/armor/", "").replace(".png", ""));
        ResourceLocation location = LAYERED.get(key);
        if (location == null) {
            location = new ResourceLocation("retrofuturecore", "horse/" + key);
            String marking = MARKINGS[markings] == null ? null
                    : "textures/entity/horse/horse_markings_" + MARKINGS[markings] + ".png";
            Minecraft.getMinecraft().getTextureManager().loadTexture(location,
                    new LayeredTexture("textures/entity/horse/horse_" + COATS[coat] + ".png", marking,
                            armor == null ? null : armor.toString()));
            LAYERED.put(key, location);
        }
        return location;
    }

    @Override
    protected void renderLeash(AbstractHorse entity, double x, double y, double z, float entityYaw, float partialTicks) {
    }
}
