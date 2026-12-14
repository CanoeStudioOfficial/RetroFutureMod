package com.canoestudio.retrofuturetrailsandtales.wolf.client;

import com.canoestudio.retrofuturetrailsandtales.mechanics.BugFixes;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.wolf.WolfArmor;
import com.canoestudio.retrofuturetrailsandtales.wolf.WolfData;
import com.canoestudio.retrofuturetrailsandtales.wolf.WolfVariant;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderWolf;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.entity.layers.LayerWolfCollar;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import com.canoestudio.retrofuturetrailsandtales.wolf.ItemWolfArmor;

import java.util.EnumMap;
import java.util.Map;

public class RenderWolfVariant extends RenderWolf {

    private static final Map<WolfVariant, ResourceLocation[]> TEXTURES = new EnumMap<WolfVariant, ResourceLocation[]>(WolfVariant.class);
    private static final Map<WolfVariant, ResourceLocation[]> BABY_TEXTURES = new EnumMap<WolfVariant, ResourceLocation[]>(WolfVariant.class);
    static final ResourceLocation COLLAR = new ResourceLocation("textures/entity/wolf/wolf_collar.png");
    static final ResourceLocation BABY_COLLAR = new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "textures/entity/wolf/wolf_collar_baby.png");

    static {
        for (WolfVariant v : WolfVariant.values()) {
            // Pale is 1.12.2's own wolf, drawn with vanilla's textures; the rest are this mod's.
            String ns = v == WolfVariant.PALE ? "minecraft" : RetroFutureTrailsAndTales.MOD_ID;
            String stem = "textures/entity/wolf/" + v.texture;
            TEXTURES.put(v, new ResourceLocation[] {new ResourceLocation(ns, stem + ".png"),
                    new ResourceLocation(ns, stem + "_tame.png"), new ResourceLocation(ns, stem + "_angry.png")});
            // 1.12.2 has no baby textures: every variant's (pale's too) are this mod's, from 26.3.
            String mod = RetroFutureTrailsAndTales.MOD_ID;
            BABY_TEXTURES.put(v, new ResourceLocation[] {new ResourceLocation(mod, stem + "_baby.png"),
                    new ResourceLocation(mod, stem + "_tame_baby.png"), new ResourceLocation(mod, stem + "_angry_baby.png")});
        }
    }

    private final ModelBase adult;
    private final ModelBabyWolf baby = new ModelBabyWolf();

    public RenderWolfVariant(RenderManager manager) {
        super(manager);
        this.adult = this.mainModel;
        // 1.12.2's collar layer always binds the adult collar: ours picks the baby's for a 26.1 puppy.
        for (int i = 0; i < this.layerRenderers.size(); i++) {
            if (this.layerRenderers.get(i) instanceof LayerWolfCollar) {
                this.layerRenderers.set(i, new CollarLayer(this));
            }
        }
        this.layerRenderers.add(0, new ArmorLayer(this));
    }

    public static boolean modernBaby(EntityWolf wolf) {
        return wolf.isChild() && VanillaRevisions.babyModels();
    }

    public ModelBase modelFor(EntityWolf wolf) {
        return modernBaby(wolf) ? this.baby : this.adult;
    }

    @Override
    public void doRender(EntityWolf wolf, double x, double y, double z, float entityYaw, float partialTicks) {
        this.mainModel = modelFor(wolf);
        this.partialTicksForShade = partialTicks;
        super.doRender(wolf, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected void renderModel(EntityWolf wolf, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                               float headPitch, float scaleFactor) {
        float f = wetTint(wolf, this.partialTicksForShade);
        boolean shade = f >= 0.0F;
        if (shade) {
            GlStateManager.color(f, f, f);
        }
        super.renderModel(wolf, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor);
        if (shade) {
            GlStateManager.color(1.0F, 1.0F, 1.0F);
        }
    }

    public static float wetTint(EntityWolf wolf, float partialTicks) {
        if (!wolf.isWolfWet() || !BugFixes.enabled()) {
            return -1.0F;
        }
        return Math.min(wolf.getShadingWhileWet(partialTicks), 1.0F);
    }

    private float partialTicksForShade;

    static WolfVariant variant(EntityWolf wolf) {
        WolfData data = WolfData.of(wolf);
        return data == null ? WolfVariant.PALE : data.variantOrPale();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityWolf wolf) {
        ResourceLocation[] t = (modernBaby(wolf) ? BABY_TEXTURES : TEXTURES).get(variant(wolf));
        if (wolf.isTamed()) {
            return t[1];
        }
        return wolf.isAngry() ? t[2] : t[0];
    }

    @Override
    protected float handleRotationFloat(EntityWolf wolf, float partialTicks) {
        if (wolf.isAngry()) {
            return 1.5393804F;
        } else if (wolf.isTamed()) {
            float max = wolf.getMaxHealth();
            float lost = (max - wolf.getHealth()) / max;
            return (0.55F - lost * 0.4F) * (float) Math.PI;
        }
        return (float) Math.PI / 5.0F;
    }

    static final class CollarLayer implements LayerRenderer<EntityWolf> {
        private final RenderWolfVariant renderer;

        CollarLayer(RenderWolfVariant renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(EntityWolf wolf, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scale) {
            if (wolf.isTamed() && !wolf.isInvisible()) {
                this.renderer.bindTexture(modernBaby(wolf) ? BABY_COLLAR : COLLAR);
                float[] rgb = wolf.getCollarColor().getColorComponentValues();
                GlStateManager.color(rgb[0], rgb[1], rgb[2]);
                this.renderer.getMainModel().render(wolf, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            }
        }

        @Override
        public boolean shouldCombineTextures() {
            return true;
        }
    }

    static final class ArmorLayer implements LayerRenderer<EntityWolf> {
        static final ResourceLocation ARMOR = tex("wolf_armor");
        static final ResourceLocation OVERLAY = tex("wolf_armor_overlay");
        static final Map<WolfArmor.Crack, ResourceLocation> CRACKS = new EnumMap<WolfArmor.Crack, ResourceLocation>(WolfArmor.Crack.class);

        static {
            CRACKS.put(WolfArmor.Crack.LOW, tex("wolf_armor_crackiness_low"));
            CRACKS.put(WolfArmor.Crack.MEDIUM, tex("wolf_armor_crackiness_medium"));
            CRACKS.put(WolfArmor.Crack.HIGH, tex("wolf_armor_crackiness_high"));
        }

        private final RenderLivingBase<EntityWolf> renderer;
        private final ModelWolfArmor model = new ModelWolfArmor();

        ArmorLayer(RenderLivingBase<EntityWolf> renderer) {
            this.renderer = renderer;
        }

        private static ResourceLocation tex(String name) {
            return new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "textures/entity/wolf/" + name + ".png");
        }

        @Override
        public void doRenderLayer(EntityWolf wolf, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scale) {
            WolfData data = WolfData.of(wolf);
            if (data == null || !WolfArmor.isWolfArmor(data.armor) || modernBaby(wolf)) {
                return;
            }
            ItemStack armor = data.armor;
            this.model.setModelAttributes(this.renderer.getMainModel());
            this.model.setLivingAnimations(wolf, limbSwing, limbSwingAmount, partialTicks);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            this.renderer.bindTexture(ARMOR);
            this.model.render(wolf, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            if (ItemWolfArmor.hasColor(armor)) {
                int rgb = ItemWolfArmor.getColor(armor);
                GlStateManager.color((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F, 1.0F);
                this.renderer.bindTexture(OVERLAY);
                this.model.render(wolf, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            }
            ResourceLocation crack = CRACKS.get(WolfArmor.Crack.of(armor));
            if (crack != null) {
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                this.renderer.bindTexture(crack);
                this.model.render(wolf, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
                GlStateManager.disableBlend();
            }
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
